/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 23/04/2015 at 15:23
 */
package org.thunderdog.challegram;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.app.UiModeManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.BackEventCompat;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.SparseArrayCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.drinkmore.Tracer;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.component.base.ProgressWrap;
import org.thunderdog.challegram.component.chat.InlineResultsWrap;
import org.thunderdog.challegram.component.popups.ModernOptions;
import org.thunderdog.challegram.component.preview.PreviewLayout;
import org.thunderdog.challegram.component.sticker.StickerPreviewView;
import org.thunderdog.challegram.component.sticker.StickerSetWrap;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.config.Device;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.TGReaction;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackPressMode;
import org.thunderdog.challegram.navigation.DrawerController;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.InterceptLayout;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.NavigationGestureController;
import org.thunderdog.challegram.navigation.NavigationStack;
import org.thunderdog.challegram.navigation.OptionsLayout;
import org.thunderdog.challegram.navigation.OverlayView;
import org.thunderdog.challegram.navigation.ReactionsOverlayView;
import org.thunderdog.challegram.navigation.RootDrawable;
import org.thunderdog.challegram.navigation.SystemBackEventListener;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.player.RecordAudioVideoController;
import org.thunderdog.challegram.player.RoundVideoController;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.service.TGCallService;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.PropertyId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeChangeListener;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Invalidator;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.InstantViewController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.PasscodeController;
import org.thunderdog.challegram.ui.ThemeController;
import org.thunderdog.challegram.ui.camera.CameraController;
import org.thunderdog.challegram.unsorted.AppState;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.ActivityPermissionResult;
import org.thunderdog.challegram.util.AppUpdater;
import org.thunderdog.challegram.util.KonfettiBuilder;
import org.thunderdog.challegram.util.Permissions;
import org.thunderdog.challegram.widget.BaseRootLayout;
import org.thunderdog.challegram.widget.DragDropLayout;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.NetworkStatusBarView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.StickersSuggestionsLayout;

import java.lang.ref.Reference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.DeviceUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.FutureBool;
import me.vkryl.core.lambda.FutureInt;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import me.vkryl.core.reference.ReferenceList;
import me.vkryl.core.reference.ReferenceUtils;
import nl.dionsegijn.konfetti.xml.KonfettiView;
import tgx.app.RecaptchaProviderRegistry;
import tgx.webproxy.WebProxyCarriers;

@SuppressWarnings("deprecation")
public abstract class BaseActivity extends FragmentActivity implements View.OnTouchListener, FactorAnimator.Target, Keyboard.OnStateChangeListener, ThemeChangeListener, SensorEventListener, TGPlayerController.TrackChangeListener, TGLegacyManager.EmojiLoadListener, Lang.Listener, Handler.Callback {
  public static final long POPUP_SHOW_SLOW_DURATION = 240l;

  private static final int OPEN_CAMERA_BY_TAP = 1;
  private static final int DISPATCH_ACTIVITY_STATE = 2;

  private Handler handler;

  protected BaseRootLayout rootView;
  protected InterceptLayout contentView;
  protected NavigationController navigation;
  protected NavigationGestureController gestureController;
  protected @Nullable DrawerController drawer;
  protected OverlayView overlayView;
  protected Invalidator invalidator;

  private final ReferenceList<ActivityListener> activityListeners = new ReferenceList<>();

  private final TdlibMessageViewer.Listener messageViewListener = (manager, needRestrictScreenshots) ->
    checkDisallowScreenshots();

  private int currentOrientation;
  private boolean mHasSoftwareKeys;

  public @Nullable DrawerController getDrawer () {
    return drawer;
  }

  public RecordAudioVideoController getRecordAudioVideoController () {
    return recordAudioVideoController;
  }

  public AppUpdater appUpdater () {
    return appUpdater;
  }

  public NavigationController navigation () {
    return navigation;
  }

  public NavigationGestureController getGestureController () {
    return gestureController;
  }

  public static class ClickBait {
    public final int iconRes;
    public final boolean isError;

    public ClickBait (@DrawableRes int iconRes, boolean isError) {
      this.iconRes = iconRes;
      this.isError = isError;
    }
  }

  @Nullable
  public ClickBait getSettingsClickBait () {
    // It's located here for future display inside header menu button
    if (hasTdlib()) {
      Tdlib tdlib = currentTdlib();
      @Tdlib.ResolvableProblem int problemType = tdlib.findResolvableProblem();
      switch (problemType) {
        case Tdlib.ResolvableProblem.NONE:
          break;
        case Tdlib.ResolvableProblem.MIXED:
          return new ClickBait(0, true);
        case Tdlib.ResolvableProblem.NOTIFICATIONS:
          return new ClickBait(R.drawable.baseline_notification_important_14, true);
        case Tdlib.ResolvableProblem.CALLS:
          return new ClickBait(R.drawable.baseline_call_alert_14, true);
        case Tdlib.ResolvableProblem.CHECK_PASSWORD:
          return new ClickBait(R.drawable.baseline_gpp_maybe_14, true);
        case Tdlib.ResolvableProblem.CHECK_PHONE_NUMBER:
          return new ClickBait(R.drawable.baseline_sim_card_alert_14, true);
        case Tdlib.ResolvableProblem.SET_BIRTHDATE:
          return new ClickBait(R.drawable.baseline_cake_variant_14, false);
        case Tdlib.ResolvableProblem.SET_LOGIN_EMAIL:
          return new ClickBait(R.drawable.baseline_alternate_email_14, false);
        case Tdlib.ResolvableProblem.ADD_LOGIN_PASSKEY:
          return new ClickBait(R.drawable.baseline_vpn_key_14, false);
      }
    }
    return null;
  }

  public boolean isAnimating (boolean intercept) {
    return
      (navigation != null && (intercept ? navigation.isAnimatingWithEffect() : navigation.isAnimating())) ||
      (drawer != null && drawer.isAnimating()) ||
      isProgressShowing ||
      (cameraAnimator != null && cameraAnimator.isAnimating());
  }

  public boolean processTouchEvent (MotionEvent event) {
    return !isProgressShowing && gestureController.onTouchEvent(event);
  }

  public void addToRoot (View view, boolean ignoreStatusBar) {
    int i = passcodeController != null && isPasscodeShowing && view != tooltipOverlayView ? rootView.indexOfChild(passcodeController.getValue()) : -1;

    // TODO make some overlay for PiPs
    if (i == -1) {
      View roundPipView = roundVideoController.getPipParentView();
      if (roundPipView != null) {
        i = rootView.indexOfChild(roundPipView);
      }
    }

    if (i == -1 && !ignoreStatusBar) {
      i = statusBar != null ? rootView.indexOfChild(statusBar) : -1;
    }
    int tooltipIndex = tooltipOverlayView != null ? rootView.indexOfChild(tooltipOverlayView) : -1;
    if (tooltipIndex != -1) {
      i = i == -1 ? tooltipIndex : Math.min(tooltipIndex, i);
    }

    if (view == inlineResultsView) {
      View customEmojiSuggestonsView = rootView.findViewById(R.id.view_customEmojiSuggestions);
      int customEmojiSuggestionsIndex = customEmojiSuggestonsView != null ?
        rootView.indexOfChild(customEmojiSuggestonsView) : -1;
      if (customEmojiSuggestionsIndex != -1) {
        i = i == -1 ? customEmojiSuggestionsIndex : Math.min(customEmojiSuggestionsIndex, i);
      }
    }

    if (i != -1) {
      rootView.addView(view, i);
    } else {
      rootView.addView(view);
    }
  }

  public void removeFromRoot (View view) {
    try {
      rootView.removeView(view);
    } catch (NullPointerException e) {
      // Ignoring, as it's most likely bug in Android SDK 23
      // at android.view.TextureView.destroySurface (TextureView.java:244)
      Log.i(e);
    }
  }

  public void addToNavigation (View view) {
    navigation.addViewUnderHeader(view);
  }

  public void removeFromNavigation (View view) {
    ((ViewGroup) navigation.getValue()).removeView(view);
  }

  public RoundVideoController getRoundVideoController () {
    return roundVideoController;
  }

  public Invalidator invalidator () {
    return invalidator;
  }

  private View focusView;
  private int activityState = UI.State.UNKNOWN;

  private RoundVideoController roundVideoController;
  private RecordAudioVideoController recordAudioVideoController;
  private AppUpdater appUpdater;

  protected Tdlib tdlib;

  public final boolean hasTdlib () {
    return tdlib != null;
  }

  public final Tdlib currentTdlib () {
    if (tdlib == null) {
      throw new AssertionError();
    }
    return tdlib;
  }

  protected final void setTdlib (Tdlib tdlib) {
    if (this.tdlib != tdlib) {
      boolean wasOnline = false;
      if (this.tdlib != null) {
        wasOnline = this.tdlib.isOnline();
        this.tdlib.setOnline(false);
        this.tdlib.messageViewer().removeListener(messageViewListener);
      }
      this.tdlib = tdlib;
      recordAudioVideoController.setTdlib(tdlib);
      tdlib.setOnline(wasOnline);
      tdlib.messageViewer().addListener(messageViewListener);
      if (drawer != null) {
        drawer.onCurrentTdlibChanged(tdlib);
      }
      onTdlibChanged();
      runEmulatorChecks();
    }
  }

  private boolean ranEmulatorChecks, emulatorChecksFinished;
  private final List<RunnableData<Settings.EmulatorDetectionResult>> emulatorCheckFinishCallbacks = new ArrayList<>();

  public void runEmulatorChecks () {
    runEmulatorChecksImpl(false, null);
  }

  public void forceRunEmulatorChecks (@Nullable RunnableData<Settings.EmulatorDetectionResult> after) {
    runEmulatorChecksImpl(true, after);
  }

  private void addEmulatorChecksCallback (@Nullable RunnableData<Settings.EmulatorDetectionResult> after) {
    if (after == null) {
      return;
    }
    boolean postponed;
    synchronized (emulatorCheckFinishCallbacks) {
      postponed = !emulatorChecksFinished;
      if (postponed) {
        emulatorCheckFinishCallbacks.add(after);
      }
    }
    if (!postponed) {
      after.runWithData(Settings.instance().getLastEmulatorDetectionResult());
    }
  }

  private void runEmulatorChecksImpl (boolean force, @Nullable RunnableData<Settings.EmulatorDetectionResult> after) {
    if (tdlib == null) {
      return;
    }
    if (ranEmulatorChecks) {
      addEmulatorChecksCallback(after);
      return;
    }

    long installationId = Settings.instance().installationId();
    if (!force) {
      Settings.EmulatorDetectionResult previousResult = Settings.instance().getLastEmulatorDetectionResult();
      List<FutureBool> conditions = Arrays.asList(
        // every app launch without authorization
        () -> !tdlib.context().hasActiveAccounts() || tdlib.isUnauthorized(),
        () -> {
          if (previousResult != null) {
            if (previousResult.isEmulatorDetected()) {
              return false;
            }
            long elapsed = System.currentTimeMillis() - previousResult.time;
            // every 3 days or after every update
            return installationId != previousResult.installationId || elapsed >= TimeUnit.DAYS.toMillis(3);
          }
          return true;
        }
      );
      boolean hasAnyReason = false;
      for (FutureBool condition : conditions) {
        if (condition.getBoolValue()) {
          hasAnyReason = true;
          break;
        }
      }
      if (!hasAnyReason) {
        if (after != null) {
          after.runWithData(previousResult);
        }
        return;
      }
    }

    ranEmulatorChecks = true;
    addEmulatorChecksCallback(after);

    // Impl
    new Thread(() -> {
      long ms = SystemClock.uptimeMillis();
      long detectionResult = DeviceUtils.detectEmulator(BaseActivity.this, BuildConfig.EXPERIMENTAL);
      long elapsed = SystemClock.uptimeMillis() - ms;
      Log.v("Ran emulator detections in %dms", elapsed);
      Settings.EmulatorDetectionResult result = Settings.instance().trackEmulatorDetectionResult(installationId, elapsed, detectionResult);
      tdlib.context().setIsEmulator(result.isEmulatorDetected());
      UI.post(() -> {
        emulatorChecksFinished = true;
        if (activityState != UI.State.DESTROYED) {
          for (int i = emulatorCheckFinishCallbacks.size() - 1; i >= 0; i--) {
            RunnableData<Settings.EmulatorDetectionResult> act = emulatorCheckFinishCallbacks.remove(i);
            act.runWithData(result);
          }
        }
        emulatorCheckFinishCallbacks.clear();
      });
    }, "EmulatorDetector").start();
  }

  protected void onTdlibChanged () {
    // override
  }

  public float windowRefreshRate () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      Display display = getWindowManager().getDefaultDisplay();
      Display.Mode displayMode = display.getMode();
      return displayMode.getRefreshRate();
    }
    return 60.0f;
  }

  private boolean isGestureNavigationEnabled;

  /**
   * TGx101 (trace 2026-10-21, «свайп в хранилище не плавный»): the vivo panel runs 120 Hz, yet the app drew at 60 — the
   * system keeps an app it doesn't know at 60 Hz. The window asks for the highest refresh rate at the current resolution
   */
  public void tgx101AskHighRefreshRate () {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return;
    try {
      android.view.Display display = getWindowManager().getDefaultDisplay();
      android.view.Display.Mode current = display.getMode();
      android.view.Display.Mode best = current;
      for (android.view.Display.Mode mode : display.getSupportedModes()) {
        if (mode.getPhysicalWidth() == current.getPhysicalWidth() && mode.getPhysicalHeight() == current.getPhysicalHeight() && mode.getRefreshRate() > best.getRefreshRate() + .5f) {
          best = mode;
        }
      }
      // always asked — even when the panel happens to run at it right now (2026-10-21 11:19: it was 120 at the start, nothing
      // was asked, and the system dropped the app to 60 again)
      android.view.WindowManager.LayoutParams params = getWindow().getAttributes();
      params.preferredDisplayModeId = best.getModeId();
      params.preferredRefreshRate = best.getRefreshRate();
      getWindow().setAttributes(params);
      if (android.os.Build.VERSION.SDK_INT >= 35) {
        // (phone 2026-11-09 00:08, after a video: SurfaceFlinger «FrameRateOverrides setFrameRate (uid of the app, 60 Hz)»
        // while the window asked 120 — the system's power saving held the whole app at 60 until a restart): the window
        // opts out of that balancing, the rate it asks stays
        // MagiX → Notifications, off by default (user 2026-11-09)
        try { getWindow().setFrameRatePowerSavingsBalanced(!org.thunderdog.challegram.unsorted.Settings.instance().tgx101KeepHighRate()); } catch (Throwable ignored) { }
      }
      Tgx101Diag.mark("display: " + Math.round(current.getRefreshRate()) + " Hz → asked " + Math.round(best.getRefreshRate()) + " Hz (mode " + best.getModeId() + ")");
    } catch (Throwable t) {
      Tgx101Diag.mark("display: refresh rate not asked — " + t.getClass().getSimpleName());
    }
  }

  /** The rate a video needs (mediaview/Tgx101VideoRate); {@link #tgx101AskHighRefreshRate} takes it back */
  @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.M)
  public void tgx101AskRefreshRate (android.view.Display.Mode mode) {
    android.view.WindowManager.LayoutParams params = getWindow().getAttributes();
    params.preferredDisplayModeId = mode.getModeId();
    params.preferredRefreshRate = mode.getRefreshRate();
    getWindow().setAttributes(params);
    Tgx101Diag.mark("display: asked " + Math.round(mode.getRefreshRate()) + " Hz for the video (mode " + mode.getModeId() + ")");
  }

  @Override
  public void onCreate (Bundle savedInstanceState) {
    UI.setContext(this);
    // TGx101: no setRecentsScreenshotEnabled(false) — without the snapshot Android showed a splash screen on every
    // return to the app (user 2026-10-05: «сплэш — кошмар»)

    AppState.initApplication();
    WebProxyCarriers.deleteLeftProfilesAfterStart();
    AppState.ensureReady();
    Tgx101Diag.mark(savedInstanceState != null ? "start: restored after the system closed the app" : "start: cold");
    tgx101RegisterScreenReceiver();
    tgx101AskHighRefreshRate();
    tgx101RestoredFade = savedInstanceState != null;
    tgx101SetupSplashExit();

    RecaptchaProviderRegistry.setApplication(this.getApplication());

    appUpdater = new AppUpdater(this);
    roundVideoController = new RoundVideoController(this);
    recordAudioVideoController = new RecordAudioVideoController(this);
    invalidator = new Invalidator(this);

    handler = new Handler(this);

    UI.clearActivity(this);
    updateWindowContextTheme();
    if (Config.USE_CUSTOM_NAVIGATION_COLOR) {
      this.isWindowLight = !Theme.isDark();
    }
    Tgx101Diag.mark("start: controllers ready");
    // UI.resetSizes();
    setActivityState(UI.State.RESUMED);
    TdlibManager.instance().watchDog().onActivityCreate(this);
    Passcode.instance().checkAutoLock();

    try {
      super.onCreate(savedInstanceState);
    } catch (Throwable t) {
      Tracer.onUiError(t);
      throw t;
    }

    Screen.checkDensity();

    this.isGestureNavigationEnabled = Screen.isGesturalNavigationEnabled(getResources());
    mHasSoftwareKeys = hasSoftwareKeys();

    currentOrientation = UI.getOrientation();

    if (needDrawer()) {
      drawer = new DrawerController(this);
      drawer.getValue();
    }

    navigation = new NavigationController(this);
    Tgx101Diag.mark("start: drawer ready");

    gestureController = new NavigationGestureController(this, navigation, drawer);

    rootView = new BaseRootLayout(this);
    rootView.tgx101SetBarColor(UI.tgx101NavBarColor()); // from the first frame; later by updateNavigationBarColor, which comes only with a change
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      rootView.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    }
    rootView.setKeyboardListener(this);
    if (Config.USE_TRANSLUCENT_NAVIGATION && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
    }
    rootView.init(false);
    rootView.setId(R.id.app_root);

    contentView = new InterceptLayout(this);
    contentView.setId(R.id.app_container);

    focusView = new View(this);
    focusView.setFocusable(true);
    focusView.setFocusableInTouchMode(true);
    focusView.setLayoutParams(FrameLayoutFix.newParams(1, 1, Gravity.CENTER));

    contentView.addView(focusView);
    contentView.addView(navigation.getValue());
    Tgx101Diag.mark("start: navigation ready");
    org.thunderdog.challegram.ui.Tgx101Bird.install(this, contentView, navigation.getValue()); // TGx101 (user 2026-10-26): one bird for all screens
    Tgx101Diag.mark("start: bird ready");
    contentView.addView(recordAudioVideoController.prepareViews());
    Tgx101Diag.mark("start: recorder ready");
    // TGx101 (journal 2026-12-11 18:08/18:23): the window gets the keyboard's height at once while the chat's field slides up
    // from under the keyboard for ~200 ms — the voice bar slides with it, and must not be cut at the layer's new bottom
    contentView.setClipChildren(false);
    if (drawer != null) {
      contentView.addView(drawer.getValue());
    }

    rootView.addView(contentView);

    checkPasscode(false);

    /*int darkness = Challegram.instance().getDarkness();
    if (darkness != 0) {
      setDarkness(darkness);
    }*/

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      statusBar = new NetworkStatusBarView(this);
      statusBar.addThemeListeners(themeList);
      rootView.addView(statusBar);
    }

    setContentView(rootView);
    // TGx101 diag (2026-10-08, keyboard ride didn't start on Vivo): does the window get keyboard animations at all
    if (BuildConfig.TGX101_DIAG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      getWindow().getDecorView().setWindowInsetsAnimationCallback(new android.view.WindowInsetsAnimation.Callback(android.view.WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
        @Override
        public void onPrepare (@androidx.annotation.NonNull android.view.WindowInsetsAnimation animation) {
          Tgx101Diag.mark("window insets animation: prepare, types " + animation.getTypeMask() + ", " + animation.getDurationMillis() + " ms");
        }

        @androidx.annotation.NonNull
        @Override
        public android.view.WindowInsets onProgress (@androidx.annotation.NonNull android.view.WindowInsets insets, @androidx.annotation.NonNull java.util.List<android.view.WindowInsetsAnimation> running) {
          return insets;
        }
      });
    }

    ThemeManager.instance().addThemeListener(this);
    checkAutoNightMode();
    addActivityListener(roundVideoController);

    Log.initLibraries(this);

    if (needTdlib()) {
      TdlibManager.instance().player().addTrackChangeListener(this);
      TdlibManager.instance().resetBadge(false);
    }

    Lang.addLanguageListener(this);

    navigation.getStack().addChangeListener(navigationStackChangeListener);
    backPressedCallback.setEnabled(isBackPressActionAvailable(handleOnBackPress(false, false)));
    getOnBackPressedDispatcher().addCallback(backPressedCallback);
  }

  private View rtlSwitchView;

  public void addRemoveRtlSwitch () {
    if (rtlSwitchView != null) {
      rootView.removeView(rtlSwitchView);
      rtlSwitchView = null;
    } else {
      View view = new View(this);
      view.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(32f), Screen.dp(32f), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
      view.setBackgroundColor(0x70ff0000);
      view.setOnClickListener(v -> {
        Settings.instance().setNeedRtl(Lang.packId(), !Lang.rtl());
      });
      rootView.addView(rtlSwitchView = view);
    }
  }

  public void closeAllMedia (boolean allowPause) {
    if (allowPause) {
      for (PopupLayout window : windows) {
        if (window.getBoundController() instanceof MediaViewController) {
          ((MediaViewController) window.getBoundController()).pauseVideoIfPlaying();
        }
      }
      for (int i = 0; i < forgottenWindows.size(); i++) {
        PopupLayout popupLayout = forgottenWindows.valueAt(i);
        if (popupLayout != null && popupLayout.getBoundController() instanceof MediaViewController) {
          ((MediaViewController) popupLayout.getBoundController()).pauseVideoIfPlaying();
        }
      }
    } else {
      closeOtherPips();
    }
  }

  public int getWindowRotationDegrees () {
    return rotationToDegrees(getWindowManager().getDefaultDisplay().getRotation());
  }

  private static int rotationToDegrees (int rotation) {
    switch (rotation) {
      case Surface.ROTATION_0: return 0;
      case Surface.ROTATION_90: return 90;
      case Surface.ROTATION_180: return 180;
      case Surface.ROTATION_270: return 270;
    }
    return 0;
  }

  public void addActivityListener (ActivityListener listener) {
    activityListeners.add(listener);
  }

  public void removeActivityListener (ActivityListener listener) {
    activityListeners.remove(listener);
  }

  public int getActivityState () {
    return activityState;
  }

  protected abstract boolean needDrawer();
  protected boolean needTdlib() {
    return true; // Override if needed
  }

  public void requestBlankFocus () {
    if (focusView != null) {
      focusView.requestFocus();
    }
  }

  public void hideBlankFocusKeyboard () {
    if (focusView != null) {
      Keyboard.hide(focusView);
    }
  }

  private CancellableRunnable enableFocusActor;

  private void blockFocus () {
    if (enableFocusActor != null) {
      enableFocusActor.cancel();
      enableFocusActor = null;
    }
    if (focusView != null) {
      focusView.setEnabled(false);
    }
  }

  private void enableFocus () {
    if (enableFocusActor != null) {
      enableFocusActor.cancel();
    }
    enableFocusActor = new CancellableRunnable() {
      @Override
      public void act () {
        if (focusView != null) {
          focusView.setEnabled(true);
        }
      }
    };
    UI.post(enableFocusActor, 1000);
  }

  private List<Reference<View>> dialogMessages;

  public final AlertDialog showAlert (AlertDialog.Builder b) {
    return showAlert(b, null);
  }

  private final ArrayList<java.lang.ref.WeakReference<AlertDialog>> tgx101ShownDialogs = new ArrayList<>();

  /** TGx101: opening the call screen from the call chip — close dialogs (e.g. the message text window), pop-ups and the keyboard first */
  // (user 2026-10-22 «когда открывается звонок, никакие другие окна не должны там показываться… закрывать все окна — не
  // решение: если там было окно с текстом, оно должно оставаться»): over the call screen the open windows and dialogs are
  // hidden, not closed — kept with what was typed in them and shown again once the call screen is gone
  private final ArrayList<PopupLayout> tgx101WindowsHiddenForCall = new ArrayList<>();
  private final ArrayList<AlertDialog> tgx101DialogsHiddenForCall = new ArrayList<>();

  public void tgx101CloseOverlaysForCall () {
    for (java.lang.ref.WeakReference<AlertDialog> ref : tgx101ShownDialogs) {
      AlertDialog dialog = ref.get();
      if (dialog != null && dialog.isShowing() && !tgx101DialogsHiddenForCall.contains(dialog)) {
        try {
          dialog.hide();
          tgx101DialogsHiddenForCall.add(dialog);
        } catch (Throwable ignored) { }
      }
    }
    for (int i = windows.size() - 1; i >= 0; i--) {
      PopupLayout window = windows.get(i);
      if (window.getBoundController() instanceof org.thunderdog.challegram.ui.CallController) continue;
      window.setVisibility(View.INVISIBLE);
      tgx101WindowsHiddenForCall.add(0, window);
      pretendYouDontKnowThisWindow(window); // the back button is the call screen's, not the hidden window's
    }
    try {
      tooltipManager().hideAll(true);
    } catch (Throwable ignored) { }
    hideSoftwareKeyboard();
    if (!tgx101WindowsHiddenForCall.isEmpty() || !tgx101DialogsHiddenForCall.isEmpty()) {
      rootView.removeCallbacks(tgx101RestoreIfNoCall);
      rootView.postDelayed(tgx101RestoreIfNoCall, 4000);
    }
    if (getWindow() != null) {
      View focused = getCurrentFocus();
      if (focused != null) focused.clearFocus(); // the text stays, only the keyboard goes
      org.thunderdog.challegram.tool.Keyboard.hide(getWindow().getDecorView());
    }
  }

  // hidden for a call whose screen never came (the call ended first): shown again
  private final Runnable tgx101RestoreIfNoCall = new Runnable() {
    @Override
    public void run () {
      if (tgx101WindowsHiddenForCall.isEmpty() && tgx101DialogsHiddenForCall.isEmpty()) return;
      if (navigation != null && (navigation.isAnimating() || navigation.getCurrentStackItem() instanceof org.thunderdog.challegram.ui.CallController)) return;
      tgx101RestoreOverlaysAfterCall();
    }
  };

  /** The call screen is gone: what was hidden under it comes back as it was */
  public void tgx101RestoreOverlaysAfterCall () {
    for (PopupLayout window : tgx101WindowsHiddenForCall) {
      if (window.getParent() == null) continue; // closed meanwhile
      letsRememberAboutThisWindow(window);
      window.setVisibility(View.VISIBLE);
    }
    tgx101WindowsHiddenForCall.clear();
    for (AlertDialog dialog : tgx101DialogsHiddenForCall) {
      try {
        if (!isFinishing()) dialog.show();
      } catch (Throwable ignored) { }
    }
    tgx101DialogsHiddenForCall.clear();
  }

  public final AlertDialog showAlert (AlertDialog.Builder b, ThemeDelegate theme) {
    if (isFinishing()) {
      return null;
    }
    AlertDialog dialog;
    try {
      dialog = b.show();
    } catch (Throwable t) {
      if (UI.getUiState() == UI.State.RESUMED)
        UI.showToast("Failed to display system pop-up, see application log for details", Toast.LENGTH_SHORT);
      Log.e("Cannot show dialog", t);
      return null;
    }
    tgx101ShownDialogs.add(new java.lang.ref.WeakReference<>(dialog));
    dialog.setOnKeyListener((d, keyCode, event) -> silenceRingingByVolumeKey(event));
    View view = dialog.findViewById(android.R.id.message);
    if (view != null) {
      if (dialogMessages == null) {
        dialogMessages = new ArrayList<>();
        TGLegacyManager.instance().addEmojiListener(this);
      }
      ReferenceUtils.addReference(dialogMessages, view);
    }
    // TODO LOW_PROFILE
    return modifyAlert(dialog, theme);
  }

  private static boolean patchAlertButton (View v, ThemeDelegate theme, @ColorId int colorId) {
    if (v == null)
      return false;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      Views.makeFakeBold(v);
      if (v instanceof TextView) {
        ((TextView) v).setTextColor(theme.getColor(colorId));
        return true;
      }
    }
    return false;
  }

  public AlertDialog modifyAlert (AlertDialog dialog, ThemeDelegate theme) {
    return modifyAlert(this, dialog, theme);
  }

  public static AlertDialog modifyAlert (Context context, AlertDialog dialog, ThemeDelegate theme) {
    View view;

    if (theme == null)
      theme = ThemeManager.instance().currentTheme(false);

    int textColor = theme.getColor(ColorId.text);

    view = dialog.findViewById(android.R.id.title);
    Views.makeFakeBold(view);
    if (view instanceof TextView)
      ((TextView) view).setTextColor(textColor);

    view = dialog.findViewById(android.R.id.message);
    if (view instanceof TextView)
      ((TextView) view).setTextColor(textColor);
    
    view = Views.tryFindAndroidView(context, dialog, "alertTitle");
    Views.makeFakeBold(view);
    if (view instanceof TextView)
      ((TextView) view).setTextColor(textColor);

    if (!patchAlertButton(dialog.getButton(DialogInterface.BUTTON_POSITIVE), theme, ColorId.textNeutral))
      patchAlertButton(dialog.findViewById(android.R.id.button1), theme, ColorId.textNeutral);
    if (!patchAlertButton(dialog.getButton(DialogInterface.BUTTON_NEUTRAL), theme, ColorId.textNeutral))
      patchAlertButton(dialog.findViewById(android.R.id.button2), theme, ColorId.textNeutral);
    if (!patchAlertButton(dialog.getButton(DialogInterface.BUTTON_NEGATIVE), theme, ColorId.textNeutral))
      patchAlertButton(dialog.findViewById(android.R.id.button3), theme, ColorId.textNeutral);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      Drawable drawable = dialog.getWindow().getDecorView().getBackground();
      if (drawable != null) {
        drawable.setColorFilter(new PorterDuffColorFilter(theme.getColor(ColorId.overlayFilling), PorterDuff.Mode.SRC_IN));
      }
    }
    return dialog;
  }

  public @Nullable View getBlankFocusView () {
    return focusView;
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    if (dialogMessages != null) {
      try {
        for (int i = dialogMessages.size() - 1; i >= 0; i--) {
          View view = dialogMessages.get(i).get();
          if (view != null) {
            view.invalidate();
          } else {
            dialogMessages.remove(i);
          }
        }
      } catch (Throwable ignored) { }
    }
  }

  @Override
  public boolean onPrepareOptionsMenu (Menu menu) {
    return super.onPrepareOptionsMenu(menu);
  }

  public interface KeyEventListener {
    boolean onKeyDown (int keyCode, KeyEvent event);
    boolean onKeyUp (int keyCode, KeyEvent event);
  }

  private final ReferenceList<KeyEventListener> keyEventListeners = new ReferenceList<>();

  public void addKeyEventListener (KeyEventListener listener) {
    keyEventListeners.add(listener);
  }

  public void removeKeyEventListener (KeyEventListener listener) {
    keyEventListeners.remove(listener);
  }

  private boolean backKeyDownReceived;
  private int silencingVolumeKey = KeyEvent.KEYCODE_UNKNOWN;

  public boolean silenceRingingByVolumeKey (KeyEvent event) {
    int keyCode = event.getKeyCode();
    if (keyCode != KeyEvent.KEYCODE_VOLUME_DOWN && keyCode != KeyEvent.KEYCODE_VOLUME_UP &&
      keyCode != KeyEvent.KEYCODE_VOLUME_MUTE) {
      return false;
    }
    if (event.getAction() == KeyEvent.ACTION_UP) {
      boolean isSilencing = silencingVolumeKey == keyCode;
      if (isSilencing) {
        silencingVolumeKey = KeyEvent.KEYCODE_UNKNOWN;
      }
      return isSilencing;
    }
    if (event.getAction() != KeyEvent.ACTION_DOWN) {
      return false;
    }
    if (silencingVolumeKey == keyCode && event.getRepeatCount() > 0) {
      return true;
    }
    TGCallService service = TGCallService.currentInstance();
    boolean isSilenced = service != null && service.silenceAppRinging();
    // A window that took the key down may be gone before its key up
    silencingVolumeKey = isSilenced ? keyCode : KeyEvent.KEYCODE_UNKNOWN;
    return isSilenced;
  }

  @Override
  public final boolean onKeyDown (int keyCode, KeyEvent event) {
    if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_DOWN) {
      backKeyDownReceived = true;
    }
    // TGx101: volume keys mute a ringing incoming call (and don't change the volume then)
    if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
      org.thunderdog.challegram.service.TGCallService callService = org.thunderdog.challegram.service.TGCallService.currentInstance();
      Tgx101Diag.mark("volume key: in the app, " + (keyCode == KeyEvent.KEYCODE_VOLUME_UP ? "up" : "down") + ", repeat " + event.getRepeatCount() + ", call service " + (callService != null) + ", ringing incoming " + (callService != null && callService.tgx101IsRingingIncoming()));
      if (callService != null && callService.tgx101IsRingingIncoming()) {
        callService.silenceRinging();
        return true;
      }
    }
    boolean handled = false;
    for (KeyEventListener listener : keyEventListeners) {
      if (!handled && listener.onKeyDown(keyCode, event)) {
        handled = true;
      }
    }
    return handled || super.onKeyDown(keyCode, event);
  }

  @Override
  public final boolean onKeyUp (int keyCode, KeyEvent event) {
    if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && !backKeyDownReceived) {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
      }
      backKeyDownReceived = false;
    }
    if (silenceRingingByVolumeKey(event)) {
      return true;
    }
    boolean handled = false;
    for (KeyEventListener listener : keyEventListeners) {
      if (!handled && listener.onKeyUp(keyCode, event)) {
        handled = true;
      }
    }
    return handled || super.onKeyUp(keyCode, event);
  }

  /*private boolean allowCaptureOnResume;
  private static final boolean DISALLOW_ON_PAUSE = true;*/

  // Window flags & status bar

  protected @Nullable NetworkStatusBarView statusBar;

  public final void setWindowFlags (int flags, int mask) {
    getWindow().setFlags(flags, mask);
  }

  private int requestedWindowVisibility;

  public boolean isWindowModified () {
    return requestedWindowVisibility != View.SYSTEM_UI_FLAG_VISIBLE;
  }

  private int lastWindowVisibility = View.SYSTEM_UI_FLAG_VISIBLE;
  private boolean isWindowLight;

  private float photoRevealFactor;

  // (trace 2026-10-22, user «открытие медиа всё равно с рывками вначале»): the navigation bar's colour followed the photo's
  // flight frame by frame — ~30 calls to the system, the first one 5 ms right in the flight's first frame. Now it turns
  // dark once, when the viewer opens (before the flight), and back once it's closed
  private boolean tgx101PhotoNavDark;

  public void tgx101SetPhotoNavDark (boolean dark) {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR && tgx101PhotoNavDark != dark) {
      tgx101PhotoNavDark = dark;
      updateNavigationBarColor();
    }
  }

  public void setPhotoRevealFactor (float revealFactor) {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR) {
      if (this.photoRevealFactor != revealFactor) {
        boolean crossed = (this.photoRevealFactor > 0f) != (revealFactor > 0f);
        this.photoRevealFactor = revealFactor;
        if (crossed) updateNavigationBarColor();
      }
    }
  }

  private int tgx101LastNavColor;
  private boolean tgx101NavColorSet;

  public void updateWindowDecorSystemUiVisibility () {
    setWindowDecorSystemUiVisibility(lastWindowVisibility, false);
  }

  public void updateWindowContextTheme() {
    tgx101MatchSplash();
    getWindow().getContext().getTheme().applyStyle(Theme.isDark() ? R.style.AppTheme_Dark : R.style.AppTheme, true);
  }

  private static int tgx101SplashTheme = -1;

  /** TGx101 (user 2027-01-01 «сплэш светлый, если светлая тема, либо тёмный, если тёмная»): Android 12+ — the system's launch
   *  picture is light or dark by the app's theme; the system remembers it for the next launches. A theme that follows the
   *  phone's leaves it to the phone: it may change while the app isn't running */
  private void tgx101MatchSplash () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
    final int theme = Settings.instance().getNightMode() == Settings.NIGHT_MODE_SYSTEM ? R.style.AppTheme :
      Theme.isDark() ? R.style.Tgx101SplashDark : R.style.Tgx101SplashLight;
    if (tgx101SplashTheme == theme) return;
    tgx101SplashTheme = theme;
    try {
      getSplashScreen().setSplashScreenTheme(theme);
      Tgx101Diag.mark("splash: " + (theme == R.style.AppTheme ? "by the phone" : Theme.isDark() ? "dark" : "light"));
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  /** The screen on top, when it draws its own ground under a see-through status bar: dark icons (true) or light; else null */
  private @Nullable Boolean tgx101ScreenLightStatusBar () {
    org.thunderdog.challegram.navigation.ViewController<?> top = navigation != null ? navigation.getCurrentStackItem() : null;
    return top != null && !navigation.isAnimating() ? top.tgx101LightStatusBar() : null;
  }

  public void setWindowDecorSystemUiVisibility (int visibility, boolean remember) {
    boolean lightNavigationBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Config.USE_CUSTOM_NAVIGATION_COLOR && !Theme.isDark() && (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0;
    boolean lightStatusBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Theme.needLightStatusBar();
    // TGx101 (user 2026-11-02 «строка состояния появляется поздно; в тёмном режиме нормально»): back from the viewer the
    // icons were set by the app's theme — white over a light bar (the light «Газета» header on a dark theme) stayed
    // unseen until the header painted them again. An opaque bar decides by itself, as HeaderView.tgx101MatchStatusIcons does
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      int bar = getWindow().getStatusBarColor();
      if (android.graphics.Color.alpha(bar) >= 200) {
        float lum = (0.299f * android.graphics.Color.red(bar) + 0.587f * android.graphics.Color.green(bar) + 0.114f * android.graphics.Color.blue(bar)) / 255f;
        lightStatusBar = lum > 0.7f;
      }
      // (user 2026-11-02, video: the light «Газета» on a dark theme, white icons faded in after the viewer and turned dark
      // only ~0.5 s later): a see-through bar over a screen with its own ground — that screen says which icons it needs
      if ((visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
        Boolean own = tgx101ScreenLightStatusBar();
        if (own != null) lightStatusBar = own;
      }
    }
    UI.setLightSystemBars(getWindow(), lightNavigationBar, lightStatusBar, visibility, true);
    if (this.isWindowLight != lightNavigationBar) {
      this.isWindowLight = lightNavigationBar;
      updateNavigationBarColor();
    }
    lastWindowVisibility = visibility;
    if (remember) {
      requestedWindowVisibility = visibility;
    }
  }

  private static final int FULLSCREEN_FLAG_CAMERA = 1;
  private static final int FULLSCREEN_FLAG_PASSCODE = 1 << 1; // Actually indicates fullscreen should not appear at all
  private static final int FULLSCREEN_FLAG_HAS_NO_FULLSCREEN_VIEWS = 1 << 2; // Actually indicates fullscreen should not appear at all
  private static final int FULLSCREEN_FLAG_HAS_FULLSCREEN_VIEWS = 1 << 3; // Actually indicates fullscreen should not appear at all
  private static final int FULLSCREEN_FLAG_HIDE_NAVIGATION = 1 << 4; // Hide any navigation-related stuff for complete fullscreen

  private int fullScreenFlags;

  public void setFullScreenFlag (int flag, boolean enabled) {
    int flags = BitwiseUtils.setFlag(this.fullScreenFlags, flag, enabled);
    if (this.fullScreenFlags != flags) {
      this.fullScreenFlags = flags;
      setFullScreen(flags != 0 && !BitwiseUtils.hasFlag(flags, FULLSCREEN_FLAG_PASSCODE) && !BitwiseUtils.hasFlag(flags, FULLSCREEN_FLAG_HAS_NO_FULLSCREEN_VIEWS));
      setHideNavigation(isFullscreen && BitwiseUtils.hasFlag(flags, FULLSCREEN_FLAG_HIDE_NAVIGATION));
      updateNavigationBarColor();
    }
  }

  private List<ViewController<?>> noFullScreenViews, fullScreenViews;

  public void addFullScreenView (ViewController<?> controller, boolean needFullScreen) {
    List<ViewController<?>> list;
    if (needFullScreen) {
      if (fullScreenViews == null)
        fullScreenViews = new ArrayList<>();
      list = fullScreenViews;
    } else {
      if (noFullScreenViews == null)
        noFullScreenViews = new ArrayList<>();
      list = noFullScreenViews;
    }
    if (!list.contains(controller)) {
      list.add(controller);
      setFullScreenFlag(needFullScreen ? FULLSCREEN_FLAG_HAS_FULLSCREEN_VIEWS : FULLSCREEN_FLAG_HAS_NO_FULLSCREEN_VIEWS, true);
    }
  }

  public void removeFullScreenView (ViewController<?> controller, boolean needFullScreen) {
    if (needFullScreen) {
      // TGx101: a closed viewer can't keep the navigation hidden — that left the whole app fullscreen
      // (no status bar, keyboard over the input; diag 2026-10-03 22:52: flags 0x10 with no fullscreen views)
      removeHideNavigationView(controller);
    }
    List<ViewController<?>> list = needFullScreen ? fullScreenViews : noFullScreenViews;
    if (list != null && list.remove(controller)) {
      setFullScreenFlag(needFullScreen ? FULLSCREEN_FLAG_HAS_FULLSCREEN_VIEWS : FULLSCREEN_FLAG_HAS_NO_FULLSCREEN_VIEWS, !list.isEmpty());
    }
  }

  private boolean isFullscreen, cutoutIgnored;

  private boolean tgx101ImmersiveLock;

  /**
   * TGx101: the video player's child lock — the system bars stay hidden in the sticky mode whatever the viewer's
   * controls do, so the first swipe from an edge only shows them and «home» takes a second one.
   */
  public void setTgx101ImmersiveLock (boolean lock) {
    if (this.tgx101ImmersiveLock != lock) {
      this.tgx101ImmersiveLock = lock;
      setWindowDecorSystemUiVisibility(computeUiVisibility(), true);
      View decor = getWindow().getDecorView();
      Tgx101Diag.mark("player lock: system bars " + (lock ? "hidden (sticky)" : "back") + ", ui flags 0x" + Integer.toHexString(decor.getSystemUiVisibility()) + ", gesture nav " + tgx101GestureNav());
      if (lock) {
        decor.setOnSystemUiVisibilityChangeListener(visibility -> Tgx101Diag.mark("player lock: system bars changed, ui flags 0x" + Integer.toHexString(visibility) + (this.tgx101ImmersiveLock ? " (locked)" : "")));
      } else {
        decor.setOnSystemUiVisibilityChangeListener(null);
      }
    }
  }

  private String tgx101LastWindowState;

  /**
   * TGx101 diagnostics: fullscreen mode, system UI flags, status bar / keyboard insets and the content height — logged
   * when they change (status bar gone + keyboard over the text after the media viewer, 2026-10-03).
   */
  public void tgx101LogWindowState (String why, boolean always) {
    if (!BuildConfig.TGX101_DIAG) {
      return;
    }
    try {
      Window w = getWindow();
      View decor = w.getDecorView();
      StringBuilder b = new StringBuilder("window: fullscreen ").append(isFullscreen)
        .append(" flags 0x").append(Integer.toHexString(fullScreenFlags))
        .append(" views ").append(fullScreenViews != null ? fullScreenViews.size() : 0).append('/').append(noFullScreenViews != null ? noFullScreenViews.size() : 0)
        .append(", FLAG_FULLSCREEN ").append((w.getAttributes().flags & WindowManager.LayoutParams.FLAG_FULLSCREEN) != 0)
        .append(", ui 0x").append(Integer.toHexString(decor.getSystemUiVisibility()))
        .append(", lock ").append(tgx101ImmersiveLock);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        android.view.WindowInsets insets = decor.getRootWindowInsets();
        if (insets != null) {
          b.append(", status bar ").append(insets.isVisible(android.view.WindowInsets.Type.statusBars()) ? "shown " : "hidden ")
            .append(insets.getInsets(android.view.WindowInsets.Type.statusBars()).top)
            .append(", ime ").append(insets.isVisible(android.view.WindowInsets.Type.ime()) ? "shown " : "hidden ")
            .append(insets.getInsets(android.view.WindowInsets.Type.ime()).bottom);
        }
      }
      View content = findViewById(android.R.id.content);
      b.append(", content ").append(content != null ? content.getHeight() : -1).append(" of ").append(decor.getHeight());
      if (statusBar != null) {
        b.append(", network bar ").append(statusBar.getVisibility() == View.VISIBLE ? "visible" : "gone");
      }
      String state = b.toString();
      if (always || !state.equals(tgx101LastWindowState)) {
        tgx101LastWindowState = state;
        Tgx101Diag.mark(state + " (" + why + ")");
      }
    } catch (Throwable ignored) { }
  }

  private String tgx101GestureNav () {
    try {
      int mode = android.provider.Settings.Secure.getInt(getContentResolver(), "navigation_mode", -1);
      return mode == 2 ? "gestures" : mode == 0 ? "3 buttons" : mode == 1 ? "2 buttons" : Integer.toString(mode);
    } catch (Throwable t) {
      return "?";
    }
  }

  private int computeUiVisibility () {
    if (tgx101ImmersiveLock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      return View.SYSTEM_UI_FLAG_LOW_PROFILE | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && isFullscreen) {
      int uiVisibility = View.SYSTEM_UI_FLAG_LOW_PROFILE;
      if (hideNavigation) {
        uiVisibility |= View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
      }
      return uiVisibility;
    }
    return View.SYSTEM_UI_FLAG_VISIBLE;
  }

  public boolean isInFullScreen () {
    return isFullscreen;
  }

  public boolean isHideNavigation () {
    return hideNavigation;
  }

  private void setFullScreen (boolean isFullscreen) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (this.isFullscreen != isFullscreen) {
        this.isFullscreen = isFullscreen;
        this.hideNavigation = BitwiseUtils.hasFlag(fullScreenFlags, FULLSCREEN_FLAG_HIDE_NAVIGATION);
        // TGx101 (user's Vivo recording 2026-10-04): in landscape the camera cutout sits on the left edge — switching
        // the window into it relaid the whole chat sideways (a black strip came and went, the photo jumped while
        // opening); the viewer has its own window over the cutout anyway, so keep the activity window as it is
        boolean tgx101Landscape = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !Settings.instance().useEdgeToEdge() && isFullscreen && !(tgx101Landscape && !BitwiseUtils.hasFlag(fullScreenFlags, FULLSCREEN_FLAG_CAMERA)) && (Config.CUTOUT_ENABLED || BitwiseUtils.hasFlag(fullScreenFlags, FULLSCREEN_FLAG_CAMERA))) {
          cutoutIgnored = true;
          Window w = getWindow();
          WindowManager.LayoutParams params = w.getAttributes();
          int mode = isFullscreen ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
          if (params.layoutInDisplayCutoutMode != mode) { // already so since the last photo: no window relayout
            params.layoutInDisplayCutoutMode = mode;
            w.setAttributes(params);
          }
        }
        setWindowFlags(isFullscreen ? WindowManager.LayoutParams.FLAG_FULLSCREEN : 0, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        int uiVisibility = computeUiVisibility();
        setWindowDecorSystemUiVisibility(uiVisibility, true);
        tgx101LogWindowState("fullscreen " + isFullscreen, true); // TGx101: diagnostics builds only
        // TGx101 (user 2026-11-16, recording 21:58–22:00: every close of a photo lost a frame ~130 ms in, the render thread
        // waiting 12–20 ms on the window's relayout): in portrait the cutout is in the status bar's strip, where the
        // window lies anyway while the bar is shown — the «short edges» mode set for the photo stays, and the window
        // isn't laid out again on each close and the next open. Only landscape, with its cutout at a side, goes back
        boolean portrait = getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !Settings.instance().useEdgeToEdge() && !isFullscreen && (Config.CUTOUT_ENABLED || cutoutIgnored) && !portrait) {
          Window w = getWindow();
          WindowManager.LayoutParams params = w.getAttributes();
          if (params.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            w.setAttributes(params);
          }
        }
      }
    }
  }

  private final List<ViewController<?>> hideNavigationViews = new ArrayList<>();

  /** TGx101: hiding the navigation only makes sense while a fullscreen view is shown */
  private void tgx101CheckHideNavigation () {
    if ((fullScreenViews == null || fullScreenViews.isEmpty()) && !hideNavigationViews.isEmpty()) {
      Tgx101Diag.mark("window: hide-navigation dropped (" + hideNavigationViews.size() + " left without a fullscreen view)");
      hideNavigationViews.clear();
      setFullScreenFlag(FULLSCREEN_FLAG_HIDE_NAVIGATION, false);
    }
  }

  public void addHideNavigationView (ViewController<?> viewController) {
    if (fullScreenViews == null || !fullScreenViews.contains(viewController)) {
      // TGx101: the player's 4-second auto-hide fired after the viewer was closed and put the whole app into
      // fullscreen (no status bar, keyboard over the input; Vivo log 2026-10-04 01:33:55, flags 0x10, views 0/0)
      Tgx101Diag.mark("window: hide-navigation ignored — " + viewController.getClass().getSimpleName() + " is not fullscreen");
      return;
    }
    if (!hideNavigationViews.contains(viewController)) {
      hideNavigationViews.add(viewController);
      setFullScreenFlag(FULLSCREEN_FLAG_HIDE_NAVIGATION, true);
    }
  }

  public void removeHideNavigationView (ViewController<?> viewController) {
    if (hideNavigationViews.remove(viewController)) {
      setFullScreenFlag(FULLSCREEN_FLAG_HIDE_NAVIGATION, !hideNavigationViews.isEmpty());
    }
  }

  private boolean hideNavigation;

  private void setHideNavigation (boolean hideNavigation) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (this.hideNavigation != hideNavigation) {
        this.hideNavigation = hideNavigation;
        setWindowDecorSystemUiVisibility(computeUiVisibility(), true);
      }
    }
  }

  /*private boolean inCameraFullscreen;
  private boolean cameraHideNavigation;

  private void setFullScreenCamera (boolean inFullScreen, boolean hideNavigation) {
    if (this.inCameraFullscreen != inFullScreen) {
      this.inCameraFullscreen = inFullScreen;
      setWindowFlags(inFullScreen ? WindowManager.LayoutParams.FLAG_FULLSCREEN : 0, WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }
    if (this.cameraHideNavigation != hideNavigation) {
      this.cameraHideNavigation = hideNavigation;
      setWindowDecorSystemUiVisibility(hideNavigation ? View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LOW_PROFILE : View.SYSTEM_UI_FLAG_VISIBLE, true);
    }
  }*/

  // Other

  public interface SimpleStateListener {
    void onActivityStateChanged (BaseActivity activity, int newState, int prevState);
  }

  public final void addSimpleStateListener (SimpleStateListener listener) {
    stateListeners.add(listener);
  }

  public final void removeSimpleStateListener (SimpleStateListener listener) {
    stateListeners.remove(listener);
  }

  private final ReferenceList<SimpleStateListener> stateListeners = new ReferenceList<>(true);

  private void setActivityState (int newState) {
    if (this.activityState != newState) {
      final int prevState = this.activityState;
      boolean prevResumed = prevState == UI.State.RESUMED;
      this.activityState = newState;
      if (newState != UI.State.RESUMED) {
        if (prevResumed) {
          handler.removeMessages(DISPATCH_ACTIVITY_STATE);
        }
        UI.setUiState(this, newState);
      } else {
        handler.sendMessageDelayed(Message.obtain(handler, DISPATCH_ACTIVITY_STATE), 200l);
      }
      for (SimpleStateListener listener : stateListeners) {
        listener.onActivityStateChanged(this, newState, prevState);
      }
    }
  }

  private void notifyActivityResume () {
    org.thunderdog.challegram.service.Tgx101GroupCallService.ensure(this);
    for (ActivityListener listener : activityListeners) {
      listener.onActivityResume();
    }
  }

  private void notifyActivityPause () {
    for (ActivityListener listener : activityListeners) {
      listener.onActivityPause();
    }
  }

  private void notifyActivityDestroy () {
    for (ActivityListener listener : activityListeners) {
      listener.onActivityDestroy();
    }
  }

  @Override
  public void onPause () {
    // (vivo journal 2026-12-06 20:21:07, user «20.21 прыгнул чат»): a notification tap on the lock screen opened another
    // chat and sent the old chat's keyboard away, but the lock screen paused us again 30 ms later — the keyboard was still
    // counted as visible, the next resume brought it back into the new chat and the list rode up 1103 px a second later
    tgx101KeyboardAtPause = isKeyboardVisible && !tgx101KeyboardRestoreBlocked;
    tgx101HoldRoomOverPause();
    tgx101NotePause();
    org.thunderdog.challegram.ui.Tgx101Proxies.onAppPaused();
    blockFocus();
    setActivityState(UI.State.PAUSED);
    if (camera != null) {
      camera.onActivityPause();
    }
    if (isPasscodeShowing && passcodeController != null) {
      passcodeController.onActivityPause();
    }
    notifyActivityPause();
    if (!windows.isEmpty()) {
      for (PopupLayout window : windows) {
        window.onActivityPause();
      }
    }
    if (forgottenWindows.size() > 0) {
      for (int i = 0; i < forgottenWindows.size(); i++) {
        forgottenWindows.valueAt(i).onActivityPause();
      }
    }
    setOnline(false);
    try {
      super.onPause();
    } catch (Throwable t) {
      Tracer.onUiError(t);
      throw t;
    }
    checkAutoNightMode();
    try {
      unregisterReceiver(timeBroadcastReceiver);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  private IntentFilter timeFilter;
  private BroadcastReceiver timeBroadcastReceiver = new BroadcastReceiver() {
    @Override
    public void onReceive (Context context, Intent intent) {
      if (intent != null) {
        String action = intent.getAction();
        if (Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)) {
          Settings.instance().checkNightModeScheduler(true);
        }
      }
    }
  };

  // TGx101 (user 2026-10-05): after the phone was locked for 2+ minutes the app comes back without the keyboard
  // that was open (Android restores it and the chat jumps); a quick lock/unlock keeps it
  private long tgx101PausedLockedAt;
  private boolean tgx101PausedWhileLocked;

  // (user's video 2026-12-28 «там всё мигало, по несколько раз»; journal 01:52:42): «Translate» over the selected words → the phone asks
  // whether the app may open the translator → «Cancel». The system took the keyboard away with that question, 0.27 s before our
  // return: the field and the messages went down, then rode back up with a keyboard that came in two sizes, and the bar over the
  // words went and came with them. What we opened ourselves over the chat leaves the keyboard its room until we are back
  private long tgx101LaunchedAt;
  private boolean tgx101PauseHold;

  private void tgx101HoldRoomOverPause () {
    if (!tgx101KeyboardAtPause || tgx101LaunchedAt == 0 || android.os.SystemClock.uptimeMillis() - tgx101LaunchedAt > 700 || !windows.isEmpty()) return;
    ViewController<?> c = navigation != null ? navigation.getCurrentStackItem() : null;
    View field = c != null ? c.getLockFocusView() : null;
    if (field == null) return;
    tgx101PauseHold = true;
    tgx101HeldInput = new java.lang.ref.WeakReference<>(field);
    tgx101HeldUntil = android.os.SystemClock.uptimeMillis() + 120000;
    Tgx101Diag.mark("keyboard: its room kept under the window we opened");
  }

  private void tgx101EndPauseHold () {
    if (!tgx101PauseHold) return;
    tgx101PauseHold = false;
    tgx101HeldInput = null;
  }

  private void tgx101NotePause () {
    android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
    android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
    boolean locked = (pm != null && !Tgx101Diag.isInteractive(pm)) || (km != null && km.isKeyguardLocked());
    // user 2026-10-06 19:37 («мигнуло всё приложение после разблокировки»): also when the app went to the background
    // unlocked and came back later — Android reopened the keyboard ~0.2 s after the first frame and the chat jumped
    tgx101PausedLockedAt = android.os.SystemClock.elapsedRealtime();
    tgx101PausedAtForScreen = tgx101PausedLockedAt;
    tgx101PausedWhileLocked = locked;
  }

  private long tgx101PausedAtForScreen;

  // TGx101 (user 2026-10-13 23:20, the rule): while the screen stays on the keyboard always comes back (another app,
  // the shade — however long); if the screen went off for more than 5 s it doesn't come back, the field sits at the
  // bottom. The screen's off / on moments come from the system; nothing runs in the background.
  private long tgx101ScreenOffAt, tgx101ScreenOnAt;
  private boolean tgx101KeyboardRestoreBlocked;
  private final BroadcastReceiver tgx101ScreenReceiver = new BroadcastReceiver() {
    @Override
    public void onReceive (Context context, Intent intent) {
      String action = intent != null ? intent.getAction() : null;
      long now = android.os.SystemClock.elapsedRealtime();
      if (Intent.ACTION_SCREEN_OFF.equals(action)) {
        tgx101ScreenOffAt = now;
        Tgx101Diag.mark("screen off");
      } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
        tgx101ScreenOnAt = now;
        Tgx101Diag.mark("screen on" + (tgx101ScreenOffAt != 0 ? " after " + (now - tgx101ScreenOffAt) + " ms" : ""));
      }
    }
  };

  private void tgx101RegisterScreenReceiver () {
    try {
      IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
      filter.addAction(Intent.ACTION_SCREEN_ON);
      registerReceiver(tgx101ScreenReceiver, filter);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  // TGx101 (user 2026-10-14, «как в оф. клиенте, но лучше»): a notification opens ANOTHER chat — the keyboard belonged
  // to the old one: it goes right away (no held frames waiting for it, not restored on resume, the window stops asking
  // for it), so it never slides down over the new chat. Returns whether it was open (the old chat gets it back later).
  protected boolean tgx101Visible;
  /** Started, not resumed yet: an intent that arrives now is the one bringing the app up (Android calls onStart before
   *  onNewIntent) — log 2026-12-10 23:39: «Answer» on a voice call while the app was hidden counted it as on the screen */
  protected boolean tgx101StartedNotResumed;

  @Override
  protected void onStart () {
    super.onStart();
    tgx101WindowEntering = true; // the window is coming on the screen: the system animates it in
    tgx101Visible = true;
    tgx101StartedNotResumed = true;
    org.thunderdog.challegram.ui.Tgx101CallBubble.onAppShown(); // TGx101: the floating call button goes when the app is back
  }

  // TGx101 (user 2026-11-17 16:19 «перешёл по уведомлению со шторки, но чат не открылся»; system log: a swipe home at
  // 16:19:06.6 and the tap 0.7 s later, while the home transition was still running — the app still counted as on top,
  // so Android only handed it the intent; then the transition finished and the window went, the chat opened inside
  // it unseen): a window stopped right after a notification's chat was opened brings itself back to the front
  protected long tgx101NotificationOpenAt;

  private void tgx101BackAfterNotification () {
    long since = android.os.SystemClock.uptimeMillis() - tgx101NotificationOpenAt;
    if (tgx101NotificationOpenAt == 0 || since > 1000 || isFinishing() || isChangingConfigurations()) return;
    android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
    // the screen went off: not a lost window (isInteractive is Android 4.4W+; before it isScreenOn — lint android4 2026-11-18)
    //noinspection deprecation
    if (pm != null && !(Build.VERSION.SDK_INT >= 20 ? pm.isInteractive() : pm.isScreenOn())) return;
    tgx101NotificationOpenAt = 0;
    try {
      Intent front = getPackageManager().getLaunchIntentForPackage(getPackageName());
      if (front == null) return;
      front.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
      startActivity(front);
      org.thunderdog.challegram.Tgx101Diag.mark("notification: the window was hidden " + since + " ms after the chat opened — brought back to the front");
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("notification: the window was hidden after the chat opened, bringing it back failed — " + t);
    }
  }

  @Override
  protected void onStop () {
    super.onStop();
    tgx101EndPauseHold(); // out of sight: nothing to hold, the return has its own hold
    tgx101BackAfterNotification();
    // The dialog of the request only pauses the activity, so it's left once stopped, e.g. by Home
    if (isRequestingMicForCall) {
      isRequestingMicForCall = false;
      TGCallService.checkIncomingNotification();
    }
    tgx101Visible = false;
    org.thunderdog.challegram.ui.Tgx101CallBubble.onAppHidden(this); // TGx101: a call goes on — the floating button over other apps
    org.thunderdog.challegram.ui.Tgx101SystemPip.onStop(this); // TGx101: the video window was closed (or never opened)
  }

  // TGx101 (user 2026-12-06, a review: «видео продолжит играть в маленьком окне поверх других приложений»): a playing
  // video goes into Android's small window when the app is left with Home / the home swipe

  @Override
  protected void onUserLeaveHint () {
    super.onUserLeaveHint();
    org.thunderdog.challegram.ui.Tgx101SystemPip.onUserLeaveHint(this);
  }

  @Override
  public void onPictureInPictureModeChanged (boolean isInPictureInPictureMode, @NonNull Configuration newConfig) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
    org.thunderdog.challegram.ui.Tgx101SystemPip.onModeChanged(this, isInPictureInPictureMode);
  }

  @Override
  public void startActivityForResult (@NonNull Intent intent, int requestCode, @Nullable Bundle options) {
    org.thunderdog.challegram.ui.Tgx101SystemPip.onOwnLaunch(this); // a share sheet or a link from our screens isn't «leaving»
    tgx101LaunchedAt = android.os.SystemClock.uptimeMillis();
    super.startActivityForResult(intent, requestCode, options);
  }

  /** The window is on screen (started), even if paused for a moment by a notification tap */
  public boolean tgx101IsVisible () {
    return tgx101Visible;
  }

  public boolean tgx101TakeKeyboardForOtherChat () {
    boolean wasOpen = tgx101KeyboardAtPause || isKeyboardVisible;
    tgx101KeyboardAtPause = false;
    tgx101KeyboardRestoreBlocked = true;
    getWindow().getDecorView().postDelayed(() -> tgx101KeyboardRestoreBlocked = false, 1500);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        android.view.WindowInsetsController c = getWindow().getInsetsController();
        if (c != null) c.hide(android.view.WindowInsets.Type.ime());
      } catch (Throwable t) {
        Log.w(t);
      }
    }
    View focus = getCurrentFocus();
    android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
    try {
      if (imm != null) imm.hideSoftInputFromWindow((focus != null ? focus : getWindow().getDecorView()).getWindowToken(), 0);
    } catch (Throwable ignored) { }
    if (focus != null) focus.clearFocus();
    Tgx101Diag.mark("notification → another chat: the old chat's keyboard goes (" + (wasOpen ? "was open" : "was closed") + ")");
    return wasOpen;
  }

  /** The chat's own «bring the keyboard back on resume» must not run this time */
  // TGx101 (user 2026-10-13, п.4): the app comes back after the system closed it — the screen is built anew; it fades
  // in over the window's background (180 ms) instead of popping up at once
  private boolean tgx101RestoredFade;

  /** A screen is on the stack, not moving, and a chat has its first page of messages laid out */
  private boolean tgx101FirstScreenReady () {
    ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
    return current != null && !navigation.isAnimating() && (!(current instanceof org.thunderdog.challegram.ui.MessagesController) || ((org.thunderdog.challegram.ui.MessagesController) current).tgx101FullyShown());
  }

  // TGx101 (user 2026-10-14, as in exteraGram): on Android 12+ the system splash (theme: phone's light / dark, a quiet grey
  // bird) stays until the first screen is ready (≤ 0.7 s), then fades into the app in 200 ms instead of vanishing at once
  private void tgx101SetupSplashExit () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
    try {
      getSplashScreen().setOnExitAnimationListener(splashView -> {
        tgx101SplashUp = true;
        final long until = android.os.SystemClock.uptimeMillis() + 700;
        splashView.postOnAnimation(new Runnable() {
          @Override
          public void run () {
            boolean ready = tgx101FirstScreenReady() && !tgx101HoldingForShare;
            if (!ready && android.os.SystemClock.uptimeMillis() < until) {
              splashView.postOnAnimation(this);
              return;
            }
            Tgx101Diag.mark("splash: fades out" + (ready ? "" : " (the screen isn't ready in 0.7 s)"));
            splashView.animate().alpha(0f).setDuration(200).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(() -> {
              tgx101SplashUp = false;
              splashView.remove();
            }).start();
            tgx101DropSplashExit();
          }
        });
      });
    } catch (Throwable t) {
      Tgx101Diag.mark("splash: no exit animation (" + t.getClass().getSimpleName() + ")");
    }
  }

  // TGx101 (user 2026-12-24 «мигает открытие приложения во время поделиться»): with the listener left on, an intent that
  // brings the running app back (share, notification, link) held the system's empty splash-coloured window over the ready
  // screen for 0.2 s more. It's for the launch only: gone after the first splash. Not at onStop (user 2026-12-28 «открыл через
  // уведомление, и оно не открылось»): started under the lock screen the app gets its splash already stopped, and with no listener
  // the bird covered the opened chat until the app was restarted
  private void tgx101DropSplashExit () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
    try {
      getSplashScreen().clearOnExitAnimationListener();
    } catch (Throwable ignored) { }
  }

  private void tgx101FadeInRestored () {
    if (!tgx101RestoredFade) return;
    tgx101RestoredFade = false;
    // Android 12+: the system splash covers the restore and leaves only once the screen is ready (tgx101SetupSplashExit)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return;
    View content = findViewById(android.R.id.content);
    if (content == null) return;
    content.setAlpha(0f);
    // the window itself is transparent: with the screen hidden the status bar strip came black (14:41) — the theme's
    // background stands under it until the screen is in
    final View decor = getWindow().getDecorView();
    final android.graphics.drawable.Drawable decorBackground = decor.getBackground();
    decor.setBackgroundColor(Theme.backgroundColor());
    // TGx101 (on the phone 2026-10-14 14:27): the fade ran over a chat still loading its messages — 0.4 s of an empty
    // screen, then the chat popped in at once. Now the screen stays hidden until the chat has its messages (≤ 0.7 s)
    final long until = android.os.SystemClock.uptimeMillis() + 700;
    content.postOnAnimation(new Runnable() {
      @Override
      public void run () {
        // (14:31: checked before the chat was even put on the stack — «ready» at once over an empty screen) — a screen
        // must be there, not moving, and a chat must have its first page of messages laid out
        boolean ready = tgx101FirstScreenReady();
        boolean late = android.os.SystemClock.uptimeMillis() >= until;
        if (!ready && !late) {
          content.postOnAnimation(this);
          return;
        }
        Tgx101Diag.mark("start: restored screen fades in" + (ready ? "" : " (the chat isn't ready in 0.7 s)"));
        content.animate().alpha(1f).setDuration(180).setStartDelay(ready ? 32 : 0).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR)
          .withEndAction(() -> decor.setBackground(decorBackground)).start();
      }
    });
  }

  public boolean tgx101KeyboardRestoreBlocked () {
    return tgx101KeyboardRestoreBlocked;
  }

  private void tgx101CheckKeyboardAfterLock () {
    if (tgx101PausedLockedAt == 0) return;
    if (tgx101HideKeyboardOnFocus) { // the window never got focus after the last return: the mode isn't left behind
      tgx101HideKeyboardOnFocus = false;
      getWindow().setSoftInputMode(tgx101SavedSoftInput);
    }
    long now = android.os.SystemClock.elapsedRealtime();
    long idle = now - tgx101PausedLockedAt;
    tgx101PausedLockedAt = 0;
    boolean keyboard = tgx101KeyboardAtPause;
    tgx101EndPauseHold(); // from here on by the rules of the return
    // the screen went off while we were away (or right as we left) — for how long
    boolean screenWentOff = tgx101ScreenOffAt != 0 && tgx101ScreenOffAt >= tgx101PausedAtForScreen - 1000;
    long offFor = !screenWentOff ? 0 : (tgx101ScreenOnAt > tgx101ScreenOffAt ? tgx101ScreenOnAt : now) - tgx101ScreenOffAt;
    tgx101EnterAfterScreenOff = false; // user 2026-10-14: the own rise after unlocking is off — on vivo the lock screen vanishes in one frame and the app is already there (it only blinked)
    Tgx101Diag.mark("resume: away " + idle + " ms, screen " + (screenWentOff ? "off " + offFor + " ms" : "stayed on") + ", keyboard at pause " + (keyboard ? "open" : "closed"));
    // diagnostics builds: the first frames after the lock screen; (user 2026-10-30, a blink on coming back at 13:30) and
    // after coming back from another app too
    Tgx101FrameTrace.start(this, screenWentOff ? "unlock" : "resume");
    // user 2026-10-14 01:10 «возвращай как было: клавиатуру показываем так долго, как возможно, даже после
    // разблокировки» — the keyboard always comes back (held frames keep the chat from jumping); only the log stays
    if (keyboard) {
      Tgx101Diag.mark("keyboard: comes back");
      tgx101ExpectKeyboardUntil = android.os.SystemClock.uptimeMillis() + 1500;
      // (user 2026-12-07 16:03 «чат прыгнул после возврата после обычного звонка»; vivo log: on resume the system said «keyboard
      // hidden» at once, the list's room went 1343 → 208 px, the window's focus came 0.88 s later and the keyboard rode back up.
      // Holding frames can't cover that — focus waits for a drawn frame.) The chat keeps its keyboard room for the same 1.5 s,
      // as it does for a window over the chat: the keyboard comes back into its own place, or the room goes after the wait
      ViewController<?> c = navigation != null ? navigation.getCurrentStackItem() : null;
      View field = c != null ? c.getLockFocusView() : null;
      if (field != null) {
        tgx101HeldInput = new java.lang.ref.WeakReference<>(field);
        tgx101HeldUntil = tgx101ExpectKeyboardUntil;
        Tgx101Diag.mark("keyboard: its room kept until it is back (1.5 s at most)");
      }
    } else if (!org.thunderdog.challegram.unsorted.Passcode.instance().isEnabled()) {
      // (user 2026-11-04, video 17:36 «откуда у нас клавиатура с вотсапа?»; 14 of 194 returns in the log): stateUnchanged, which brings our
      // own keyboard back, brought another app's too — over the chat list. It wasn't open when we left: this return it stays hidden
      // (with a passcode its own screen may be asking for the keyboard, that one isn't touched)
      tgx101SavedSoftInput = getWindow().getAttributes().softInputMode;
      getWindow().setSoftInputMode((tgx101SavedSoftInput & ~android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE) | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
      tgx101HideKeyboardOnFocus = true;
    }
  }

  // TGx101 (log 2026-10-14 10:00:43 «клавиатура уехала сама после возврата»): back after half a second the chat asked for
  // its keyboard before the window had focus (it came 0.48 s later, with a notification) and Android ignored the request.
  // Like the official app, ask again once the window has focus — every 100 ms for up to 1.5 s — until it's up
  private long tgx101ExpectKeyboardUntil;

  /** Something modal opens right on return (a call confirmation): the keyboard from before must not come back over it */
  public void tgx101CancelKeyboardComeBack () {
    tgx101ExpectKeyboardUntil = 0;
    tgx101KeyboardAtPause = false;
  }
  private final Runnable tgx101AskKeyboardAgain = new Runnable() {
    @Override
    public void run () {
      // (not over a pop-up or the passcode: the chat's field must not take the keyboard from them)
      if (isKeyboardVisible || android.os.SystemClock.uptimeMillis() > tgx101ExpectKeyboardUntil || !hasWindowFocus() || isWindowPopupShowing() || isPasscodeShowing()) {
        tgx101ExpectKeyboardUntil = 0;
        return;
      }
      ViewController<?> c = navigation != null ? navigation.getCurrentStackItem() : null;
      View field = c != null ? c.getLockFocusView() : null;
      if (field != null && field.isShown() && field.isEnabled()) {
        field.requestFocus();
        org.thunderdog.challegram.tool.Keyboard.show(field);
        Tgx101Diag.mark("keyboard: asked again after focus");
      }
      getWindow().getDecorView().postDelayed(this, 100);
    }
  };

  private boolean tgx101HideKeyboardOnFocus;
  private int tgx101SavedSoftInput;

  @Override
  public void onWindowFocusChanged (boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (hasFocus) tgx101Rise();
    if (hasFocus && tgx101ExpectKeyboardUntil != 0 && !isKeyboardVisible) {
      getWindow().getDecorView().removeCallbacks(tgx101AskKeyboardAgain);
      getWindow().getDecorView().postDelayed(tgx101AskKeyboardAgain, 120);
    }
    if (hasFocus && tgx101HideKeyboardOnFocus) {
      tgx101HideKeyboardOnFocus = false;
      final int saved = tgx101SavedSoftInput;
      getWindow().getDecorView().postDelayed(() -> getWindow().setSoftInputMode(saved), 800);
      Tgx101Diag.mark("keyboard: another app's stays hidden on return");
    }
  }

  private boolean tgx101RedrawWatchOn;

  @Override
  public void onResume () {
    tgx101CheckHideNavigation(); // TGx101: never come back stuck without the status bar
    ThemeManager.instance().tgx101CheckWallpaperColors(); // TGx101: «Monet» follows the wallpaper
    org.thunderdog.challegram.ui.Tgx101SystemPip.onResume(this); // TGx101: back from the video window (or it never opened)
    if (!tgx101RedrawWatchOn) { tgx101RedrawWatchOn = true; Tgx101RedrawWatch.install(getWindow().getDecorView()); } // TGx101: diag — who keeps redrawing
    org.thunderdog.challegram.ui.Tgx101Proxies.onAppResumed(); // TGx101: back to the direct connection when it works
    org.thunderdog.challegram.proxy.Tgx101LocalNetwork.onAppResumed(this); // TGx101: Android 17 — a proxy in the home network needs a permission
    tgx101CheckKeyboardAfterLock(); // TGx101: back on with the screen rule (user 2026-10-13)
    tgx101FadeInRestored();
    tgx101HoldDrawForKeyboard();
    if (!tgx101HoldingDraw) {
      tgx101PlayEnter();
    }
    boolean lockBefore = isPasscodeShowing;
    UI.setContext(this);
    setActivityState(UI.State.RESUMED);
    Passcode.instance().checkAutoLock();
    checkPasscode(false);
    if (isPasscodeShowing && lockBefore && passcodeController != null) {
      passcodeController.onActivityResume();
    }
    notifyActivityResume();
    if (!windows.isEmpty()) {
      for (PopupLayout window : windows) {
        window.onActivityResume();
      }
    }
    if (forgottenWindows.size() > 0) {
      for (int i = 0; i < forgottenWindows.size(); i++) {
        forgottenWindows.valueAt(i).onActivityResume();
      }
    }
    setOnline(true);
    TdlibManager.instance().checkLocalNetworkAccess();
    tgx101StartedNotResumed = false;
    try {
      super.onResume();
    tgx101AskHighRefreshRate();
    } catch (Throwable t) {
      Tracer.onUiError(t);
      throw t;
    }
    checkAutoNightMode();
    setGestureNavigationEnabled(Screen.isGesturalNavigationEnabled(getResources()));
    Intents.revokeFileReadPermissions();
    enableFocus();
    if (timeFilter == null) {
      timeFilter = new IntentFilter();
      timeFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
      timeFilter.addAction(Intent.ACTION_TIME_CHANGED);
    }
    try {
      registerReceiver(timeBroadcastReceiver, timeFilter);
    } catch (Throwable t) {
      Log.w(t);
    }
    Settings.instance().checkNightModeScheduler(true);

    /*if (DISALLOW_ON_PAUSE) {
      if (allowCaptureOnResume) {
        allowCaptureOnResume = false;
        getWindow().setFlags(0, WindowManager.LayoutParams.FLAG_SECURE);
      }
    }*/
    appUpdater.checkForUpdates();
    runEmulatorChecks();
  }

  protected void setOnline (boolean isOnline) {
    if (tdlib != null) {
      tdlib.setOnline(isOnline);
    }
    if (screenTdlib != null && screenTdlib != tdlib) {
      screenTdlib.setOnline(isOnline);
    }
  }

  // Offline, TDLib waits up to 5 minutes between its attempts to connect
  private @Nullable Tdlib screenTdlib;

  public final @Nullable Tdlib screenTdlib () {
    return screenTdlib;
  }

  public final void setScreenTdlib (@Nullable Tdlib screenTdlib) {
    if (this.screenTdlib == screenTdlib) {
      return;
    }
    if (this.screenTdlib != null && this.screenTdlib != tdlib) {
      this.screenTdlib.setOnline(false);
    }
    this.screenTdlib = screenTdlib;
    if (screenTdlib != null && activityState == UI.State.RESUMED) {
      screenTdlib.setOnline(true);
    }
    if (statusBar != null) {
      statusBar.setScreenTdlib(screenTdlib);
    }
  }

  protected boolean needPasscode () {
    return true;
  }

  public final void checkPasscode (boolean byUserLock) {
    if (byUserLock) {
      // TGx101 (user 2026-10-24 «нажать на замочек — приложение не блокируется, только после выхода; в первом клиенте
      // сразу»): Telegram X left this unfinished. The lock screen comes at once, after the lock's own turn (0.25 s)
      if (Passcode.instance().isLocked()) {
        if (getCurrentFocus() != null) org.thunderdog.challegram.tool.Keyboard.hide(getCurrentFocus());
        rootView.postDelayed(() -> {
          if (Passcode.instance().isLocked() && !isPasscodeShowing) {
            try {
              showPasscode(true);
            } catch (Throwable t) {
              Log.e("TODO", t);
            }
          }
        }, 250);
      }
      return;
    }
    if (!needPasscode()) {
      return;
    }
    if (Passcode.instance().isLocked()) {
      try {
        showPasscode(byUserLock);
      } catch (Throwable t) {
        Log.e("TODO", t);
      }
    } else {
      hidePasscode();
      Passcode.instance().trackUserActivity(false);
    }
  }


  @Override
  public void onDestroy () {
    try {
      unregisterReceiver(tgx101ScreenReceiver);
    } catch (Throwable ignored) { }
    try {
      super.onDestroy();
    } catch (Throwable t) {
      Tracer.onUiError(t);
      throw t;
    }
    setOrientationLockFlags(0);
    if (navigation != null) {
      navigation.getStack().removeChangeListener(navigationStackChangeListener);
      navigation.destroy();
    }
    Lang.removeLanguageListener(this);
    if (statusBar != null) {
      statusBar.performDestroy();
    }
    TGLegacyManager.instance().removeEmojiListener(this);
    TdlibManager.instance().watchDog().onActivityDestroy(this);
    Intents.revokeFileReadPermissions();
    setActivityState(UI.State.DESTROYED);
    if (isPasscodeShowing && passcodeController != null) {
      passcodeController.onActivityDestroy();
    }
    notifyActivityDestroy();
    if (!windows.isEmpty()) {
      final int size = windows.size();
      for (int i = size - 1; i >= 0; i--) {
        windows.get(i).onActivityDestroy();
      }
    }
    if (forgottenWindows.size() > 0) {
      for (int i = 0; i < forgottenWindows.size(); i++) {
        forgottenWindows.valueAt(i).onActivityDestroy();
      }
    }
    checkAutoNightMode();
    UI.clearContext(this);
    TdlibManager.instance().player().removeTrackChangeListener(this);
  }

  /*@Override
  public void onMultiWindowModeChanged (boolean isInMultiWindowMode, Configuration newConfig) {
    super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig);
    navigation.onMultiWindowModeChanged(isInMultiWindowMode);
    if (isPasscodeShowing) {
      navigation.onMultiWindowModeChanged(isInMultiWindowMode);
    }
    if (camera != null) {
      navigation.onMultiWindowModeChanged(isInMultiWindowMode);
    }
  }*/

  private static final int SYSTEM_NIGHT_MODE_UNSPECIFIED = 0;
  private static final int SYSTEM_NIGHT_MODE_NO = 1;
  private static final int SYSTEM_NIGHT_MODE_YES = 2;

  private int systemNightMode = SYSTEM_NIGHT_MODE_UNSPECIFIED;

  public boolean hasSystemNightMode () {
    return systemNightMode == SYSTEM_NIGHT_MODE_YES || systemNightMode == SYSTEM_NIGHT_MODE_NO;
  }

  private static String systemNightModeToString (int mode) {
    switch (mode) {
      case SYSTEM_NIGHT_MODE_YES:
        return "yes";
      case SYSTEM_NIGHT_MODE_NO:
        return "no";
      case SYSTEM_NIGHT_MODE_UNSPECIFIED:
        return "unspecified";
    }
    throw new IllegalArgumentException("mode == " + mode);
  }

  private void setSystemNightMode (int requestedConfigMode) {
    UiModeManager systemService = (UiModeManager) this.getSystemService(UI_MODE_SERVICE);
    int managerMode;
    if (systemService != null) {
      int nightMode = systemService.getNightMode();
      if (nightMode == UiModeManager.MODE_NIGHT_YES)
        managerMode = SYSTEM_NIGHT_MODE_YES;
      else if (nightMode == UiModeManager.MODE_NIGHT_NO)
        managerMode = SYSTEM_NIGHT_MODE_NO;
      else
        managerMode = SYSTEM_NIGHT_MODE_UNSPECIFIED;
    } else {
      managerMode = SYSTEM_NIGHT_MODE_UNSPECIFIED;
    }
    final int configMode;
    if (requestedConfigMode == Configuration.UI_MODE_NIGHT_YES) {
      configMode = SYSTEM_NIGHT_MODE_YES;
    } else if (requestedConfigMode == Configuration.UI_MODE_NIGHT_NO) {
      configMode = SYSTEM_NIGHT_MODE_NO;
    } else {
      configMode = SYSTEM_NIGHT_MODE_UNSPECIFIED;
    }
    boolean isNight = getResources().getBoolean(R.bool.isNight);
    int mode = configMode;
    if (mode == SYSTEM_NIGHT_MODE_UNSPECIFIED)
      mode = managerMode;
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && (mode == SYSTEM_NIGHT_MODE_UNSPECIFIED || (mode == SYSTEM_NIGHT_MODE_NO && isNight))) {
      mode = isNight ? SYSTEM_NIGHT_MODE_YES : SYSTEM_NIGHT_MODE_NO;
    }
    boolean changed = this.systemNightMode != mode;
    this.systemNightMode = mode;
    boolean needApply = Settings.instance().getNightMode() == Settings.NIGHT_MODE_SYSTEM && (changed || (mode != SYSTEM_NIGHT_MODE_UNSPECIFIED && ThemeManager.instance().isCurrentThemeDark() != (mode == SYSTEM_NIGHT_MODE_YES)));
    Log.i("System night mode, selected:%d(%s), applying:%b, managerMode:%d(%s), configMode:%d(%s), isNight:%b",
      mode, systemNightModeToString(mode),
      needApply,
      managerMode, systemNightModeToString(managerMode),
      configMode, systemNightModeToString(configMode),
      isNight);
    if (needApply) {
      if (allowNightModeChange()) {
        switch (mode) {
          case SYSTEM_NIGHT_MODE_YES:
            ThemeManager.instance().setInNightMode(true, true);
            break;
          case SYSTEM_NIGHT_MODE_NO:
            ThemeManager.instance().setInNightMode(false, true);
            break;
        }
      }
    }
  }

  private void setGestureNavigationEnabled (boolean isEnabled) {
    if (this.isGestureNavigationEnabled != isEnabled) {
      this.isGestureNavigationEnabled = isEnabled;
      updateNavigationBarColor();
    }
  }

  @Override
  public void onConfigurationChanged (@NonNull Configuration newConfig)  {
    super.onConfigurationChanged(newConfig);
    // TGx101: the «short edges» mode kept in portrait after a photo (setFullScreen) goes once the phone is turned —
    // the landscape cutout is at a side, where the chat must not lie
    // edge to edge the window always lies under the cutout (UI.clearActivity) and the content keeps clear by its insets:
    // put back here, the strip beside the camera was black, in the reference it has the theme's colour
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !Settings.instance().useEdgeToEdge() && !isFullscreen && newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
      WindowManager.LayoutParams params = getWindow().getAttributes();
      if (params.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT) {
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
        getWindow().setAttributes(params);
      }
    }
    boolean needRecreate = Screen.checkDensity();
    navigation.configurationChanged(newConfig);
    if (isPasscodeShowing && passcodeController != null) {
      passcodeController.onConfigurationChanged(newConfig);
    }
    if (camera != null) {
      camera.onConfigurationChanged(newConfig);
    }
    setGestureNavigationEnabled(Screen.isGesturalNavigationEnabled(getResources()));
    if (currentOrientation != newConfig.orientation) tgx101CloseMenusOnTurn();
    currentOrientation = newConfig.orientation;
    Lang.checkLanguageCode();
    TdlibManager.instance().dateManager().checkDateAndTimeFormat();
    setSystemNightMode(newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK);
    if (needRecreate) {
      recreate();
    } else {
      Screen.checkRefreshRate();
    }
  }

  private final NavigationStack.ChangeListener navigationStackChangeListener = stack -> {
    notifyBackPressAvailabilityChanged();
  };

  private final OnBackPressedCallback backPressedCallback = new OnBackPressedCallback(false) {
    @Override
    public void handleOnBackPressed () {
      boolean handled = false;
      if (backPressTarget != null) {
        handled = backPressTarget.onSystemBackPressed();
        backPressTarget = null;
      }
      if (!handled) {
        performBackPress(false);
      }
    }

    private boolean cancelBackPressTarget () {
      if (backPressTarget != null) {
        backPressTarget.onSystemBackCancelled();
        backPressTarget = null;
        return true;
      }
      return false;
    }

    private SystemBackEventListener backPressTarget;

    @Override
    public void handleOnBackStarted (@NonNull BackEventCompat backEvent) {
      if (cancelBackPressTarget()) {
        Log.i("System didn't dispatch onBackCancelled / onBackPressed!");
      }
      notifyBackPressAvailabilityChanged();
      @BackPressMode int mode = backPressMode;
      SystemBackEventListener target;
      switch (mode) {
        case BackPressMode.NAVIGATE_BACK_IN_STACK:
          target = navigation;
          break;
        case BackPressMode.CLOSE_NAVIGATION_DRAWER:
          target = drawer;
          break;
        case BackPressMode.CUSTOM_ACTION_PERFORMED:
        case BackPressMode.SYSTEM_ACTION_REQUIRED:
          target = null;
          break;
        default:
          throw new AssertionError(Integer.toString(mode));
      }
      if (target != null && target.onSystemBackStarted(backEvent)) {
        backPressTarget = target;
      } else {
        backPressTarget = null;
      }
    }

    @Override
    public void handleOnBackCancelled () {
      cancelBackPressTarget();
    }

    @Override
    public void handleOnBackProgressed (@NonNull BackEventCompat backEvent) {
      if (backPressTarget != null) {
        backPressTarget.onSystemBackProgressed(backEvent);
      }
    }
  };

  private static boolean isBackPressActionAvailable (@BackPressMode int backPressMode) {
    return backPressMode != BackPressMode.SYSTEM_ACTION_REQUIRED;
  }

  private @BackPressMode int backPressMode = BackPressMode.SYSTEM_ACTION_REQUIRED;

  public void notifyBackPressAvailabilityChanged () {
    @BackPressMode int backPressMode = handleOnBackPress(false, false);
    this.backPressMode = backPressMode;
    boolean isEnabled = isBackPressActionAvailable(backPressMode);
    if (backPressedCallback.isEnabled() != isEnabled) {
      backPressedCallback.setEnabled(isEnabled);
    }
  }

  public void performBackPress (boolean fromTop) {
    Tgx101DiagHooks.onBack(fromTop ? "top" : "system"); // TGx101: diagnostics builds only
    Tgx101FrameTrace.start(this, "back"); // (user 2026-10-30, a blink after «back» at 11:20) diagnostics builds: the first frames
    if (handleOnBackPress(fromTop, true) == BackPressMode.SYSTEM_ACTION_REQUIRED) {
      backPressedCallback.setEnabled(false);
      getOnBackPressedDispatcher().onBackPressed();
    }
  }

  public @BackPressMode int handleOnBackPress (boolean fromTop, boolean commit) {
    if (isPasscodeShowing) {
      return BackPressMode.SYSTEM_ACTION_REQUIRED;
    }
    if (isProgressShowing) {
      if (progressListener != null && commit) {
        hideProgress(true);
      }
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    if (tooltipOverlayView != null && tooltipOverlayView.handleOnBackPress(commit)) {
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    if (dismissLastOpenWindow(false, true, fromTop, commit)) {
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    if (isCameraOpen) {
      if (commit) {
        closeCameraByBackPress();
      }
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    ViewController<?> selecting = navigation.getCurrentStackItem();
    // messages selected while a voice is recorded: Back takes the selection off first, the voice goes on
    if (recordAudioVideoController.tgx101Blocks() && !(selecting != null && selecting.inSelectMode() && recordAudioVideoController.tgx101VoiceGoesOn())) { // TGx101: a paused voice stays behind as the chat's draft
      if (commit) {
        recordAudioVideoController.onBackPressed();
      }
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    if (isAnimating(false)) {
      return BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    if (navigation.passBackPressToActivity(fromTop)) {
      return tgx101ExitAllowed(commit) ? BackPressMode.SYSTEM_ACTION_REQUIRED : BackPressMode.CUSTOM_ACTION_PERFORMED;
    }
    @BackPressMode int navigationBackPress = navigation.performOnBackPressed(fromTop, commit);
    if (navigationBackPress != BackPressMode.SYSTEM_ACTION_REQUIRED) {
      return navigationBackPress;
    }
    if (drawer != null && drawer.isVisible()) {
      if (commit) {
        drawer.close(0f, null);
      }
      return BackPressMode.CLOSE_NAVIGATION_DRAWER;
    } else {
      ViewController<?> c = navigation.getCurrentStackItem();
      if (c != null && (c.inSelectMode() || c.inSearchMode() || c.inCustomMode())) {
        navigationBackPress = navigation.performOnBackPressed(fromTop, commit);
        return navigationBackPress != BackPressMode.SYSTEM_ACTION_REQUIRED ?
          navigationBackPress :
          BackPressMode.CUSTOM_ACTION_PERFORMED;
      } else {
        return tgx101ExitAllowed(commit) ? BackPressMode.SYSTEM_ACTION_REQUIRED : BackPressMode.CUSTOM_ACTION_PERFORMED;
      }
    }
  }

  // TGx101 (4PDA request 2026-11-30 «подтверждение выхода — выход по двойному нажатию „Назад“, защита от случайного
  // сворачивания»; MagiX → Подтверждение): the first «Back» on the last screen only says so, the second within 2 s leaves
  private long tgx101ExitAskedAt;

  private boolean tgx101ExitAllowed (boolean commit) {
    if (!org.thunderdog.challegram.unsorted.Settings.instance().tgx101Confirm(org.thunderdog.challegram.unsorted.Settings.CONFIRM_EXIT)) return true;
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101ExitAskedAt < 2000) return true;
    if (commit) {
      tgx101ExitAskedAt = now;
      UI.showToast(R.string.Tgx101ConfirmExitToast, android.widget.Toast.LENGTH_SHORT);
      Tgx101Diag.mark("exit: the first «back» — asked to press again");
    }
    return false;
  }

  private boolean isKeyboardVisible;

  /** When the screen was last touched or let go (uptime): background work waits for a pause in the user's hands */
  public static volatile long tgx101LastTouchAt;

  public static boolean tgx101RecentlyTouched (long withinMs) {
    return android.os.SystemClock.uptimeMillis() - tgx101LastTouchAt < withinMs;
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent ev) {
    tgx101LastTouchAt = android.os.SystemClock.uptimeMillis();
    tgx101TrackFinger(ev);
    if (BuildConfig.TGX101_DIAG) { // TGx101: gesture log in diagnostics builds
      Object top = navigation != null ? navigation.getCurrentStackItem() : null;
      // Never log touches on the passcode / 2FA screens: tap positions on the keypad would reveal the PIN
      boolean secret = isPasscodeShowing
        || top instanceof org.thunderdog.challegram.ui.PasscodeController
        || top instanceof org.thunderdog.challegram.ui.PasscodeSetupController
        || top instanceof org.thunderdog.challegram.ui.PasswordController;
      if (!secret) {
        Tgx101DiagHooks.onTouch(ev, top);
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
          tgx101LogEdgeTouch(ev);
          tgx101CheckStuck();
        }
      }
    }
    return super.dispatchTouchEvent(ev);
  }

  // (user 2026-10-29 «системный назад не работает в темах»: right-edge swipes on the topics screen reached the app as plain
  // touches — the system didn't take them as back). A touch that starts at a side edge with gesture navigation tells
  // whether our back callback was on and which views keep the system's gesture away there
  private void tgx101LogEdgeTouch (MotionEvent ev) {
    // (vivo: its own gestures — Android's navigation mode reads «buttons» even with gestures on, so it isn't asked)
    if (Build.VERSION.SDK_INT < 29) return;
    View root = getWindow().getDecorView();
    float x = ev.getRawX();
    int edge = Screen.dp(24f);
    if (x > edge && x < root.getWidth() - edge) return;
    StringBuilder b = new StringBuilder("edge touch: ").append(x <= edge ? "left" : "right")
      .append(", nav mode ").append(Screen.isGesturalNavigationEnabled(getResources()) ? "gestures" : "buttons")
      .append(" at y ").append(Math.round(ev.getRawY() / Screen.density())).append("dp, back callback ")
      .append(backPressedCallback.isEnabled() ? "on" : "OFF").append(" (mode ").append(handleOnBackPress(false, false)).append(")");
    int[] loc = new int[2];
    int found = tgx101CollectExclusions(root, b, loc, 0);
    if (found == 0) b.append(", no exclusions");
    Tgx101Diag.mark(b.toString());
  }

  private static int tgx101CollectExclusions (View view, StringBuilder b, int[] loc, int found) {
    if (Build.VERSION.SDK_INT < 29 || found >= 6) return found;
    java.util.List<android.graphics.Rect> rects = view.getSystemGestureExclusionRects();
    if (!rects.isEmpty()) {
      view.getLocationOnScreen(loc);
      for (android.graphics.Rect r : rects) {
        b.append(found == 0 ? ", exclusions: " : "; ").append(view.getClass().getSimpleName())
          .append(view.isShown() ? "" : " (hidden)").append(" [").append(loc[0] + r.left).append(',').append(loc[1] + r.top)
          .append(" – ").append(loc[0] + r.right).append(',').append(loc[1] + r.bottom).append(']');
        if (++found >= 6) return found;
      }
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount() && found < 6; i++) {
        found = tgx101CollectExclusions(group.getChildAt(i), b, loc, found);
      }
    }
    return found;
  }

  public boolean isKeyboardVisible () {
    return isKeyboardVisible;
  }

  // TGx101 (user 2026-10-06 19:37 «мигнуло всё приложение после разблокировки», «скрывать клавиатуру — не выход»):
  // coming back to a chat whose keyboard was open, the first frame was drawn full height and the chat jumped when the
  // keyboard returned ~0.2 s later. Like the official app keeps the keyboard's room, we simply don't draw until the
  // keyboard is back (the previous screen stays meanwhile), at most 450 ms.
  private boolean tgx101KeyboardAtPause, tgx101HoldingDraw;
  private final android.view.ViewTreeObserver.OnPreDrawListener tgx101HoldDraw = () -> !tgx101HoldingDraw;

  // TGx101 (user 2026-10-07 «плавные анимации раскрытия приложения», mockup variants А + Б): coming back to the app.
  // А — opened from a notification on Android 12+: the system expands the notification into the window, so nothing
  // may hold the first frame. Б — every other return (another app, lock screen, older Android): the window fades in
  // from 92 % to full size in 220 ms.
  private boolean tgx101EnterPending;
  protected long tgx101NotificationOpenTime;

  @Override
  protected void onRestart () {
    super.onRestart();
    tgx101EnterPending = true;
  }

  private boolean tgx101SystemOpensFromNotification () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || android.os.SystemClock.uptimeMillis() - tgx101NotificationOpenTime >= 2000)
      return false;
    // Over the lock screen the system doesn't play its expand (Vivo 16:51, «из уведомления в чат „Долги“ анимации не было»)
    android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
    return km == null || !km.isKeyguardLocked();
  }

  private void tgx101PlayEnter () {
    if (!tgx101EnterPending)
      return;
    tgx101EnterPending = false;
    if (tgx101SystemOpensFromNotification()) {
      Tgx101Diag.mark("open animation: system (from notification)");
      return;
    }
    // user 2026-10-07 23:00 «когда мы успели поломать нормальные анимации на эти вспышки? верни как было»: the own fade
    // (Б) ran on top of the system's open animation — the window showed twice, ghosted. The system animation alone, as before
    if (tgx101EnterAfterScreenOff) {
      // user 2026-10-14 («после разблокировки никакой анимации — приложение просто появилось»; variant 2): the lock
      // screen plays nothing over us, so the app rises itself — from 96 % and transparent to full in 240 ms, once
      // the lock screen is gone (the window gets focus), not while it still covers us
      tgx101EnterAfterScreenOff = false;
      View content = findViewById(android.R.id.content);
      if (content != null) {
        content.animate().cancel();
        content.setAlpha(0f);
        content.setScaleX(.96f);
        content.setScaleY(.96f);
        tgx101RisePending = true;
        tgx101RiseWaitStart = 0;
        if (hasWindowFocus()) {
          tgx101Rise();
        } else {
          content.postDelayed(tgx101RiseRunnable, 1500); // never left invisible
        }
        return;
      }
    }
    Tgx101Diag.mark("open animation: system");
  }

  // TGx101 (user 2026-12-19 «окно поделиться из внешнего приложения появляется не плавно»; emulator frames: the share sheet
  // rose while the system still zoomed the window in): what waits for the window to be in place runs after its animation
  private boolean tgx101WindowEntering;
  private final java.util.ArrayList<Runnable> tgx101AfterEnter = new java.util.ArrayList<>();

  @Override
  public void onEnterAnimationComplete () {
    super.onEnterAnimationComplete();
    Tgx101Diag.mark("window: in place (" + tgx101AfterEnter.size() + " waiting)");
    tgx101WindowEntering = false;
    tgx101FlushAfterEnter();
  }

  private void tgx101FlushAfterEnter () {
    if (tgx101AfterEnter.isEmpty()) return;
    java.util.ArrayList<Runnable> list = new java.util.ArrayList<>(tgx101AfterEnter);
    tgx101AfterEnter.clear();
    for (Runnable r : list) r.run();
  }

  /** runs {@code r} once the window's entering animation is over (at once if none goes), at most {@code maxWaitMs} later */
  public void tgx101RunWhenInPlace (Runnable r, long maxWaitMs) {
    if (!tgx101WindowEntering) {
      r.run();
      return;
    }
    final boolean[] done = {false};
    Runnable once = () -> {
      if (done[0]) return;
      done[0] = true;
      r.run();
    };
    tgx101AfterEnter.add(once);
    getWindow().getDecorView().postDelayed(() -> {
      if (!done[0]) Tgx101Diag.mark("window: no «in place» in " + maxWaitMs + " ms — going on");
      tgx101AfterEnter.remove(once);
      once.run();
    }, maxWaitMs);
  }

  // TGx101 (user 2027-01-01 «сразу же было открыто поделиться окно, чтобы не было видно, что оно выезжает», variant А): the app
  // brought up by a share from another app draws nothing until the share window stands in its place — the launch picture (or
  // the other app) stays on the screen meanwhile, and the first frame has the window open. If it takes longer than
  // the longest wait, the app is shown without it and the window rises as before
  private boolean tgx101HoldingForShare;
  private int tgx101ShareHoldId;
  private @Nullable View tgx101HiddenForShare;

  public boolean tgx101IsHoldingForShare () {
    return tgx101HoldingForShare;
  }

  protected void tgx101HoldForShare (long maxMs, boolean coldStart) {
    final int id = ++tgx101ShareHoldId;
    final View decor = getWindow().getDecorView();
    // (emulator Android 4.2): before Android 12 the system's launch picture can't be told the app's theme — light over a dark
    // app. So at a cold start the window comes in at once, empty, in the theme's colour, and not when the sheet is ready
    final View content = coldStart && Build.VERSION.SDK_INT < Build.VERSION_CODES.S ? findViewById(android.R.id.content) : null;
    if (content != null) {
      tgx101HoldingForShare = true;
      tgx101HiddenForShare = content;
      content.setAlpha(0f);
    } else if (!tgx101HoldingForShare) {
      tgx101HoldingForShare = true;
      decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
        @Override
        public boolean onPreDraw () {
          if (tgx101HoldingForShare && tgx101HiddenForShare == null) return false;
          decor.getViewTreeObserver().removeOnPreDrawListener(this);
          return true;
        }
      });
    }
    handler.postDelayed(() -> {
      if (id == tgx101ShareHoldId) tgx101ReleaseForShare("not ready in " + maxMs + " ms");
    }, maxMs);
    Tgx101Diag.mark("share: first frame held for the share window");
  }

  public void tgx101ReleaseForShare (String why) {
    if (!tgx101HoldingForShare) return;
    tgx101HoldingForShare = false;
    if (tgx101HiddenForShare != null) {
      tgx101HiddenForShare.setAlpha(1f);
      tgx101HiddenForShare = null;
    }
    getWindow().getDecorView().invalidate();
    Tgx101Diag.mark("share: first frame let go — " + why);
  }

  /** runs {@code r} once the window, coming on the screen, has drawn its first frame (at once if it is already there) */
  public void tgx101AfterFirstDraw (Runnable r) {
    if (!tgx101WindowEntering) {
      r.run();
      return;
    }
    final View decor = getWindow().getDecorView();
    final boolean[] done = {false};
    final Runnable once = () -> {
      if (done[0]) return;
      done[0] = true;
      if (!isFinishing()) r.run();
    };
    decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        decor.getViewTreeObserver().removeOnPreDrawListener(this);
        decor.post(once); // after this frame
        return true;
      }
    });
    decor.postDelayed(once, 600);
  }

  private boolean tgx101SplashUp;

  /** the system's launch picture is still over the window */
  public boolean tgx101SplashUp () {
    return tgx101SplashUp;
  }

  private boolean tgx101EnterAfterScreenOff, tgx101RisePending;
  private boolean tgx101Rising;

  /** The window is scaling in after unlocking — on-screen positions of views are not their real ones */
  public boolean tgx101IsRising () {
    return tgx101Rising;
  }
  private final Runnable tgx101RiseRunnable = this::tgx101Rise;
  private boolean tgx101RiseAfterKeyboard;
  private long tgx101KeyboardGoneAt;

  private long tgx101RiseWaitStart;

  private void tgx101Rise () {
    if (!tgx101RisePending) return;
    View content = findViewById(android.R.id.content);
    if (content == null) {
      tgx101RisePending = false;
      return;
    }
    // log 00:28:44: the window gets focus while the lock screen is still sliding away — the rise played under it.
    // Wait (frame by frame, 3 s at most) until the system says the lock is really gone
    android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101RiseWaitStart == 0) tgx101RiseWaitStart = now;
    // …and, when the keyboard isn't coming back, until it has left (its slide down plays while we're still invisible)
    boolean imeLeaving = tgx101RiseAfterKeyboard && (isKeyboardVisible || now - tgx101KeyboardGoneAt < 300);
    if (((km != null && km.isKeyguardLocked()) || imeLeaving) && now - tgx101RiseWaitStart < 3000) {
      content.removeCallbacks(tgx101RiseRunnable);
      content.postDelayed(tgx101RiseRunnable, 16);
      return;
    }
    Tgx101Diag.mark("open animation: lock gone" + (tgx101RiseAfterKeyboard ? " and keyboard down" : "") + " after " + (now - tgx101RiseWaitStart) + " ms");
    tgx101RiseAfterKeyboard = false;
    tgx101RiseWaitStart = 0;
    tgx101RisePending = false;
    content.removeCallbacks(tgx101RiseRunnable);
    content.setPivotX(content.getWidth() / 2f);
    content.setPivotY(content.getHeight() / 2f);
    tgx101Rising = true;
    content.postDelayed(() -> tgx101Rising = false, 600); // never stuck if the animation is cut short
    content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240)
      .withEndAction(() -> tgx101Rising = false)
      .setInterpolator(Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? new android.view.animation.PathInterpolator(.05f, .7f, .1f, 1f) : AnimatorUtils.DECELERATE_INTERPOLATOR)
      .start();
    Tgx101Diag.mark("open animation: own rise after unlock");
  }

  private void tgx101HoldDrawForKeyboard () {
    if (tgx101SystemOpensFromNotification()) {
      tgx101KeyboardAtPause = false; // А: the system animation needs the first frame right away
    }
    if (!tgx101KeyboardAtPause || tgx101HoldingDraw)
      return;
    tgx101KeyboardAtPause = false;
    if (tgx101HeldInput != null && tgx101HeldInput.get() != null) {
      // (user 2026-12-11 «возвращаюсь в плюму — первую секунду не могу ей пользоваться, ничего не двигается, надо 2–3 свайпа»;
      // journal 14:14:24: first frame +863 ms, focus +882 ms): the keyboard comes back only once the window has focus, and
      // the window gets focus only once a frame is drawn — holding the frames for the keyboard waited out the whole 800 ms
      // with the app frozen. The chat keeps its keyboard room meanwhile (above), so it draws at once without a jump
      Tgx101Diag.mark("keyboard: frames not held — its room is kept");
      return;
    }
    View decor = getWindow().getDecorView();
    tgx101HoldingDraw = true;
    decor.getViewTreeObserver().addOnPreDrawListener(tgx101HoldDraw);
    // (user 2026-12-01 «12.55 был прыжок при переходе в чат», journal: the window's focus came 500 ms after the return, the keyboard at
    // 574 ms — the 450 ms hold let the chat out without its keyboard room, it went down and came back up 0.1 s later). Released at
    // once when the keyboard is up (onKeyboardStateChanged), this is only the longest wait
    decor.postDelayed(this::tgx101ReleaseDraw, 800);
    Tgx101Diag.mark("keyboard: holding the first frames until it is back");
  }

  /** TGx101 (user 2026-11-30 11:33 «когда открывал клавиатуру, экран мигнул чёрным»): the system first sent a keyboard
   *  animation of no height, the real one 44 ms later; between them the window shrank for the keyboard not there yet —
   *  the field jumped up and a black band showed under it. The chat holds its frames for that gap (released by the real
   *  animation's start, or after {@code ms}) */
  public void tgx101HoldDrawBriefly (long ms, String why) {
    if (tgx101HoldingDraw) return;
    View decor = getWindow().getDecorView();
    tgx101HoldingDraw = true;
    decor.getViewTreeObserver().addOnPreDrawListener(tgx101HoldDraw);
    decor.postDelayed(this::tgx101ReleaseDraw, ms);
    Tgx101Diag.mark("keyboard: frames held up to " + ms + " ms — " + why);
  }

  public void tgx101ReleaseHeldDraw () {
    tgx101ReleaseDraw();
  }

  private void tgx101ReleaseDraw () {
    if (!tgx101HoldingDraw)
      return;
    tgx101HoldingDraw = false;
    View decor = getWindow().getDecorView();
    decor.getViewTreeObserver().removeOnPreDrawListener(tgx101HoldDraw);
    decor.invalidate();
    tgx101PlayEnter(); // Б starts once the held frames are let through
  }

  @Override
  public void onKeyboardStateChanged (boolean visible) {
    if (!visible) tgx101KeyboardGoneAt = android.os.SystemClock.uptimeMillis();
    if (visible && tgx101HeldInput != null) {
      // the keyboard is in its kept place again: the hold ends (a quick close right after must not wait for it)
      final java.lang.ref.WeakReference<View> held = tgx101HeldInput;
      getWindow().getDecorView().postDelayed(() -> {
        if (tgx101HeldInput == held && isKeyboardVisible) {
          tgx101HeldInput = null;
          Tgx101Diag.mark("keyboard: back in its kept room — hold over");
        }
      }, 300);
    }
    if (visible && tgx101HoldingDraw) {
      // one more layout pass with the keyboard's room, then draw
      getWindow().getDecorView().postDelayed(this::tgx101ReleaseDraw, 32);
    }
    navigation.onKeyboardStateChanged(visible);
    Tgx101DiagHooks.onKeyboard(visible); // TGx101: diagnostics builds only
    this.isKeyboardVisible = visible;
    updatePopupBackPriority();
    if (statusBar != null) {
      statusBar.updateVisible();
    }
    if (BuildConfig.TGX101_DIAG) {
      getWindow().getDecorView().postDelayed(() -> tgx101LogWindowState("keyboard " + (visible ? "shown" : "hidden"), true), 300); // insets settled
    }
  }

  private boolean isCodeLanguagesWaiting;

  public boolean isCodeLanguagesWaiting () {
    return isCodeLanguagesWaiting;
  }

  public void setCodeLanguagesWaiting (boolean isWaiting) {
    this.isCodeLanguagesWaiting = isWaiting;
  }

  @Override
  public void closeAdditionalKeyboards () {
    // TODO?
  }

  @Override
  public final boolean handleMessage (Message msg) {
    switch (msg.what) {
      case OPEN_CAMERA_BY_TAP: {
        openCameraByTap((ViewController.CameraOpenOptions) msg.obj);
        break;
      }
      case DISPATCH_ACTIVITY_STATE: {
        if (activityState == UI.State.RESUMED) {
          if (!UI.setUiState(this, UI.State.RESUMED)) {
            TdlibManager.instance().watchDog().checkNetworkAvailability();
          }
        }
        break;
      }
    }
    return true;
  }

  @Override
  public boolean onTouch (View v, MotionEvent event) {
    return gestureController != null && !isProgressShowing && gestureController.onTouchEvent(event);
  }

  // Utils

  private boolean mIsKeyboardBlocked;
  public void setIsKeyboardBlocked (boolean blocked)
  {
    if (mIsKeyboardBlocked == blocked)
      return;

    mIsKeyboardBlocked = blocked;
    //TODO
  }

  private boolean mIsOrientationBlocked;

  public int getCurrentOrientation () {
    return currentOrientation;
  }

  private void setIsOrientationBlocked (boolean blocked) {
    if (mIsOrientationBlocked == blocked || mIsOrientationRequested)
      return;

    mIsOrientationBlocked = blocked;

    if (blocked) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
        requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
      } else {
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
          (rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_90)) {
          requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        } else if (currentOrientation == Configuration.ORIENTATION_PORTRAIT &&
          (rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_90)) {
          requestAndroidOrientationPortrait();
        } else if (currentOrientation == Configuration.ORIENTATION_LANDSCAPE &&
          (rotation == Surface.ROTATION_180 || rotation == Surface.ROTATION_270)) {
          requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE);
        } else {
          if (currentOrientation == Configuration.ORIENTATION_PORTRAIT &&
            (rotation == Surface.ROTATION_180 || rotation == Surface.ROTATION_270)) {
            requestAndroidOrientationPortrait();
          }
        }
      }
    } else {
      requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }
  }

  private void requestAndroidOrientationPortrait () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
      requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT);
    } else {
      requestAndroidOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
  }

  private void requestAndroidOrientation (int orientation) {
    try {
      setRequestedOrientation(orientation);
    } catch (Throwable t) {
      Log.e("Cannot request orientation", t);
    }
  }

  private boolean mIsOrientationRequested;
  public void setOrientation (int orientation) {
    mIsOrientationRequested = orientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    requestAndroidOrientation(orientation);
  }

  // Passcode

  private int savedStatusColor;
  private boolean isPasscodeShowing;
  @Nullable
  private PasscodeController passcodeController, dismissingPasscodeController;

  public boolean isPasscodeShowing () {
    return isPasscodeShowing;
  }

  private void removeAllWindows () {
    final int size = windows.size();
    for (int i = size - 1; i >= 0; i--) {
      windows.get(i).hideTemporarily();
    }
  }

  private void restoreAllWindows () {
    for (PopupLayout window : windows) {
      window.restoreIfHidden();
    }
  }

  public interface PasscodeListener {
    void onPasscodeShowing (BaseActivity context, boolean isShowing);
  }

  private final ArrayList<PasscodeListener> passcodeListeners = new ArrayList<>();

  public void showPasscode (boolean byUserLock) {
    if (isPasscodeShowing) {
      return;
    }
    savedStatusColor = UI.getStatusBarColor();
    setIsPasscodeShowing(true);
    updateNavigationBarColor();
    passcodeController = new PasscodeController(this, null);
    passcodeController.setPasscodeMode(PasscodeController.MODE_UNLOCK);
    passcodeController.onPrepareToShow();
    rootView.removeView(contentView);
    addToRoot(passcodeController.getValue(), true);
    passcodeController.onActivityResume();
    passcodeController.onFocus();

    if (byUserLock) {
      // TGx101: the lock screen fades in over the chats instead of popping up
      View wrap = passcodeController.getValue();
      wrap.setAlpha(0f);
      wrap.animate().alpha(1f).setDuration(180).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
     /* PasscodeController c = passcodeController;
      c.getWrap().setAlpha(0f);
      FactorAnimator animator = new FactorAnimator(0, new FactorAnimator.Target() {
        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          c.getWrap().setAlpha(factor);
          updateNavigationBarColor();
        }

        @Override
        public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
          updateNavigationBarColor();
        }
      }, Anim.DECELERATE_INTERPOLATOR, 100l);
      animator.animateTo(1f);*/
    }

    int defaultColor = HeaderView.defaultStatusColor();
    if (savedStatusColor != 0 && savedStatusColor != defaultColor) {
      UI.setStatusBarColor(defaultColor);
    }
  }

  public void addPasscodeListener (PasscodeListener listener) {
    passcodeListeners.add(listener);
  }

  public void removePasscodeListener (PasscodeListener listener) {
    passcodeListeners.remove(listener);
  }

  private CancellableRunnable navigationFocusTask;

  private void setIsPasscodeShowing (boolean isShowing) {
    if (this.isPasscodeShowing != isShowing) {
      this.isPasscodeShowing = isShowing;
      notifyBackPressAvailabilityChanged();
      // TGx101 (journal 2026-11-15: an animated emoji status went on under the passcode screen, 38 % of a core): every
      // gif and sticker in the app holds still under the lock; the chat list's pages too, the one on screen goes on
      org.thunderdog.challegram.loader.gif.GifActor.addFreezeReason(isShowing ? 1 : -1);
      if (navigation != null) {
        for (int i = 0; i < navigation.getStackSize(); i++) {
          ViewController<?> c = navigation.getStack().get(i);
          if (c instanceof org.thunderdog.challegram.ui.MainController) ((org.thunderdog.challegram.ui.MainController) c).tgx101HoldPages(isShowing);
        }
      }
      if (isShowing) {
        removeAllWindows();
      } else {
        restoreAllWindows();
      }
      setFullScreenFlag(FULLSCREEN_FLAG_PASSCODE, isShowing);
      if (isShowing) {
        if (navigationFocusTask != null) {
          navigationFocusTask.cancel();
          navigationFocusTask = null;
          // Navigation is still blurred, no need to call onBlur
        } else {
          navigation.onBlur();
        }
      } else {
        navigationFocusTask = new CancellableRunnable() {
          @Override
          public void act () {
            if (navigationFocusTask == this) {
              navigationFocusTask = null;
              navigation.onFocus();
            }
          }
        };
        navigationFocusTask.removeOnCancel(UI.getAppHandler());
        UI.post(navigationFocusTask, 100l);
      }
      int size = passcodeListeners.size();
      for (int i = size - 1; i >= 0; i--) {
        passcodeListeners.get(i).onPasscodeShowing(this, isShowing);
      }
      TGCallService.checkIncomingNotification();
    }
  }

  public void hidePasscode () {
    if (!isPasscodeShowing) {
      return;
    }
    navigation.onPrepareToShow();
    rootView.addView(contentView, isOwningCamera() ? 1 : 0);
    contentView.invalidate();
    setIsPasscodeShowing(false);
    final PasscodeController passcodeController = this.passcodeController;
    if (passcodeController != null) {
      this.dismissingPasscodeController = passcodeController;
      this.passcodeController = null;
      FactorAnimator animator = new FactorAnimator(0, new FactorAnimator.Target() {
        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          passcodeController.getValue().setAlpha(1f - factor);
          updateNavigationBarColor();
        }

        @Override
        public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
          rootView.removeView(passcodeController.getValue());
          passcodeController.destroy();
          if (dismissingPasscodeController == passcodeController) {
            dismissingPasscodeController = null;
          }
          updateNavigationBarColor();
        }
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, 100l);
      animator.animateTo(1f);
    }

    int defaultColor = HeaderView.defaultStatusColor();
    if (savedStatusColor != 0 && savedStatusColor != defaultColor) {
      UI.setStatusBarColor(savedStatusColor);
    }
  }

  // Fade view

  public @Nullable OverlayView getLayeredOverlayView () {
    return overlayViews.isEmpty() ? overlayView : overlayViews.get(overlayViews.size() - 1);
  }

  public OverlayView getOverlayView () {
    return overlayView;
  }

  public void showOverlayView (int color, int mode) {
    if (overlayView == null) {
      overlayView = new OverlayView(this);
      overlayView.setVisibility(View.GONE);
      overlayView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }
    if (overlayView.getParent() != null) {
      contentView.removeView(overlayView);
    }
    overlayView.setData(color, mode);
    if (mode != OverlayView.OVERLAY_MODE_DRAWER) {
      overlayView.setAlpha(0f);
    }
    overlayView.setVisibility(View.VISIBLE);
    Views.setLayerTypeOptionally(overlayView, View.LAYER_TYPE_HARDWARE);
    int i = drawer != null ? contentView.indexOfChild(drawer.getValue()) : -1;
    if (i == -1) {
      contentView.addView(overlayView);
    } else {
      contentView.addView(overlayView, i);
    }
  }

  public void removeOverlayView () {
    if (overlayView != null) {
      overlayView.setVisibility(View.GONE);
      Views.setLayerTypeOptionally(overlayView, View.LAYER_TYPE_NONE);
      contentView.removeView(overlayView);
    }
  }

  private TooltipOverlayView tooltipOverlayView;

  public TooltipOverlayView tooltipManager () {
    if (tooltipOverlayView == null) {
      tooltipOverlayView = new TooltipOverlayView(this);
      tooltipOverlayView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      tooltipOverlayView.setAvailabilityListener((overlayView, hasChildren) -> {
        if (hasChildren) {
          if (tooltipOverlayView.getParent() != null)
            return;
          addToRoot(tooltipOverlayView, true);
        } else {
          removeFromRoot(tooltipOverlayView);
        }
      });
    }
    return tooltipOverlayView;
  }

  private ReactionsOverlayView reactionsOverlayView;

  public ReactionsOverlayView reactionsOverlayManager () {
    if (reactionsOverlayView == null) {
      reactionsOverlayView = new ReactionsOverlayView(this);
      reactionsOverlayView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      /*reactionsOverlayView.setAvailabilityListener((overlayView, hasChildren) -> {
        if (hasChildren) {
          if (tooltipOverlayView.getParent() != null)
            return;
          addToRoot(tooltipOverlayView, true);
        } else {
          removeFromRoot(tooltipOverlayView);
        }
      });*/
      addToRoot(reactionsOverlayView, true);
    }
    return reactionsOverlayView;
  }


  // Progress view

  private boolean isProgressShowing, isProgressAnimating;
  private ProgressPopupListener progressListener;
  private ProgressWrap progressWrap;
  private ValueAnimator progressAnimator;

  private float progressFactor;

  private static final float MIN_PROGRESS_SCALE = .85f;
  private static final long PROGRESS_DURATION = 220l;

  public void setProgressFactor (float progress) {
    if (progressFactor != progress) {
      progressFactor = progress;
      final float scale = MIN_PROGRESS_SCALE + (1f - MIN_PROGRESS_SCALE) * progress;
      progressWrap.setScaleX(scale);
      progressWrap.setScaleY(scale);
      progressWrap.setAlpha(progress);
      overlayView.setAlpha(.6f * progress);
    }
  }

  public void showProgress (String message, ProgressPopupListener listener) {
    if (isProgressShowing) {
      progressWrap.setMessage(message);
      return;
    }
    isProgressShowing = true;
    notifyBackPressAvailabilityChanged();
    final boolean firstTime;
    if (progressWrap == null) {
      progressWrap = new ProgressWrap(this);
      progressWrap.addThemeListeners(themeList);
      firstTime = true;
    } else {
      firstTime = false;
    }
    progressWrap.setMessage(message);
    progressListener = listener;

    if (isProgressAnimating) return;
    isProgressAnimating = true;

    showOverlayView(0xff000000, OverlayView.OVERLAY_MODE_PROGRESS);
    overlayView.setTranslationX(0f);
    overlayView.setTranslationY(0f);
    overlayView.setUnlockable(null);

    if (progressWrap.getParent() != null) {
      contentView.removeView(progressWrap);
    }

    progressWrap.setAlpha(0f);
    progressWrap.setScaleX(MIN_PROGRESS_SCALE);
    progressWrap.setScaleY(MIN_PROGRESS_SCALE);
    contentView.addView(progressWrap);

    // FIXME with implements
    progressAnimator = AnimatorUtils.simpleValueAnimator();
    progressAnimator.addUpdateListener(animation -> setProgressFactor(AnimatorUtils.getFraction(animation)));
    progressAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    progressAnimator.setDuration(PROGRESS_DURATION);
    progressAnimator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        isProgressAnimating = false;
        BaseActivity.this.progressAnimator = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
          if (firstTime && progressWrap != null && progressWrap.getProgress() != null) {
            progressWrap.getProgress().setVisibility(View.GONE);
            progressWrap.getProgress().setVisibility(View.VISIBLE);
          }
        }
      }
    });

    if (progressWrap.getProgress() != null) {
      progressWrap.getProgress().setVisibility(View.GONE);
      progressWrap.getProgress().setVisibility(View.VISIBLE);
    }
    AnimatorUtils.startAnimator(progressWrap, progressAnimator);
  }

  public void hideProgress (boolean forced) {
    if (progressAnimator != null) {
      progressAnimator.cancel();
      progressAnimator = null;
      isProgressAnimating = false;
    }

    if (delayedProgress != null) {
      delayedProgress.cancel();
    }

    if (!isProgressShowing) return;

    if (progressListener != null) {
      if (forced) {
        progressListener.onClose();
      }
      progressListener = null;
    }

    isProgressShowing = false;
    isProgressAnimating = true;
    notifyBackPressAvailabilityChanged();

    ValueAnimator obj;
    obj = AnimatorUtils.simpleValueAnimator();
    obj.addUpdateListener(animation -> setProgressFactor(1f - AnimatorUtils.getFraction(animation)));
    obj.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    obj.setDuration(PROGRESS_DURATION);
    obj.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        isProgressAnimating = false;
        removeOverlayView();
        contentView.removeView(progressWrap);
      }
    });
    obj.start();
  }

  private CancellableRunnable delayedProgress;

  public void showProgressDelayed (final String message, final ProgressPopupListener listener, long delay) {
    if (delayedProgress != null) {
      delayedProgress.cancel();
    }
    delayedProgress = new CancellableRunnable() {
      @Override
      public void act () {
        showProgress(message, listener);
      }
    };
    UI.post(delayedProgress, delay);
  }

  // Popup

  private static final float POPUP_OVERLAY_ALPHA = .3f;

  public static class PopupAnimation {
    private final View target, overlay;
    private final float startY, diffY;
    private final float startAlpha, diffAlpha;

    public PopupAnimation (View target, View overlay, float startY, float endY, float startAlpha, float endAlpha) {
      this.target = target;
      this.overlay = overlay;
      this.startY = startY;
      this.diffY = endY - startY;
      this.startAlpha = startAlpha;
      this.diffAlpha = endAlpha - startAlpha;
    }

    public void setFactor (float factor) {
      if (target != null) {
        target.setTranslationY(startY + diffY * factor);
      }
      if (overlay != null) {
        overlay.setAlpha(startAlpha + diffAlpha * factor);
      }
    }
  }

  public final void hideSoftwareKeyboard () {
    final ViewController<?> controller = navigation.getCurrentStackItem();
    if (controller != null) {
      controller.hideSoftwareKeyboard();
    }
    PopupLayout popupLayout = getCurrentPopupWindow();
    if (popupLayout != null) {
      popupLayout.hideSoftwareKeyboard();
    }
  }

  private final ArrayList<OverlayView> overlayViews = new ArrayList<>();

  public PopupLayout getCurrentPopupWindow () {
    return windows.isEmpty() ? null : windows.get(windows.size() - 1);
  }

  private static boolean isContextual (View view) {
    return view instanceof OptionsLayout || view instanceof MenuMoreWrap /*|| view instanceof StickerPreviewView*/;
  }

  private static boolean isContextual (ViewController<?> c) {
    return c instanceof InstantViewController || (c instanceof MediaViewController && ((MediaViewController) c).getMode() != MediaViewController.MODE_GALLERY);
  }

  public void hideContextualPopups (boolean byNavigation) {
    if (!windows.isEmpty()) {
      final int size = windows.size();
      for (int i = size - 1; i >= 0; i--) {
        PopupLayout window = windows.get(i);
        View boundView = window.getBoundView();
        ViewController<?> boundController = window.getBoundController();
        if (isContextual(boundView) || (byNavigation && boundView instanceof StickerSetWrap) || (boundView instanceof MediaLayout && !((navigation.getCurrentStackItem() instanceof MessagesController) || (((MediaLayout) boundView).getMode() == MediaLayout.MODE_AVATAR_PICKER))) || (byNavigation && isContextual(boundController)) ) {
          window.hideWindow(true);
        }
      }
    }
  }

  public boolean isWindowPopupShowing () {
    return windows != null && !windows.isEmpty();
  }

  public View getContentView () {
    return contentView;
  }

  public RootFrameLayout getRootView () {
    return rootView;
  }

  public int getVisibleContentHeight () {
    if (Settings.instance().useEdgeToEdge()) {
      return rootView.getInnerContentHeight();
    } else {
      return contentView.getMeasuredHeight();
    }
  }

  public int getControllerWidth (View view) {
    int viewWidth = view.getMeasuredWidth();
    return viewWidth != 0 ? viewWidth : navigation.getValue().getMeasuredWidth();
  }

  // StickerPreview

  private PopupLayout stickerPreviewWindow;
  private StickerPreviewView stickerPreview;
  private View stickerPreviewControllerView;

  public void openStickerPreview (Tdlib tdlib, StickerSmallView stickerView, TGStickerObj sticker, int cx, int cy, int maxWidth, int viewportHeight, boolean disableEmojis) {
    if (stickerPreview != null) {
      return;
    }

    stickerPreviewControllerView = stickerView;

    stickerPreview = new StickerPreviewView(this);
    stickerPreview.setControllerView(stickerView);
    stickerPreview.setSticker(tdlib, sticker, cx, cy, maxWidth, viewportHeight, disableEmojis);

    stickerPreviewWindow = new PopupLayout(this);
    stickerPreviewWindow.setBackListener(stickerPreview);
    stickerPreviewWindow.setOverlayStatusBar(true);
    stickerPreviewWindow.init(true);
    stickerPreviewWindow.setNeedRootInsets();
    stickerPreviewWindow.showAnimatedPopupView(stickerPreview, stickerPreview);
  }

  public void openStickerPreview (Tdlib tdlib, View viewHolder, StickerPreviewView.PreviewCallback callback, TGStickerObj sticker, int cx, int cy, int maxWidth, int viewportHeight, boolean disableEmojis) {
    if (stickerPreview != null) {
      return;
    }

    stickerPreviewControllerView = viewHolder;

    stickerPreview = new StickerPreviewView(this);
    stickerPreview.setPreviewCallback(viewHolder, callback);
    stickerPreview.setSticker(tdlib, sticker, cx, cy, maxWidth, viewportHeight, disableEmojis);

    stickerPreviewWindow = new PopupLayout(this);
    stickerPreviewWindow.setBackListener(stickerPreview);
    stickerPreviewWindow.setOverlayStatusBar(true);
    stickerPreviewWindow.init(true);
    stickerPreviewWindow.setNeedRootInsets();
    stickerPreviewWindow.showAnimatedPopupView(stickerPreview, stickerPreview);
  }

  public void openStickerMenu (View stickerView, TGStickerObj sticker) {
    if (this.stickerPreview != null && stickerPreviewControllerView == stickerView) {
      stickerPreview.openMenu(sticker);
    }
  }

  public void dispatchStickerMenuTouchEvent (MotionEvent e) {
    if (stickerPreview != null) {
      stickerPreview.dispatchMenuTouchEvent(e);
    }
  }

  public void replaceStickerPreview (TGStickerObj sticker, int cx, int cy) {
    if (stickerPreview != null) {
      stickerPreview.replaceSticker(sticker, cx, cy);
    }
  }

  /** the hold preview on the screen now: the question before sending goes on from it */
  public @Nullable StickerPreviewView tgx101StickerPreview () {
    return stickerPreview;
  }

  public @Nullable View tgx101StickerPreviewSource () {
    return stickerPreview != null ? stickerPreviewControllerView : null;
  }

  public void closeStickerPreview () {
    if (stickerPreviewWindow != null) {
      stickerPreviewWindow.hideWindow(true);
      stickerPreviewWindow = null;
      stickerPreview = null;
    }
  }

  // ReactionPreview

  public void openReactionPreview (Tdlib tdlib, StickerSmallView stickerView, TGReaction reaction, @Nullable TGStickerObj effectAnimation, int cx, int cy, int maxWidth, int viewportHeight, boolean disableEmojis) {
    if (stickerPreview != null) {
      return;
    }

    stickerPreviewControllerView = stickerView;

    stickerPreview = new StickerPreviewView(this);
    stickerPreview.setControllerView(stickerView);
    stickerPreview.setReaction(tdlib, reaction, effectAnimation, cx, cy, maxWidth, viewportHeight, disableEmojis);

    stickerPreviewWindow = new PopupLayout(this);
    stickerPreviewWindow.setBackListener(stickerPreview);
    stickerPreviewWindow.setOverlayStatusBar(true);
    stickerPreviewWindow.init(true);
    stickerPreviewWindow.setNeedRootInsets();
    stickerPreviewWindow.showAnimatedPopupView(stickerPreview, stickerPreview);
  }

  public void replaceReactionPreview (TGReaction reaction, int cx, int cy) {
    if (stickerPreview != null) {
      stickerPreview.replaceReaction(reaction, cx, cy);
    }
  }

  public void replaceReactionPreviewCords (int cx, int cy) {
    if (stickerPreview != null) {
      stickerPreview.replaceStartCords(cx, cy);
    }
  }

  // Force touch

  private PopupLayout forceTouchWindow;
  private ForceTouchView forceTouchView;

  public boolean openForceTouch (ForceTouchView.ForceTouchContext context) {
    if (forceTouchWindow != null) {
      return false;
    }

    forceTouchView = new ForceTouchView(this);
    try {
      forceTouchView.initWithContext(context);
    } catch (Throwable t) {
      Log.e("Unable to open force touch preview", t);
      if (BuildConfig.DEBUG && t instanceof RuntimeException) {
        throw (RuntimeException) t;
      }
      return false;
    }

    forceTouchWindow = new PopupLayout(this);
    forceTouchWindow.setOverlayStatusBar(true);
    if (Device.NEED_FORCE_TOUCH_ROOT_INSETS) {
      // forceTouchWindow.setNeedRootInsets();
    }
    forceTouchWindow.init(true);
    forceTouchWindow.setNeedFullScreen(Settings.instance().useEdgeToEdge());
    if (!context.allowFullscreen()) {
      forceTouchWindow.setNeedRootInsets();
    }
    if (context.needHideKeyboard()) {
      forceTouchWindow.setHideKeyboard();
    }
    // closed some other way (the back key): the next preview must still open
    final PopupLayout tgx101Window = forceTouchWindow;
    tgx101Window.setDismissListener(popup -> {
      if (forceTouchWindow == tgx101Window) {
        forceTouchWindow = null;
        forceTouchView = null;
      }
    });
    // a new finger on the preview while none is held under it: the one that opened it has gone
    tgx101StickyPreview = context.tgx101Sticky;
    if (tgx101StickyPreview) {
      // (user 2026-12-09 13:10 «нажатие на другую область вне этого окна — закрывается, но всплывающее меню остаётся»)
      forceTouchWindow.setDismissOtherPopUps(false);
    }
    if (!tgx101StickyPreview) tgx101Window.tgx101OnNewTouch = () -> {
      if (forceTouchWindow == tgx101Window && !tgx101FingerDown) {
        Tgx101Diag.mark("preview by a long press: left with no finger — closed by a new touch");
        closeForceTouch();
      }
    };
    forceTouchWindow.showAnimatedPopupView(forceTouchView, forceTouchView);
    if (!tgx101FingerDown && !tgx101StickyPreview) tgx101CloseOrphanPreview(700); // opened with no finger on the screen at all
    if (BuildConfig.TGX101_DIAG) {
      tgx101ForceTouchAt = android.os.SystemClock.uptimeMillis();
      tgx101ForceTouchLogged = false;
      Object top = navigation != null ? navigation.getCurrentStackItem() : null;
      Tgx101Diag.mark("preview by a long press: opened over " + (top != null ? top.getClass().getSimpleName() : "?") + ", " + forceTouchView.getClass().getSimpleName() + (context.allowFullscreen() ? ", full screen" : ""));
    }
    return true;
  }

  public void processForceTouchMoveEvent (float x, float y, float startX, float startY) {
    if (forceTouchWindow != null) {
      forceTouchView.processMoveEvent(x, y, startX, startY);
    }
  }

  // (4PDA 2026-11-15, Android 15 «на пол экрана профиль человека замерзает и никак от него не избавиться, пока заново
  // не зайдёшь»): the long-press preview should go when the finger lifts. When a new touch comes while one is still up,
  // the journal says how long it has been up and what the window is doing
  private long tgx101ForceTouchAt;
  private boolean tgx101ForceTouchLogged;
  private long tgx101StuckLoggedAt;

  private void tgx101CheckStuck () {
    long now = android.os.SystemClock.uptimeMillis();
    if (forceTouchWindow != null && tgx101ForceTouchAt != 0 && now - tgx101ForceTouchAt > 1500 && !tgx101ForceTouchLogged) {
      tgx101ForceTouchLogged = true;
      Tgx101Diag.mark("preview by a long press: STILL OPEN " + (now - tgx101ForceTouchAt) / 1000 + " s after it opened and a new finger came — window " +
        (forceTouchWindow.getParent() != null ? "attached" : "detached") + ", shown " + forceTouchWindow.isShown() + ", alpha " + Math.round(forceTouchWindow.getAlpha() * 100) + " %" +
        ", windows " + windows.size() + ", " + Tgx101DiagHooks.offPlace(forceTouchView));
    }
    if (now - tgx101StuckLoggedAt < 3000) return;
    StringBuilder b = new StringBuilder();
    if (navigation != null && navigation.isAnimating()) b.append("a screen change still going");
    for (PopupLayout w : windows) {
      if (w == forceTouchWindow) continue;
      View content = w.getChildCount() > 0 ? w.getChildAt(w.getChildCount() - 1) : null;
      // only a window moved by a big part of itself: a menu standing at the right or a short slide is its normal place
      boolean farOff = content != null && content.getWidth() > 0 && content.getHeight() > 0 &&
        (Math.abs(content.getTranslationX()) > content.getWidth() * .3f || Math.abs(content.getTranslationY()) > content.getHeight() * .3f);
      String off = farOff ? Tgx101DiagHooks.offPlace(content) : "";
      if (!off.isEmpty()) b.append(b.length() > 0 ? "; " : "").append("window ").append(content.getClass().getSimpleName()).append(" ").append(off);
    }
    Object top = navigation != null ? navigation.getCurrentStackItem() : null;
    if (top instanceof org.thunderdog.challegram.navigation.ViewController) {
      String off = Tgx101DiagHooks.offPlace(((org.thunderdog.challegram.navigation.ViewController<?>) top).getWrapUnchecked());
      if (!off.isEmpty()) b.append(b.length() > 0 ? "; " : "").append(top.getClass().getSimpleName()).append(" ").append(off);
    }
    if (b.length() > 0) {
      tgx101StuckLoggedAt = now;
      Tgx101Diag.mark("touch found the screen not settled: " + b + (navigation != null ? ", stack " + navigation.getStackSize() : ""));
    }
  }

  // TGx101 (4PDA 2026-11-15, Android 15 «на пол экрана профиль человека замерзает и никак от него не избавиться»): the
  // preview lives only while its finger is down. If the finger has lifted and the view that opened it did not close
  // it (it was recycled, or the preview came up late), it is closed from here
  private boolean tgx101FingerDown;
  private int tgx101FingerX;

  /** where on the screen the last touch began: a setting's choices open under it */
  public int tgx101FingerDownX () {
    return tgx101FingerX;
  }

  /** every touch of the app's windows passes here — the activity's own and its popup windows' */
  public void tgx101TrackFinger (MotionEvent ev) {
    org.thunderdog.challegram.navigation.Tgx101CompactMenu.onTouch(ev); // where an options card opens
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101FingerDown = true;
        tgx101FingerX = Math.round(ev.getRawX());
        break;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        tgx101FingerDown = false;
        tgx101CloseOrphanPreview(400);
        break;
    }
  }

  private boolean tgx101StickyPreview;

  private void tgx101CloseOrphanPreview (long delay) {
    final PopupLayout window = forceTouchWindow;
    if (window == null || tgx101StickyPreview) return;
    UI.post(() -> {
      if (forceTouchWindow == window && !tgx101FingerDown) {
        Tgx101Diag.mark("preview by a long press: left with no finger — closed");
        closeForceTouch();
      }
    }, delay);
  }

  public void closeForceTouch () {
    if (forceTouchWindow != null) {
      if (BuildConfig.TGX101_DIAG) {
        Tgx101Diag.mark("preview by a long press: closed after " + (android.os.SystemClock.uptimeMillis() - tgx101ForceTouchAt) + " ms");
        tgx101ForceTouchAt = 0;
      }
      forceTouchWindow.hideWindow(true);
      forceTouchWindow = null;
      forceTouchView = null;
    }
  }

  // Inline results

  private StickersSuggestionsLayout emojiSuggestionsWrap;
  private InlineResultsWrap inlineResultsView;

  public void updateHackyOverlaysPositions () {
    if (emojiSuggestionsWrap != null && emojiSuggestionsWrap.getParent() != null) {
      emojiSuggestionsWrap.updatePosition(true);
    }
    if (inlineResultsView != null && inlineResultsView.getParent() != null) {
      inlineResultsView.updatePosition(true);
    }
    roundVideoController.checkLayout();
    if (tooltipOverlayView != null) {
      tooltipOverlayView.reposition();
    }
    if (reactionsOverlayView != null) {
      reactionsOverlayView.reposition();
    }
  }

  public void showInlineResults (ViewController<?> context, Tdlib tdlib, @Nullable ArrayList<InlineResult<?>> results, boolean needBackground, @Nullable InlineResultsWrap.LoadMoreCallback callback) {
    showInlineResults(context, tdlib, results, needBackground, callback, null, null);
  }

  public void showInlineResults (ViewController<?> context, Tdlib tdlib, @Nullable ArrayList<InlineResult<?>> results, boolean needBackground, @Nullable InlineResultsWrap.LoadMoreCallback callback, @Nullable RecyclerView.OnScrollListener scrollCallback, @Nullable StickerSmallView.StickerMovementCallback stickerMovementCallback) {
    if (inlineResultsView == null) {
      if (results == null || results.isEmpty()) {
        return;
      }

      inlineResultsView = new InlineResultsWrap(this);
    }

    if (results != null && !results.isEmpty() && inlineResultsView.getParent() == null) {
      addToRoot(inlineResultsView, false);
    }

    inlineResultsView.showItems(context, results, needBackground, callback, scrollCallback, stickerMovementCallback, !context.isFocused());
  }

  public void addInlineResults (ViewController<?> context, ArrayList<InlineResult<?>> results, InlineResultsWrap.LoadMoreCallback callback) {
    addInlineResults(context, results, callback, null, null);
  }

  public void addInlineResults (ViewController<?> context, ArrayList<InlineResult<?>> results, InlineResultsWrap.LoadMoreCallback callback, @Nullable RecyclerView.OnScrollListener scrollCallback, @Nullable StickerSmallView.StickerMovementCallback stickerMovementCallback) {
    if (inlineResultsView != null) {
      inlineResultsView.addItems(context, results, callback, scrollCallback, stickerMovementCallback);
    }
  }

  public void setInlineResultsHidden (MessagesController controller, boolean hidden) {
    if (inlineResultsView != null && inlineResultsView.getTdlibDelegate() == controller) {
      inlineResultsView.updatePosition(false);
      inlineResultsView.setHidden(hidden);
    }
  }

  public boolean areInlineResultsVisible () {
    return inlineResultsView != null && inlineResultsView.isDisplayingItems();
  }

  @Nullable
  public InlineResultsWrap getInlineResultsView () {
    return inlineResultsView;
  }

  public void destroyStickersSuggestions (StickersSuggestionsLayout layout) {
    if (emojiSuggestionsWrap == layout) {
      emojiSuggestionsWrap = null;
    }
  }

  public void setEmojiSuggestions (MessagesController context, @Nullable ArrayList<TGStickerObj> stickers, @Nullable RecyclerView.OnScrollListener scrollCallback, StickersSuggestionsLayout.Delegate choosingDelegate) {
    if (emojiSuggestionsWrap == null) {
      emojiSuggestionsWrap = new StickersSuggestionsLayout(context.context());
      emojiSuggestionsWrap.setId(R.id.view_customEmojiSuggestions);
      emojiSuggestionsWrap.init(context, true);
    }
    emojiSuggestionsWrap.setChoosingDelegate(choosingDelegate);
    emojiSuggestionsWrap.setOnScrollListener(scrollCallback);
    emojiSuggestionsWrap.setStickers(context, stickers);
  }

  public void updateEmojiSuggestionsPosition (boolean needTranslate) {
    if (emojiSuggestionsWrap != null) {
      emojiSuggestionsWrap.updatePosition(needTranslate);
    }
  }

  public void addEmojiSuggestions (MessagesController context, ArrayList<TGStickerObj> stickers) {
    if (emojiSuggestionsWrap != null && stickers != null && !stickers.isEmpty()) {
      emojiSuggestionsWrap.addStickers(context, stickers);
    }
  }

  public void setEmojiSuggestionsVisible (boolean visible) {
    if (emojiSuggestionsWrap != null) {
      if (visible) {
        emojiSuggestionsWrap.updatePosition(false);
      }
      emojiSuggestionsWrap.setStickersVisible(visible);
    }
  }

  public boolean hasEmojiSuggestions () {
    return emojiSuggestionsWrap != null && emojiSuggestionsWrap.hasStickers();
  }

  public boolean isEmojiSuggestionsVisible () {
    return emojiSuggestionsWrap != null && emojiSuggestionsWrap.isStickersVisible();
  }

  @Nullable
  public StickersSuggestionsLayout getEmojiSuggestionsView () {
    return emojiSuggestionsWrap;
  }

  // etc

  @Override
  public void onSaveInstanceState (Bundle outState) {
    gestureController.onCancel();
    try {
      super.onSaveInstanceState(outState);
    } catch (Throwable t) {
      Tracer.onUiError(t);
      throw t;
    }
  }


  public void putActivityResultHandler (int requestCode, ActivityResultHandler handler) {
    if (handler != null) {
      activityResultHandlers.put(requestCode, handler);
    } else {
      activityResultHandlers.remove(requestCode);
    }
  }

  @Override
  protected void onActivityResult (int requestCode, int resultCode, Intent data) {
    // TODO rework to registerForActivityResult
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == Intents.ACTIVITY_RESULT_GOOGLE_PLAY_UPDATE) {
      appUpdater.onGooglePlayFlowActivityResult(resultCode, data);
      return;
    }
    final int handlerIndex = activityResultHandlers.indexOfKey(requestCode);
    if (handlerIndex >= 0) {
      ActivityResultHandler handler = activityResultHandlers.valueAt(handlerIndex);
      activityResultHandlers.removeAt(handlerIndex);
      handler.onActivityResult(requestCode, resultCode, data);
      return;
    }
    ViewController<?> c = navigation.getStack().getCurrent();
    if (c instanceof ActivityResultHandler) {
      ((ActivityResultHandler) c).onActivityResult(requestCode, resultCode, data);
    }
    if (!windows.isEmpty()) {
      final int size = windows.size();
      for (int i = size - 1; i >= 0; i--) {
        windows.get(i).onActivityResult(requestCode, resultCode, data);
      }
    }


    /*if (resultCode == Activity.RESULT_OK) {

    } else {
      if (c != null && c instanceof ActivityResultCancelHandler) {
        ((ActivityResultCancelHandler) c).onActivityResultCancel(requestCode, resultCode);
      }
      if (currentPopup != null && currentPopup instanceof ActivityResultCancelHandler) {
        ((ActivityResultCancelHandler) currentPopup).onActivityResultCancel(requestCode, resultCode);
      }
      if (!windows.isEmpty()) {
        final int size = windows.size();
        for (int i = size - 1; i >= 0; i--) {
          windows.get(i).onActivityResultCancel(requestCode, resultCode);
        }
      }
    }*/
  }

  // popup

  private final ArrayList<PopupLayout> windows = new ArrayList<>();
  private RootDrawable rootDrawable;

  public void setRootDrawable (RootDrawable d) {
    this.rootDrawable = d;
  }

  public void setContentHiddenUnderLastPopup (boolean isHidden) {
    if (rootDrawable != null) {
      rootDrawable.setDisabled(isHidden);
    }
    final int visibility = isHidden ? View.GONE : View.VISIBLE;
    navigation.getValue().setVisibility(visibility);
    for (int i = 0; i < windows.size() - 1; i++) {
      windows.get(i).setVisibility(visibility);
    }
  }

  public void showPopupWindow (PopupLayout window) {
    if (isActivityBusyWithSomething()) {
      boolean exit = true;

      if (window.tgx101AllowWhileBusy || (window.getBoundController() instanceof MediaViewController && ((MediaViewController) window.getBoundController()).isFromCamera()) || window.getBoundView() instanceof OptionsLayout || window.getBoundView() instanceof MenuMoreWrap) {
        exit = false;
      } else if (!windows.isEmpty()) {
        PopupLayout firstWindow = windows.get(0);
        if ((firstWindow.getBoundController() instanceof MediaViewController && ((MediaViewController) firstWindow.getBoundController()).isFromCamera()) || firstWindow.getBoundView() instanceof OptionsLayout || firstWindow.getBoundView() instanceof MenuMoreWrap) {
          exit = false;
        }
      }

      if (exit) {
        window.onActivityDestroy();
        return;
      }
    }
    if (window.needDismissOtherPopUps()) {
      // TGx101 (user 2026-12-03 22:28 «мигание»): a menu that gives way to a new window fades under it — its circular
      // reveal took the plate at once and left the item texts over the chat for a few frames
      for (PopupLayout other : windows) if (isContextual(other.getBoundView())) other.tgx101SetFadeOutOnHide();
      hideContextualPopups(false);
    }
    // TGx101 (user 2026-10-11 «клавиатура сворачивается даже когда просто нажимаешь на скрепку и возвращаешься назад»): a
    // window over the chat (attach menu, media viewer…) that takes the keyboard away gives it back when the last one closes
    if (windows.isEmpty() && isKeyboardVisible && getCurrentFocus() instanceof org.thunderdog.challegram.component.chat.InputView) {
      tgx101RestoreInput = new java.lang.ref.WeakReference<>(getCurrentFocus());
    } else if (windows.isEmpty()) {
      tgx101RestoreInput = null;
    }
    windows.add(window);
    window.tgx101AddedAt = android.os.SystemClock.uptimeMillis();
    PopupLayout.tgx101ShownCount++;
    UI.post(this::updatePopupBackPriority);
    Tgx101DiagHooks.onPopup(window, window.getBoundController() != null ? window.getBoundController() : window.getBoundView(), true); // TGx101
    checkDisallowScreenshots();
    window.showBoundWindow(rootView);
    if (isPasscodeShowing) {
      window.hideTemporarily();
    }
    notifyBackPressAvailabilityChanged();
    // (emulator Android 16, 2026-12-24): asked before the menu was on screen, «back» stayed with the system — over a chat's
    // menu in the chat list it left the app, the menu still open
    UI.post(this::notifyBackPressAvailabilityChanged);
  }

  public boolean hasAnimatingWindow () {
    for (int i = windows.size() - 1; i >= 0; i--) {
      PopupLayout window = windows.get(i);
      if (!window.hadCompletelyShown() && !window.tgx101HandingOff) {
        // TGx101 (user 2026-11-10 16:15 «тап не работает»): a message menu opened and the chat swiped away while it was
        // still opening — its window went with the chat, but it stayed here «still opening» and every chat tap after that
        // was refused as navigation in progress. A window gone from the screen for half a second holds nothing any more
        if (!androidx.core.view.ViewCompat.isAttachedToWindow(window) && android.os.SystemClock.uptimeMillis() - window.tgx101AddedAt > 500) {
          Tgx101Diag.mark("popup " + window + ": gone from the screen while still opening — dropped, navigation free");
          windows.remove(i);
          notifyBackPressAvailabilityChanged();
          continue;
        }
        // TGx101 (user 2026-12-02 «18.17 не мог выйти из чата», journal 18:16:25–18:16:57): a message menu, opened over the keyboard
        // in a window of its own a second after the app came back from a notification, never got on screen — the taps went to
        // the chat under it — yet it stayed «still opening» for 33 s and held every back swipe and menu until the header's arrow.
        // An opening takes half a second: one not done in 1.5 s is dropped and closed
        if (android.os.SystemClock.uptimeMillis() - window.tgx101AddedAt > 1500) {
          Tgx101Diag.mark("popup " + window + ": still opening after " + (android.os.SystemClock.uptimeMillis() - window.tgx101AddedAt) + " ms (attached " + androidx.core.view.ViewCompat.isAttachedToWindow(window) + ", shown " + window.isShown() + ", window visibility " + window.getWindowVisibility() + ", focus " + window.hasWindowFocus() + ", " + window.getWidth() + "x" + window.getHeight() + ") — closed, navigation free");
          windows.remove(i);
          notifyBackPressAvailabilityChanged();
          UI.post(() -> {
            try {
              window.hideWindow(false);
            } catch (Throwable t) {
              Tgx101Diag.mark("popup: closing a stuck window failed " + t);
            }
          });
          continue;
        }
        return true;
      }
    }
    return false;
  }

  public boolean tgx101HasOverKeyboard (PopupLayout except) {
    for (PopupLayout window : windows) if (window != except && window.tgx101IsOverKeyboard()) return true;
    return false;
  }

  /** see {@link PopupLayout#tgx101MoveIntoActivity} */
  public void tgx101SettleOverKeyboard (PopupLayout except) {
    for (PopupLayout window : new java.util.ArrayList<>(windows)) if (window != except) window.tgx101MoveIntoActivity();
  }

  /** (emulator 2026-12-25, Yandex's keyboard: the phone turned with the languages open) the system takes the keyboard away from
   *  under such a menu, its room stood empty and white below it. The menu closes, the keyboard comes back to the field */
  private void tgx101CloseMenusOnTurn () {
    java.util.List<PopupLayout> open = new java.util.ArrayList<>(windows);
    for (int i = open.size() - 1; i >= 0; i--) { // the topmost first: the languages, then the menu under them
      if (open.get(i).tgx101CloseOnTurn) open.get(i).tgx101HideOnTurn();
    }
  }

  public boolean hasMoreWindow () {
    for (PopupLayout window : windows) {
      if (window.getBoundView() instanceof MenuMoreWrap) {
        return true;
      }
    }
    return false;
  }

  public void removeWindowFromList (PopupLayout window) {
    UI.post(this::updatePopupBackPriority);
    Tgx101DiagHooks.onPopup(window, window.getBoundController() != null ? window.getBoundController() : window.getBoundView(), false); // TGx101
    if (!windows.remove(window)) {
      completelyForgetThisWindow(window);
    }
    if (tgx101IsOutsideShare(window)) UI.post(this::tgx101RestoreAfterShare);
    notifyBackPressAvailabilityChanged();
    checkDisallowScreenshots();
    if (windows.isEmpty() && tgx101RestoreInput != null) {
      final View input = tgx101RestoreInput.get();
      tgx101RestoreInput = null;
      if (input != null && !isKeyboardVisible) {
        tgx101HeldInput = new java.lang.ref.WeakReference<>(input);
        tgx101HeldUntil = android.os.SystemClock.uptimeMillis() + 700;
        // a beat for the window focus to come back to the activity, then the keyboard slides up (its own animation)
        UI.post(() -> {
          if (windows.isEmpty() && !isKeyboardVisible && androidx.core.view.ViewCompat.isAttachedToWindow(input) && input.isShown()) {
            Tgx101Diag.mark("keyboard: given back after a window over the chat");
            input.requestFocus();
            org.thunderdog.challegram.tool.Keyboard.show(input);
          }
        }, 80);
      }
    }
  }

  private @Nullable java.lang.ref.WeakReference<PopupLayout> tgx101KeyboardUnder;

  /** see {@link PopupLayout#tgx101KeyboardBackAtOnce}. A frame later: whoever closes the window to go to another chat says so
   *  in the same step (tgx101ForgetInputRestore). What doesn't fit here is left to removeWindowFromList */
  public void tgx101GiveKeyboardBackUnder (PopupLayout window) {
    tgx101KeyboardUnder = null;
    if (tgx101RestoreInput == null || isKeyboardVisible || windows.size() != 1 || windows.get(0) != window) return;
    UI.post(() -> {
      final View input = tgx101RestoreInput != null ? tgx101RestoreInput.get() : null;
      if (input == null || isKeyboardVisible || windows.size() != 1 || windows.get(0) != window || !androidx.core.view.ViewCompat.isAttachedToWindow(input) || !input.isShown()) return;
      Tgx101Diag.mark("keyboard: given back while the window over the chat goes down");
      tgx101KeyboardUnder = new java.lang.ref.WeakReference<>(window);
      org.thunderdog.challegram.tool.Keyboard.show(input);
    }, 16);
  }

  /** the keyboard coming up now is the chat's, not this leaving window's */
  public boolean tgx101IsKeyboardUnder (@Nullable PopupLayout window) {
    return window != null && tgx101KeyboardUnder != null && tgx101KeyboardUnder.get() == window;
  }

  private @Nullable java.lang.ref.WeakReference<View> tgx101RestoreInput;

  /** TGx101: the chat's field whose keyboard was up when the windows over it opened; null — it wasn't */
  public @Nullable View tgx101InputToRestore () {
    final View input = tgx101RestoreInput != null ? tgx101RestoreInput.get() : null;
    return input != null && androidx.core.view.ViewCompat.isAttachedToWindow(input) && input.isShown() ? input : null;
  }

  /** TGx101: the action closes the screen under the windows («Send now» on the scheduled screen) — its keyboard is not
   *  given back when they close (0.3.449: the menu went at once and the keyboard rose in the chat it came back to) */
  public void tgx101ForgetInputRestore () {
    tgx101RestoreInput = null;
  }
  private @Nullable java.lang.ref.WeakReference<View> tgx101HeldInput;
  private long tgx101HeldUntil;

  /** TGx101: the user switched the keyboard themselves (emoji panel…) — the hold after a window over the chat is over */
  public void tgx101ReleaseKeyboardHold () {
    if (tgx101HeldInput != null) {
      tgx101HeldInput = null;
      Tgx101Diag.mark("keyboard: hold released by the user");
    }
  }

  /** TGx101: the keyboard of {@code input} is only away for a window over the chat (and is coming back) — the chat keeps
   *  its keyboard-up layout meanwhile, so nothing behind the window drops and rises again */
  /** TGx101: some field's keyboard is only away for a window over the chat and is coming back (the bird keeps away) */
  public boolean tgx101IsAnyKeyboardHeld () {
    if (!windows.isEmpty() && tgx101RestoreInput != null && tgx101RestoreInput.get() != null) return true;
    return tgx101HeldInput != null && tgx101HeldInput.get() != null && android.os.SystemClock.uptimeMillis() < tgx101HeldUntil;
  }

  public boolean tgx101IsKeyboardHeld (@Nullable View input) {
    if (input == null) return false;
    if (!windows.isEmpty() && tgx101RestoreInput != null && tgx101RestoreInput.get() == input) return true;
    return tgx101HeldInput != null && tgx101HeldInput.get() == input && android.os.SystemClock.uptimeMillis() < tgx101HeldUntil;
  }

  public @Nullable ViewController<?> getCurrentlyOpenWindowedViewController () {
    PopupLayout popupLayout = getCurrentPopupWindow();
    return popupLayout != null ? popupLayout.getBoundController() : null;
  }

  // TGx101: with the keyboard up and a pop-up menu open over the chat, the first back closes the menu, not the keyboard.
  // Android 13+ gives back to the keyboard first, so a callback with a higher priority takes it while that's the case.

  private Object popupBackCallback;

  /** The chat input still has the focus: the open pop-up is a menu over the chat, not something with its own text field */
  public boolean isPopupOverChatInput () {
    return !windows.isEmpty() && getCurrentFocus() instanceof org.thunderdog.challegram.component.chat.InputView;
  }

  private void updatePopupBackPriority () {
    if (Build.VERSION.SDK_INT < 33) {
      return; // InputView.onKeyPreIme handles it
    }
    boolean need = isKeyboardVisible && isPopupOverChatInput();
    android.window.OnBackInvokedDispatcher dispatcher = getOnBackInvokedDispatcher();
    if (need && popupBackCallback == null) {
      android.window.OnBackInvokedCallback callback = () -> {
        if (!dismissLastOpenWindow(false, true, false, true)) {
          updatePopupBackPriority();
        }
      };
      popupBackCallback = callback;
      dispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback);
    } else if (!need && popupBackCallback != null) {
      dispatcher.unregisterOnBackInvokedCallback((android.window.OnBackInvokedCallback) popupBackCallback);
      popupBackCallback = null;
    }
  }

  /** TGx101: closes an open media viewer (something was shared into the app while a video played: its picker opened under the viewer) */
  public void tgx101CloseMediaViewer () {
    for (int i = windows.size() - 1; i >= 0; i--) {
      PopupLayout window = windows.get(i);
      if (window.getBoundController() instanceof org.thunderdog.challegram.mediaview.MediaViewController && window.isBoundWindowShowing()) {
        Tgx101Diag.mark("share: media viewer closed for the chat picker");
        window.hideWindow(false);
      }
    }
    setWindowDecorSystemUiVisibility(computeUiVisibility(), true); // the viewer's dimmed navigation goes away too
  }

  // (user 2027-01-01 «выхожу из приложения, иду делиться через другое приложение, и эта менюшка остаётся поверх»): something is
  // shared into the app over what was left open in it. Menus close; a window or a dialog — there may be words typed in it — is
  // put away and comes back once the share window is gone
  private final ArrayList<PopupLayout> tgx101WindowsUnderShare = new ArrayList<>();
  private final ArrayList<AlertDialog> tgx101DialogsUnderShare = new ArrayList<>();

  private static boolean tgx101IsOutsideShare (PopupLayout window) {
    return window.getBoundController() instanceof org.thunderdog.challegram.ui.ShareController && ((org.thunderdog.challegram.ui.ShareController) window.getBoundController()).tgx101IsFromOutside();
  }

  private static boolean tgx101HasTyped (View view) {
    if (view instanceof android.widget.EditText) return ((android.widget.EditText) view).length() > 0;
    if (view instanceof ViewGroup) {
      for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) if (tgx101HasTyped(((ViewGroup) view).getChildAt(i))) return true;
    }
    return false;
  }

  public void tgx101ClearForOutsideShare () {
    tgx101CloseMediaViewer();
    for (java.lang.ref.WeakReference<AlertDialog> ref : tgx101ShownDialogs) {
      AlertDialog dialog = ref.get();
      if (dialog == null || !dialog.isShowing() || tgx101DialogsHiddenForCall.contains(dialog) || tgx101DialogsUnderShare.contains(dialog)) continue;
      try {
        dialog.hide();
        tgx101DialogsUnderShare.add(dialog);
      } catch (Throwable ignored) { }
    }
    for (PopupLayout window : new ArrayList<>(windows)) {
      if (tgx101IsOutsideShare(window) || window.getBoundController() instanceof org.thunderdog.challegram.ui.CallController || window.isWindowHidden() || !window.isBoundWindowShowing()) continue;
      final boolean menu = (isContextual(window.getBoundView()) || window.tgx101IsMenu()) && !tgx101HasTyped(window);
      Tgx101Diag.mark("share: over what was open — " + window + (menu ? " closed" : " put away"));
      if (menu) window.hideWindow(false);
      if (!menu || !window.isWindowHidden()) { // (it may ask before it closes)
        window.hideTemporarily();
        tgx101WindowsUnderShare.add(window);
      }
    }
    rootView.removeCallbacks(tgx101RestoreIfNoShare);
    if (!tgx101WindowsUnderShare.isEmpty() || !tgx101DialogsUnderShare.isEmpty()) rootView.postDelayed(tgx101RestoreIfNoShare, 4000);
  }

  // nothing came of the share (a kind of file that can't be sent): what was put away for it comes back
  private final Runnable tgx101RestoreIfNoShare = this::tgx101RestoreAfterShare;

  private void tgx101RestoreAfterShare () {
    if (isPasscodeShowing) return; // comes back with the passcode's own windows, or after the share that waits for it
    for (PopupLayout window : windows) if (tgx101IsOutsideShare(window) && !window.isWindowHidden()) return;
    final ArrayList<PopupLayout> put = new ArrayList<>(tgx101WindowsUnderShare);
    final ArrayList<AlertDialog> dialogs = new ArrayList<>(tgx101DialogsUnderShare);
    tgx101WindowsUnderShare.clear();
    tgx101DialogsUnderShare.clear();
    for (PopupLayout window : put) if (!window.isDestroyed()) window.restoreIfHidden();
    for (AlertDialog dialog : dialogs) {
      try {
        if (!isFinishing()) dialog.show();
      } catch (Throwable ignored) { }
    }
  }

  private void tgx101ForgetPutAwayForShare () {
    final ArrayList<PopupLayout> put = new ArrayList<>(tgx101WindowsUnderShare);
    final ArrayList<AlertDialog> dialogs = new ArrayList<>(tgx101DialogsUnderShare);
    tgx101WindowsUnderShare.clear();
    tgx101DialogsUnderShare.clear();
    for (PopupLayout window : put) {
      window.tgx101CloseGuard = null;
      window.hideWindow(false);
    }
    for (AlertDialog dialog : dialogs) {
      try {
        dialog.dismiss();
      } catch (Throwable ignored) { }
    }
  }

  /** TGx101: a chat is opened from the share window — what is still open over the navigation (a photo, a sticker set) goes */
  public void tgx101CloseWindowsForChat (PopupLayout except) {
    tgx101CloseMediaViewer();
    tgx101ForgetPutAwayForShare();
    for (int i = windows.size() - 1; i >= 0; i--) {
      PopupLayout window = windows.get(i);
      if (window != except && window.isBoundWindowShowing() && !(window.getBoundController() instanceof org.thunderdog.challegram.mediaview.MediaViewController)) {
        Tgx101Diag.mark("share: a window over the chat closed — " + window);
        window.hideWindow(true);
      }
    }
  }

  public boolean dismissLastOpenWindow (boolean byKeyPress, boolean byBackPress, boolean byHeaderBackPress, boolean commit) {
    final int size = windows.size();
    for (int i = size - 1; i >= 0; i--) {
      PopupLayout window = windows.get(i);
      if (window.isBoundWindowShowing()) {
        if (byKeyPress && window.canHideKeyboard()) {
          return commit || window.hideSoftwareKeyboard();
        }
        if (byBackPress && window.performOnBackPressed(byHeaderBackPress, commit)) {
          return true;
        }
        if (commit) {
          window.hideWindow(true);
        }
        return true;
      }
    }
    return false;
  }

  private final SparseArrayCompat<PopupLayout> forgottenWindows = new SparseArrayCompat<>();

  public void pretendYouDontKnowThisWindow (PopupLayout window) {
    int i = windows.indexOf(window);
    if (i != -1) {
      windows.remove(i);
      while (forgottenWindows.get(i) != null) {
        i++;
      }
      forgottenWindows.put(i, window);
    }
    notifyBackPressAvailabilityChanged();
  }

  private int indexOfForgottenWindow (PopupLayout window) {
    final int size = forgottenWindows.size();
    for (int i = size - 1; i >= 0; i--) {
      PopupLayout forgottenWindow = forgottenWindows.valueAt(i);
      if (forgottenWindow == window) {
        return forgottenWindows.keyAt(i);
      }
    }
    return -1;
  }

  public void letsRememberAboutThisWindow (PopupLayout window) {
    int oldIndex = indexOfForgottenWindow(window);
    if (oldIndex != -1) {
      int putAtIndex = Math.min(oldIndex, windows.size());
      if (putAtIndex == windows.size()) {
        windows.add(window);
      } else {
        windows.add(putAtIndex, window);
      }
      forgottenWindows.remove(oldIndex);
      checkDisallowScreenshots();
      notifyBackPressAvailabilityChanged();
    }
  }

  public void closeOtherPips () {
    final int size = forgottenWindows.size();
    for (int i = 0; i < size; i++) {
      PopupLayout popupLayout = forgottenWindows.valueAt(i);
      if (popupLayout != null) {
        if (popupLayout.getBoundController() instanceof MediaViewController) {
          ((MediaViewController) popupLayout.getBoundController()).close();
        } else if (popupLayout.getBoundView() instanceof PreviewLayout) {
          ((PreviewLayout) popupLayout.getBoundView()).forceClose(true);
        }
      }
    }
  }

  public void closeFilePip (TdApi.File[] targetFiles) {
    final int size = forgottenWindows.size();
    for (int i = 0; i < size; i++) {
      PopupLayout popupLayout = forgottenWindows.valueAt(i);
      if (popupLayout != null && popupLayout.getBoundController() instanceof MediaViewController) {
        MediaViewController mvc = ((MediaViewController) popupLayout.getBoundController());
        TdApi.File currentFile = mvc.getCurrentFile();
        if (currentFile != null) {
          for (TdApi.File file : targetFiles) {
            if (currentFile.id == file.id) {
              mvc.close();
              break;
            }
          }
        }
      }
    }
  }

  public boolean completelyForgetThisWindow (PopupLayout window) {
    final int size = forgottenWindows.size();
    for (int i = size - 1; i >= 0; i--) {
      PopupLayout forgottenWindow = forgottenWindows.valueAt(i);
      if (forgottenWindow == window) {
        forgottenWindows.removeAt(i);
        return true;
      }
    }
    return false;
  }

  public final SparseArrayCompat<PopupLayout> getForgottenWindows () {
    return forgottenWindows;
  }

  // Permissions 2.0

  private final Permissions permissions = new Permissions(this);

  public Permissions permissions () {
    return permissions;
  }

  // Permissions

  public static final int REQUEST_USE_FINGERPRINT = 0x01;
  public static final int REQUEST_USE_CAMERA = 0x02;
  // public static final int REQUEST_USE_MIC = 0x03;
  public static final int REQUEST_READ_STORAGE = 0x04;
  // public static final int REQUEST_WRITE_STORAGE = 0x05;
  public static final int REQUEST_FINE_LOCATION = 0x06;
  public static final int REQUEST_CUSTOM = 0x07;
  public static final int REQUEST_USE_MIC_CALL = 0x08;
  public static final int REQUEST_CUSTOM_NEW = 0x09;

  public void requestCameraPermission () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      requestPermissions(new String[] {Manifest.permission.CAMERA}, REQUEST_USE_CAMERA);
    }
  }

  public void requestFingerprintPermission () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      requestPermissions(new String[] {Manifest.permission.USE_FINGERPRINT}, REQUEST_USE_FINGERPRINT);
    }
  }

  /*public void requestMicPermission () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, REQUEST_USE_MIC);
    }
  }*/

  private ActivityPermissionResult requestMicPermissionCallback;
  private boolean isRequestingMicForCall;

  public boolean isRequestingMicForCall () {
    return isRequestingMicForCall;
  }

  public void requestMicPermissionForCall (@Nullable ActivityPermissionResult after) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      this.requestMicPermissionCallback = after;
      this.isRequestingMicForCall = true;
      requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, REQUEST_USE_MIC_CALL);
    }
  }

  private ActivityPermissionResult requestCustomPermissionCallback;

  public void requestCustomPermissions (String[] permissions, ActivityPermissionResult after) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      // TGx101: already granted (e.g. FOREGROUND_SERVICE on every call start) → no system request.
      // The request opens the system permission activity for a moment, pausing and resuming ours mid-animation.
      boolean allGranted = true;
      for (String permission : permissions) {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
          allGranted = false;
          break;
        }
      }
      if (allGranted) {
        int[] results = new int[permissions.length]; // PERMISSION_GRANTED == 0
        after.onPermissionResult(REQUEST_CUSTOM_NEW, permissions, results, permissions.length);
        return;
      }
      this.requestCustomPermissionCallback = after;
      try {
        requestPermissions(permissions, REQUEST_CUSTOM_NEW);
      } catch (Throwable t) {
        Log.e("Cannot check permissions: %s", TextUtils.join(", ", permissions));
        int[] results = new int[permissions.length];
        for (int i = 0; i < results.length; i++) {
          results[i] = PackageManager.PERMISSION_DENIED;
        }
        after.onPermissionResult(REQUEST_CUSTOM_NEW, permissions, results, 0);
        this.requestCustomPermissionCallback = null;
      }
    }
  }

  private final SparseArrayCompat<ActivityResultHandler> activityResultHandlers = new SparseArrayCompat<>();
  private final SparseArrayCompat<ActivityPermissionResult> permissionsResultHandlers = new SparseArrayCompat<>();

  public void requestLocationPermission (boolean needBackground, boolean skipAlert, ActivityPermissionResult handler) {
    requestLocationPermission(needBackground, skipAlert, () -> {
      String[] permissions = locationPermissions(needBackground);
      int[] grantResults = new int[permissions.length];
      for (int i = 0; i < permissions.length; i++) {
        grantResults[i] = PackageManager.PERMISSION_GRANTED;
      }
      handler.onPermissionResult(REQUEST_FINE_LOCATION, permissions, grantResults, 0);
    }, handler);
  }

  public void requestLocationPermission (boolean needBackground, boolean skipAlert, Runnable onCancel, ActivityPermissionResult handler) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      if (skipAlert) {
        requestLocationPermissionImpl(needBackground, handler);
      } else {
        ModernOptions.showLocationAlert(navigation.getCurrentStackItem(), needBackground, onCancel, () -> {
          requestLocationPermissionImpl(needBackground, handler);
        });
      }
    }
  }

  private static String[] locationPermissions (boolean needBackground) {if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && Config.REQUEST_BACKGROUND_LOCATION && needBackground) {
      return new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    } else {
      return new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    }
  }

  private void requestLocationPermissionImpl (boolean needBackground, ActivityPermissionResult handler) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      String[] permissions = locationPermissions(needBackground);
      if (handler != null) {
        permissionsResultHandlers.put(REQUEST_FINE_LOCATION, handler);
        requestPermissions(permissions, REQUEST_CUSTOM);
      } else {
        requestPermissions(permissions, REQUEST_FINE_LOCATION);
      }
    }
  }

  public int checkLocationPermissions (boolean needBackground) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      String[] permissions;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && Config.REQUEST_BACKGROUND_LOCATION && needBackground) {
        permissions = new String[] {Manifest.permission.ACCESS_BACKGROUND_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
      } else {
        permissions = new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
      }
      for (String permission : permissions) {
        int status = checkSelfPermission(permission);
        if (status != PackageManager.PERMISSION_GRANTED) {
          return status;
        }
      }
    }
    return PackageManager.PERMISSION_GRANTED;
  }

  @Override
  public void onRequestPermissionsResult (int requestCode, @NonNull String[] permissions, @NonNull  int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode == REQUEST_USE_MIC_CALL) {
      isRequestingMicForCall = false;
    }
    if (grantResults.length == 0) {
      return;
    }
    boolean fallback = false;
    switch (requestCode) {
      case REQUEST_CUSTOM_NEW:
      case REQUEST_USE_MIC_CALL: {
        ActivityPermissionResult callback =
          requestCode == REQUEST_CUSTOM_NEW ?
            requestCustomPermissionCallback :
            requestMicPermissionCallback;
        if (callback != null) {
          if (requestCode == REQUEST_CUSTOM_NEW) {
            requestCustomPermissionCallback = null;
          } else {
            requestMicPermissionCallback = null;
          }
          int grantCount = 0;
          for (int grantResult : grantResults) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
              grantCount++;
            }
          }
          callback.onPermissionResult(requestCode, permissions, grantResults, grantCount);
        }
        break;
      }
      case REQUEST_USE_CAMERA: {
        if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
          UI.openCameraDelayed(this);
        } else {
          UI.showToast(R.string.cam_hint, Toast.LENGTH_SHORT);
        }
        break;
      }

      /*case REQUEST_USE_MIC: {
        if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
          ViewController c = UI.getCurrentStackItem();
          if (c != null) {
            c.openMissingMicrophonePermissionAlert();
          } else {
            UI.showToast(R.string.mic_hint, Toast.LENGTH_SHORT);
          }
        }
        break;
      }*/

      case REQUEST_CUSTOM: {
        int key = 0;
        for (String permission : permissions) {
          if (Manifest.permission.ACCESS_FINE_LOCATION.equals(permission) || Manifest.permission.ACCESS_COARSE_LOCATION.equals(permission)) {
            key = REQUEST_FINE_LOCATION;
            break;
          }
        }
        if (key != 0) {
          ActivityPermissionResult handler = permissionsResultHandlers.get(key);
          if (handler != null) {
            int grantCount = 0;
            for (int grantResult : grantResults) {
              if (grantResult == PackageManager.PERMISSION_GRANTED) {
                grantCount++;
              }
            }
            handler.onPermissionResult(requestCode, permissions, grantResults, grantCount);
            break;
          }
        }
        // else act with other cases
        fallback = true;
        break;
      }

      default: {
        fallback = true;
        break;
      }
    }

    if (fallback) {
      View currentPopup = getCurrentPopupWindow();
      if (currentPopup != null && currentPopup instanceof ActivityListener) {
        ((ActivityListener) currentPopup).onActivityPermissionResult(requestCode, grantResults[0] == PackageManager.PERMISSION_GRANTED);
      } else {
        ViewController<?> controller = navigation.getCurrentStackItem();
        if (controller != null) {
          controller.onRequestPermissionResult(requestCode, grantResults[0] == PackageManager.PERMISSION_GRANTED);
        }
      }
    }
  }

  public final void checkDisallowScreenshots () {
    if (UI.TEST_MODE == UI.TEST_MODE_AUTO) {
      // Allow screen capture in Firebase Labs
      return;
    }
    boolean disallowScreenshots = false;
    disallowScreenshots = (navigation.shouldDisallowScreenshots() || Passcode.instance().shouldDisallowScreenshots());
    if (tdlib != null && tdlib.messageViewer().needRestrictScreenshots()) {
      disallowScreenshots = true;
    }
    for (PopupLayout popupLayout : windows) {
      boolean shouldDisallowScreenshots = popupLayout.shouldDisallowScreenshots();
      if (shouldDisallowScreenshots) {
        disallowScreenshots = true;
      }
    }
    for (int i = 0; i < forgottenWindows.size(); i++) {
      PopupLayout popupLayout = forgottenWindows.valueAt(i);
      if (popupLayout == null)
        continue;
      boolean shouldDisallowScreenshots = popupLayout.shouldDisallowScreenshots();
      if (shouldDisallowScreenshots) {
        disallowScreenshots = true;
      }
    }
    setDisallowScreenshots(disallowScreenshots);
    for (PopupLayout popupLayout : windows) {
      popupLayout.checkWindowFlags();
    }
    for (int i = 0; i < forgottenWindows.size(); i++) {
      PopupLayout popupLayout = forgottenWindows.valueAt(i);
      if (popupLayout != null) {
        popupLayout.checkWindowFlags();
      }
    }
  }

  private void setDisallowScreenshots (boolean disallow) {
    int flag = WindowManager.LayoutParams.FLAG_SECURE;
    if (BitwiseUtils.hasFlag(getWindow().getAttributes().flags, flag) != disallow) {
      setWindowFlags(disallow ? flag : 0, flag);
    }
  }

  public interface ActivityListener {
    void onActivityPause ();
    void onActivityResume ();
    void onActivityDestroy ();
    void onActivityPermissionResult (int code, boolean granted);
  }

  public interface PopupAnimatorOverride {
    boolean shouldOverrideHideAnimation ();
    Animator createCustomHideAnimator ();
    void modifyBaseHideAnimator (ValueAnimator animator);

    boolean shouldOverrideShowAnimation ();
    Animator createCustomShowAnimator ();
    void modifyBaseShowAnimator (ValueAnimator animator);
  }

  public interface ProgressPopupListener {
    void onClose ();
  }

  // Animation target

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_ID_CAMERA: {
        setCameraFactor(factor, false);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_ID_CAMERA: {
        processCameraAnimationFinish(finalFactor);
        notifyBackPressAvailabilityChanged();
        break;
      }
    }
  }

  // == Custom camera utils ==

  private static final int ANIMATOR_ID_CAMERA = 0;

  private float cameraFactor;
  private boolean isCameraOpen;
  private ViewController.CameraOpenOptions cameraOptions;

  private FactorAnimator cameraAnimator;
  private CameraController camera;

  private boolean canOpenCamera () {
    return !(
      // getCurrentPopupWindow() != null ||
      (cameraAnimator != null && cameraAnimator.isAnimating()) ||
      activityState != UI.State.RESUMED ||
      recordAudioVideoController.isOpen() ||
      isCameraOwnershipTaken ||
      isNavigationBusy()
    );
  }

  // Drag & drop

  public void prepareCameraDragByTouchDown (ViewController.CameraOpenOptions options, boolean isOpen) { // User has touched down camera button
    if (isCameraOpen == isOpen || !canOpenCamera()) {
      return;
    }
    rootView.prepareVerticalDrag(options, isOpen);
  }

  public void prepareCameraDragCloseByTouchDown () {
    if (isCameraOpen && camera != null && camera.isFocused()) {
      prepareCameraDragByTouchDown(null, false);
    }
  }

  private boolean isCameraDragging;

  public boolean isCameraDragging () {
    return isCameraDragging;
  }

  public boolean isActivityBusyWithSomething () {
    return isCameraOpen || isCameraDragging || isNavigationBusy();
  }

  public boolean isNavigationBusy () {
    return recordAudioVideoController.tgx101HoldsChat() || hasAnimatingWindow() || navigation.isAnimating() || navigation.getHeaderView().isAnimating();
  }

  private boolean openCameraByPermissionRequest (ViewController.CameraOpenOptions options) {
    RunnableBool after = granted -> {
      if (granted) {
        openCameraByTap(options);
      }
    };
    if (options.optionalMicrophone) {
      return permissions().requestAccessCameraPermission(after);
    } else {
      return permissions().requestRecordVideoPermissions(after);
    }
  }

  public static int getAndroidOrientationPortrait () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
      return ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT;
    } else {
      return ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
    }
  }

  private static boolean isAndroidOrientationPortrait (int orientation) {
    if (orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
      return true;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
      return orientation == ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT;
    }
    return false;
  }

  public boolean startCameraDrag (ViewController.CameraOpenOptions options, boolean isOpen) { // User has slided enough to start dragging
    if (isCameraOpen == isOpen || !canOpenCamera() /*|| isKeyboardVisible()*/) {
      return false;
    }
    if (isOpen) {
      if (openCameraByPermissionRequest(options)) {
        return false;
      }
      if (!isAndroidOrientationPortrait(currentOrientation) && camera != null && !camera.supportsCustomRotations()) {
        return false;
      }
    }
    setCameraDragging(true);
    if (!isOpen) {
      camera.setInEarlyInitialization();
    }
    setCameraOpen(options, isOpen, true);
    camera.setWillProbablyFocus(true);
    return true;
  }

  private static final long CAMERA_DURATION_REGULAR = 240l;
  private static final long CAMERA_DURATION_FLING = 140l;
  private static final long CAMERA_DURATION_DROP = 200l;

  public void dropCameraDrag () {
    dropCameraDrag(cameraFactor >= .8f, false);
  }

  public void dropCameraDrag (boolean open, boolean byFling) {
    if (isCameraDragging) {
      setCameraDragging(false);
      open = open || isCameraBlocked;
      if (!open) {
        camera.setWillProbablyFocus(false);
      }
      setCameraOpen(cameraOptions, open, true);
      if ((open && cameraFactor == 1f) || (!open && cameraFactor == 0f)) {
        processCameraAnimationFinish(cameraFactor);
        return;
      }
      final long duration = byFling && open ? CAMERA_DURATION_FLING : CAMERA_DURATION_DROP;
      cameraAnimator.setDuration(duration);
      cameraAnimator.animateTo(open ? 1f : 0f);
    }
  }

  public void setCameraDragFactor (float factor) {
    if (isCameraDragging) {
      if (cameraAnimator != null) {
        cameraAnimator.forceFactor(factor);
      }
      setCameraFactor(factor, true);
    }
  }

  private boolean isCameraBlocked;

  public void setCameraBlocked (boolean isBlocked) {
    if (this.isCameraBlocked != isBlocked) {
      this.isCameraBlocked = isBlocked;
      if (isBlocked) {
        dropCameraDrag();
      }
      // TODO?
    }
  }

  // Camera itself

  public boolean openCameraByTap (@NonNull ViewController.CameraOpenOptions options) { // User has clicked on camera button
    if (isCameraOpen) {
      return true;
    }
    if (!canOpenCamera()) {
      return false;
    }
    if (isKeyboardVisible()) {
      hideSoftwareKeyboard();
      handler.sendMessageDelayed(Message.obtain(handler, OPEN_CAMERA_BY_TAP, options), 100l);
      return false;
    }
    hideSoftwareKeyboard();

    if (openCameraByPermissionRequest(options)) {
      return false;
    }

    setCameraOpen(options, true, false);
    return true;
  }

  public void closeCameraByBackPress () {
    if (camera.isRecording() || isCameraBlocked) {
      return;
    }
    setCameraDragging(false);
    setCameraOpen(null, false, false);
  }

  public void forceCloseCamera () {
    if (!isCameraOpen) {
      return;
    }
    setCameraDragging(true);
    setCameraFactor(0f, true);
    dropCameraDrag(false, false);
  }

  private void setCameraDragging (boolean isDragging) {
    if (this.isCameraDragging != isDragging) {
      this.isCameraDragging = isDragging;
      checkCameraUi();
    }
  }

  private int savedRotationAnimation = -1;

  private void requestWindowRotationAnimation (int requestedAnimation) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
      Window window = getWindow();
      WindowManager.LayoutParams attrs = window.getAttributes();
      int pendingRotationAnimation;
      if (requestedAnimation == -1) {
        pendingRotationAnimation = savedRotationAnimation;
        savedRotationAnimation = -1;
      } else {
        pendingRotationAnimation = requestedAnimation;
        if (savedRotationAnimation == -1) {
          savedRotationAnimation = attrs.rotationAnimation;
        }
      }
      if (pendingRotationAnimation != -1 && attrs.rotationAnimation != pendingRotationAnimation) {
        attrs.rotationAnimation = pendingRotationAnimation;
        window.setAttributes(attrs);
      }
    }
  }

  private void checkCameraOrientationBlocked () {
    boolean isBlocked = ((cameraFactor < 1f && isCameraOpen) || (cameraFactor != 0f && cameraFactor != 1f) || isCameraDragging || (cameraFactor == 1f && camera != null && camera.supportsCustomRotations())) && !(camera != null && camera.hasOpenEditor());
    setOrientationLockFlagEnabled(ORIENTATION_FLAG_CAMERA, isBlocked);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
      boolean needCrossFadeAnimation = cameraFactor == 1f;
      int rotationAnimation;
      if (needCrossFadeAnimation) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && false) {
          // looks bad on AOSP (Pixel Fold), and exactly like JUMPCUT on Samsung devices
          rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_SEAMLESS;
        } else {
          rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_JUMPCUT;
        }
      } else {
        rotationAnimation = -1;
      }
      requestWindowRotationAnimation(rotationAnimation);
    }
  }

  private void setCameraOpen (ViewController.CameraOpenOptions options, boolean isOpen, boolean byDrag) {
    if (this.isCameraOpen != isOpen) {
      this.isCameraOpen = isOpen;
      notifyBackPressAvailabilityChanged();
      if (isOpen) {
        this.cameraOptions = options;
      }

      if (cameraAnimator == null) {
        cameraAnimator = new FactorAnimator(ANIMATOR_ID_CAMERA, this, AnimatorUtils.DECELERATE_INTERPOLATOR, CAMERA_DURATION_REGULAR, this.cameraFactor);
      }

      final float toFactor = isOpen ? 1f : 0f;
      if (!byDrag) {
        cameraAnimator.setDuration(CAMERA_DURATION_REGULAR);
      }
      if (cameraAnimator.isAnimating()) {
        if (byDrag) {
          cameraAnimator.cancel();
        } else {
          cameraAnimator.animateTo(toFactor);
        }
      } else {
        if (isOpen) {
          replaceContentWithCamera(!byDrag);
        } else {
          replaceCameraWithContent(!byDrag);
        }
      }
    }
  }

  public void applyContentTranslation (InterceptLayout layout) {
    if (camera != null) {
      int contentHeight = layout.getMeasuredHeight();
      float translationY = -contentHeight * cameraFactor;
      layout.setTranslationY(translationY);
      if (statusBar != null) {
        statusBar.setTranslationY(translationY);
      }
      camera.setContentShadowTop(translationY + contentHeight);
      updateHackyOverlaysPositions();
    }
  }

  public void checkCameraUi () {
    boolean locked = (camera != null && camera.hasOpenEditor());
    setScreenFlagEnabled(SCREEN_FLAG_CAMERA_OPEN, cameraFactor > 0f || isCameraDragging);
    setFullScreenFlag(FULLSCREEN_FLAG_CAMERA, (cameraFactor > 0f || isCameraDragging) && !locked);
    // setFullScreenCamera(isCameraPrepared, isCameraPrepared && !locked);
    checkCameraOrientationBlocked();
    setIsTranslucent(isCameraPrepared || (camera != null && camera.hasOpenEditor()));
  }

  private void setCameraFactor (float factor, boolean byDrag) {
    if (factor < 0f) {
      factor = -factor;
    }
    if (this.cameraFactor != factor) {
      boolean isGrowing = factor > this.cameraFactor;
      this.cameraFactor = factor;
      checkCameraUi();
      applyContentTranslation(contentView);
      camera.setAppearFactor(factor, byDrag, isGrowing);
      if (byDrag && cameraAnimator != null) {
        cameraAnimator.forceFactor(factor);
      }
    }
  }

  private void processCameraAnimationFinish (final float toFactor) {
    UI.post(() -> {
      if (toFactor == 1f && isCameraOpen) {
        onCameraCompletelyOpen();
      } else if (toFactor == 0f && !isCameraOpen) {
        onCameraCompletelyClosed();
      }
      notifyBackPressAvailabilityChanged();
    });
  }

  private void replaceCameraWithContent (final boolean launchAnimation) { // called before closing, when camera has been completely open
    if (contentView.getParent() == null) {
      if (camera.isFocused()) {
        if (launchAnimation) {
          Runnable callback = () -> {
            contentView.startAnimatorOnLayout(cameraAnimator, 0f);
            rootView.addView(contentView, 1);
          };
          if (camera.hasRenderedFrame()) {
            camera.scheduleAnimation(callback, -1);
          } else {
            callback.run();
          }
        } else {
          rootView.addView(contentView, 1);
        }
        camera.setInEarlyInitialization();
        camera.onBlur();
      }
    } else if (launchAnimation) {
      cameraAnimator.animateTo(0f);
    }
  }

  private void onCameraCompletelyOpen () { // camera is fully visible & user is not dragging
    rootView.removeView(contentView);
    camera.onFocus();
    camera.setWillProbablyFocus(false);
    hideSoftwareKeyboard();
  }

  public boolean dispatchCameraMargins (View view, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
    if (view != null && camera != null && camera.getWrapUnchecked() == view) {
      camera.setControlMargins(
        insetsWithoutIme.left,
        insetsWithoutIme.top,
        insetsWithoutIme.right,
        insetsWithoutIme.bottom
      );
      return true;
    }
    return false;
  }

  private final DisplayMetrics metrics = new DisplayMetrics();

  public boolean hadSoftwareKeysOnActivityLaunch () {
    return mHasSoftwareKeys;
  }

  public boolean hasSoftwareKeys () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      Display d = getWindowManager().getDefaultDisplay();

      d.getRealMetrics(metrics);

      int realHeight = metrics.heightPixels;
      int realWidth = metrics.widthPixels;

      d.getMetrics(metrics);

      int displayHeight = metrics.heightPixels;
      int displayWidth = metrics.widthPixels;

      int barHeight = Screen.getNavigationBarHeight();

      return barHeight > 0 && ((realWidth - displayWidth) >= barHeight || (realHeight - displayHeight) >= barHeight);
    } else {
      boolean hasMenuKey = ViewConfiguration.get(this).hasPermanentMenuKey();
      boolean hasBackKey = KeyCharacterMap.deviceHasKey(KeyEvent.KEYCODE_BACK);

      return !hasMenuKey && !hasBackKey;
    }
  }

  private boolean mIsTranslucent;

  private void setIsTranslucent (boolean isTranslucent) {
    if (Config.USE_TRANSLUCENT_NAVIGATION) {
      return;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      if (mIsTranslucent != isTranslucent) {
        Window window = getWindow();
        if (window != null) {
          if (isTranslucent) {
            window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
          } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
          }
          mIsTranslucent = isTranslucent;
        }
      }
    }
  }

  private boolean isCameraPrepared;

  private void setIsCameraPrepared (boolean isPrepared) {
    if (this.isCameraPrepared != isPrepared) {
      this.isCameraPrepared = isPrepared;
      checkCameraUi();
    }
  }

  private long getCurrentChatId () {
    ViewController<?> c = navigation.getCurrentStackItem();
    if (c != null && c instanceof MessagesController) {
      return c.getChatId();
    }
    return 0;
  }

  public void checkCameraApi () {
    if (camera != null) {
      camera.checkLegacyMode();
    }
  }

  private void initializeCamera (ViewController.CameraOpenOptions options) {
    final boolean needCreateCamera = camera == null;
    if (needCreateCamera) {
      camera = new CameraController(this);
    }
    camera.setMode(options.mode, options.readyListener);
    camera.setAvatarPickerMode(options.avatarPickerMode);
    camera.setQrListener(options.qrCodeListener, options.qrModeSubtitle, options.qrModeDebug);
    camera.setMediaEditorDelegates(options.delegate, options.selectDelegate, options.sendDelegate);
    if (needCreateCamera) {
      camera.getValue(); // Ensure view creation
      addActivityListener(camera);
    }
    hideContextualPopups(false);
    closeAllMedia(true);
  }

  private boolean isCameraOwnershipTaken;

  public @Nullable CameraController takeCameraOwnership (ViewController.CameraOpenOptions options) {
    if (isCameraOpen || !canOpenCamera()) {
      return null;
    }
    initializeCamera(options);
    isCameraOwnershipTaken = true;
    return camera;
  }

  public void releaseCameraOwnership () {
    if (isCameraOwnershipTaken) {
      camera.setMode(CameraController.MODE_MAIN, null);
      isCameraOwnershipTaken = false;
    }
  }

  private boolean isOwningCamera () {
    return camera != null && !isCameraOwnershipTaken && camera.getValue().getParent() != null;
  }

  private void replaceContentWithCamera (final boolean launchAnimation) { // prepare camera
    initializeCamera(cameraOptions);
    if (camera.getValue().getParent() == null) {
      if (launchAnimation) {
        camera.scheduleAnimation(() -> cameraAnimator.animateTo(1f), -1);
      }
      camera.setInEarlyInitialization();
      camera.setOutputController(navigation.getCurrentStackItem());
      camera.onPrepareToShow();
      setIsCameraPrepared(true);
      rootView.addView(camera.getValue(), 0);
      ViewController<?> v = navigation.getCurrentStackItem();
      if (v != null) {
        v.onBlur();
      }
    } else if (launchAnimation) {
      cameraAnimator.animateTo(1f);
    }
  }

  private void onCameraCompletelyClosed () { // contentView is fully visible & user is not dragging
    camera.onCleanAfterHide();
    rootView.removeView(camera.getValue());
    setIsCameraPrepared(false);
    ViewController<?> v = navigation.getCurrentStackItem();
    if (v != null) {
      v.onFocus();
    }
  }

  // Light sensor

  private final ThemeListenerList themeList = new ThemeListenerList();
  private final ArrayList<ThemeListenerList> globalThemeListeners = new ArrayList<>();

  public final void addGlobalThemeListeners (ThemeListenerList list) {
    if (!globalThemeListeners.contains(list)) {
      globalThemeListeners.add(list);
    }
  }

  public final void removeGlobalThemeListeners (ThemeListenerList list) {
    globalThemeListeners.remove(list);
  }

  @Override
  public boolean needsTempUpdates () {
    return isProgressShowing || (inlineResultsView != null && inlineResultsView.areItemsVisible()) || !globalThemeListeners.isEmpty() || Config.USE_CUSTOM_NAVIGATION_COLOR;
  }

  private FutureInt desiredColor;
  private float desiredIntensityFactor;
  private boolean desiredAllowLight;

  public void setCustomNavigationColor (FutureInt runnableInt, float intensity, boolean allowLight) {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR) {
      if (this.desiredColor != runnableInt || this.desiredIntensityFactor != intensity || this.desiredAllowLight != allowLight) {
        this.desiredColor = runnableInt;
        this.desiredIntensityFactor = intensity;
        this.desiredAllowLight = allowLight;
        updateNavigationBarColor();
      } else if (runnableInt != null && intensity > 0f) {
        updateNavigationBarColor();
      }
    }
  }

  /** TGx101: the system buttons' bar after its setting changed (MagiX → Menu and navigation) */
  public void tgx101RefreshNavBar () {
    updateNavigationBarColor();
    navigation.tgx101RefreshNavShade();
  }

  @SuppressWarnings("deprecation")
  private void updateNavigationBarColor () {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR) {
      int color;
      boolean isLight;
      if ((lastWindowVisibility & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0) {
        color = UI.NAVIGATION_BAR_COLOR;
        isLight = false;
      } else {
        // TGx101 (user 2026-12-07 «давать выбор: в цвет поля ввода, стандарт или полностью прозрачная (как в эталоне)»)
        color = UI.tgx101NavBarColor();
        isLight = !Theme.isDark();
      }
      if (desiredIntensityFactor != 0f) {
        color = ColorUtils.fromToArgb(color, ColorUtils.compositeColor(desiredColor != null ? desiredColor.getIntValue() : 0, 0x1E000000), desiredIntensityFactor);
        isLight = isLight && desiredAllowLight;
      }
      if (photoRevealFactor != 0f || tgx101PhotoNavDark) {
        color = UI.NAVIGATION_BAR_COLOR;
        isLight = false;
      }
      float passcodeFactor = isPasscodeShowing ? 1f : dismissingPasscodeController != null ? dismissingPasscodeController.getValue().getAlpha() : 0f;
      if (passcodeFactor != 0f) {
        color = ColorUtils.fromToArgb(color, Theme.getColor(ColorId.passcode), passcodeFactor);
        isLight = isLight && passcodeFactor < .5f;
      }
      if (!tgx101NavColorSet || tgx101LastNavColor != color) { // the same colour again is a call to the system for nothing
        tgx101NavColorSet = true;
        tgx101LastNavColor = color;
        UI.setNavigationBarColor(getWindow(), color, isGestureNavigationEnabled);
        // (user 2026-12-23 «и чтобы была сплошная заливка»): the chosen colour fills the bar whole; over a photo and the like it lets a little through
        rootView.tgx101SetBarColor(android.graphics.Color.alpha(color) == 255 && color != UI.tgx101NavBarColor() ? ColorUtils.alphaColor(.75f, color) : color);
      }
      if (this.isWindowLight != isLight) {
        this.isWindowLight = isLight;
        Boolean own = (lastWindowVisibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0 ? tgx101ScreenLightStatusBar() : null;
        UI.setLightSystemBars(getWindow(), isLight, own != null ? own : Theme.needLightStatusBar(), lastWindowVisibility, true);
      }
    }
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    themeList.onThemeColorsChanged(areTemp);
    if (inlineResultsView != null) {
      inlineResultsView.getThemeProvider().onThemeColorsChanged(areTemp);
    }
    if (statusBar != null && (!areTemp || ThemeManager.instance().hasColorChanged(Config.STATUS_BAR_COLOR_ID)))
      statusBar.invalidate();
    if (tooltipOverlayView != null) {
      tooltipOverlayView.invalidate();
    }
    if (reactionsOverlayView != null) {
      reactionsOverlayView.invalidate();
    }
    for (ThemeListenerList list : globalThemeListeners) {
      list.onThemeColorsChanged(areTemp);
    }
    if (Config.USE_CUSTOM_NAVIGATION_COLOR) {
      updateNavigationBarColor();
    }
    if (navigation != null) {
      navigation.tgx101RefreshNavShade(); // the fade under the system buttons has the theme's colour
    }
  }

  @Override
  public void onThemeChanged (ThemeDelegate oldTheme, ThemeDelegate newTheme) {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR && oldTheme.isDark() != newTheme.isDark()) {
      updateNavigationBarColor();
    }
    closeThumbnails(ThemeController.class);
    if (oldTheme.needLightStatusBar() != newTheme.needLightStatusBar()) {
      updateWindowDecorSystemUiVisibility();
    }
    if (oldTheme.isDark() != newTheme.isDark()) {
      updateWindowContextTheme();
    }
  }

  @Override
  public void onThemeAutoNightModeChanged (int autoNightMode) {
    nightOneShot = false;
    handler.post(this::checkAutoNightMode);
  }

  private void checkAutoNightMode () {
    tgx101MatchSplash();
    setRegisterLightSensor(activityState == UI.State.RESUMED && Settings.instance().getNightMode() == Settings.NIGHT_MODE_AUTO);
    setSystemNightMode(getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
  }

  private boolean lightSensorRegistered;
  private SensorManager sensorManager;
  private Sensor lightSensor;
  private boolean lightSensorFast;

  private static final int LUX_SENSOR_LATENCY_REGULAR = 700000;
  private static final int LUX_SENSOR_LATENCY_FAST = 90000;

  private void setLightSensorFast (boolean isFast) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && this.lightSensorFast != isFast) {
      this.lightSensorFast = isFast;
      if (lightSensorRegistered) {
        try {
          sensorManager.unregisterListener(this, lightSensor);
          sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL, lightSensorFast ? LUX_SENSOR_LATENCY_FAST : LUX_SENSOR_LATENCY_REGULAR);
        } catch (Throwable t) {
          Log.w("Cannot re-register sensor event listener", t);
        }
      }
    }
  }

  private void setRegisterLightSensor (boolean register) {
    if (this.lightSensorRegistered == register) {
      return;
    }
    try {
      if (sensorManager == null) {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
      }
      if (lightSensor == null && sensorManager != null) {
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
      }
      register = register && lightSensor != null;

      if (this.lightSensorRegistered == register) {
        Log.i(Log.TAG_LUX, "Cannot register light sensor, because it's unavailable");
        return;
      }

      if (register) {
        inNightMode = Theme.isDark();
        autoNightModeSwitch = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
          sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL, lightSensorFast ? LUX_SENSOR_LATENCY_FAST : LUX_SENSOR_LATENCY_REGULAR);
        } else {
          sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
      } else {
        sensorManager.unregisterListener(this, lightSensor);
      }

      lightSensorRegistered = register;
    } catch (Throwable t) {
      Log.w(Log.TAG_LUX, "Cannot %s light sensor", t, register ? "register" : "unregister");
    }
  }

  private boolean needsLightSensorChanges () {
    return (lightSensorRegistered && lightSensor != null && activityState == UI.State.RESUMED && Settings.instance().getNightMode() == Settings.NIGHT_MODE_AUTO);
  }

  @Override
  public void onAccuracyChanged (Sensor sensor, int i) {

  }

  public void checkNightMode () {
    if (needsLightSensorChanges()) {
      nightOneShot = false;
      setInNightMode(lastLuxValue <= Settings.instance().getMaxNightLux());
    }
  }

  public interface LuxChangeListener {
    void onLuxChanged (float newLux);
  }

  private final ReferenceList<LuxChangeListener> luxChangeListeners = new ReferenceList<>();

  public void addLuxListener (LuxChangeListener listener) {
    luxChangeListeners.add(listener);
    setLightSensorFast(!luxChangeListeners.isEmpty());
  }

  public void removeLuxListener (LuxChangeListener listener) {
    luxChangeListeners.remove(listener);
    setLightSensorFast(!luxChangeListeners.isEmpty());
  }

  private float lastLuxValue;
  private boolean autoNightModeSwitch;

  public float getLastLuxValue () {
    return lastLuxValue;
  }

  @Override
  public void onSensorChanged (SensorEvent e) {
    switch (e.sensor.getType()) {
      case Sensor.TYPE_LIGHT: {
        final float lux = e.values[0];
        if (needsLightSensorChanges() && (lastLuxValue != lux || autoNightModeSwitch)) {
          lastLuxValue = lux;
          autoNightModeSwitch = false;
          for (LuxChangeListener listener : luxChangeListeners) {
            listener.onLuxChanged(lux);
          }
          setInNightMode(lux <= Settings.instance().getMaxNightLux());
        }
        break;
      }
    }
  }

  private Handler nightHandler;
  private boolean nightOneShot;
  private boolean inNightMode;

  private boolean allowNightModeChange () {
    ViewController<?> c = navigation.getCurrentStackItem();
    return (c == null || c.allowThemeChanges()) && (orientationFlags & ORIENTATION_FLAG_PROXIMITY) == 0;
  }

  @Override
  public void onThemePropertyChanged (int themeId, @PropertyId int propertyId, float value, boolean isDefault) {
    switch (propertyId) {
      case PropertyId.DARK:
      case PropertyId.LIGHT_STATUS_BAR:
        updateWindowDecorSystemUiVisibility();
        break;
    }
  }

  public void forceNightMode (boolean inNightMode) {
    if (this.inNightMode != inNightMode) {
      this.inNightMode = inNightMode;
      checkNightMode();
    }
  }

  private void setInNightMode (boolean inNightMode) {
    if (this.nightOneShot) {
      if (this.nightHandler == null) {
        this.nightHandler = new Handler(Looper.getMainLooper(), msg -> {
          if (allowNightModeChange()) {
            boolean value = msg.what == 1;
            BaseActivity.this.inNightMode = value;
            ThemeManager.instance().setInNightMode(value, true);
          } else {
            checkNightMode();
          }
          return true;
        });
      }
      int what = inNightMode ? 1 : 0;
      if (!this.nightHandler.hasMessages(what)) {
        this.nightHandler.removeMessages(inNightMode ? 0 : 1);
        if (this.inNightMode != inNightMode) {
          this.nightHandler.sendMessageDelayed(Message.obtain(nightHandler, what), 1500l);
        }
      }
    } else if (allowNightModeChange()) {
      if (this.nightHandler != null) {
        this.nightHandler.removeMessages(0);
        this.nightHandler.removeMessages(1);
      }
      if (this.inNightMode != inNightMode) {
        this.inNightMode = inNightMode;
        ThemeManager.instance().setInNightMode(inNightMode, true);
        this.nightOneShot = true;
      }
    }
  }

  // Screen activity

  public static final int SCREEN_FLAG_PLAYING_ROUND_VIDEO = 1;
  public static final int SCREEN_FLAG_PLAYING_REGULAR_VIDEO = 1 << 1;
  public static final int SCREEN_FLAG_RECORDING = 1 << 2;
  public static final int SCREEN_FLAG_CAMERA_OPEN = 1 << 3;
  public static final int SCREEN_FLAG_PLAYING_FULLSCREEN_WEB_VIDEO = 1 << 4;

  private int screenFlags;

  public void setScreenFlagEnabled (int flag, boolean enabled) {
    boolean oldScreenActive = this.screenFlags != 0;
    this.screenFlags = BitwiseUtils.setFlag(this.screenFlags, flag, enabled);
    boolean newScreenActive = this.screenFlags != 0;
    if (oldScreenActive != newScreenActive) {
      if (newScreenActive) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
      } else {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
      }
    }
  }

  @Override
  public final void onTrackChanged (Tdlib tdlib, @Nullable TdApi.Message newTrack, int fileId, int state, float progress, boolean byUser) {
    setScreenFlagEnabled(SCREEN_FLAG_PLAYING_ROUND_VIDEO, newTrack != null && state == TGPlayerController.STATE_PLAYING);
  }

  // Block rotation

  public static final int ORIENTATION_FLAG_NAVIGATING = 1;
  public static final int ORIENTATION_FLAG_TOUCHING_NAVIGATION = 1 << 1;
  public static final int ORIENTATION_FLAG_ZOOMING = 1 << 2;
  public static final int ORIENTATION_FLAG_STICKER = 1 << 3;
  public static final int ORIENTATION_FLAG_TOUCHING_MEDIA_LAYOUT = 1 << 4;
  public static final int ORIENTATION_FLAG_RECORDING = 1 << 5;
  public static final int ORIENTATION_FLAG_CROP = 1 << 6;
  public static final int ORIENTATION_FLAG_PROXIMITY = 1 << 7;
  public static final int ORIENTATION_FLAG_CAMERA = 1 << 8;

  private int orientationFlags;

  private void setOrientationLockFlags (int flags) {
    boolean oldLocked = this.orientationFlags != 0;
    this.orientationFlags = flags;
    boolean newLocked =  this.orientationFlags != 0;
    if (oldLocked != newLocked) {
      setIsOrientationBlocked(newLocked);
    }
  }

  public void setOrientationLockFlagEnabled (int flag, boolean enabled) {
    setOrientationLockFlags(BitwiseUtils.setFlag(this.orientationFlags, flag, enabled));
  }

  // Language

  @Override
  public final void onLanguagePackEvent (int event, int arg1) {
    boolean directionChanged = Lang.hasDirectionChanged(event, arg1);
    if (directionChanged) {
      if (statusBar != null) {
        statusBar.updateDirection();
      }
    }


    switch (event) {
      case Lang.EVENT_DIRECTION_CHANGED:
        break;
      case Lang.EVENT_DATE_FORMAT_CHANGED:
        break;

      case Lang.EVENT_PACK_CHANGED: {
        if (statusBar != null)
          statusBar.updateText(0);
        break;
      }
      case Lang.EVENT_STRING_CHANGED: {
        if (statusBar != null)
          statusBar.updateText(arg1);
        break;
      }
    }
  }

  // Thumbnail API

  private List<ViewController<?>> openedThumbnails;
  private DragDropLayout thumbnailWrap;

  public final void closeThumbnails (Class<? extends ViewController<?>> clazz) {
    if (openedThumbnails != null) {
      for (ViewController<?> c : openedThumbnails) {
        if (c.getClass() == clazz) {
          closeThumbnail(c);
          break;
        }
      }
    }
  }

  public final void openThumbnail (@NonNull ViewController<?> c) {
    if (openedThumbnails != null && openedThumbnails.contains(c))
      return;

    if (openedThumbnails == null)
      openedThumbnails = new ArrayList<>();
    if (thumbnailWrap == null) {
      thumbnailWrap = new DragDropLayout(this);
      thumbnailWrap.setPadding(0, HeaderView.getTopOffset(), 0, 0);
      thumbnailWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    if (thumbnailWrap.getParent() == null) {
      addToRoot(thumbnailWrap, false);
    }

    openedThumbnails.add(c);
    thumbnailWrap.addViewAnimated(c.getThumbnailWrap());
  }

  public final void closeThumbnail (@NonNull ViewController<?> c) {
    int index = openedThumbnails != null ? openedThumbnails.indexOf(c) : -1;
    if (index == -1)
      return;
    openedThumbnails.remove(index);
    thumbnailWrap.removeViewAnimated(c.getThumbnailWrap(), true);
  }

  // Confetti API

  private KonfettiView konfettiView;

  public void performConfetti (View anchorView, int pivotX, int pivotY) {
    if (konfettiView == null) {
      konfettiView = new KonfettiView(this);
      konfettiView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      addToRoot(konfettiView, true);
    }

    int[] pos;
    pos = Views.getLocationInWindow(rootView);

    int baseX = pos[0];
    int baseY = pos[1];

    pos = Views.getLocationInWindow(anchorView);
    pivotX += pos[0] - baseX;
    pivotY += pos[1] - baseY;

    konfettiView.start(
      KonfettiBuilder.buildKonfettiParty(pivotX, pivotY)
    );
  }

  private boolean activityReady;

  // see UI.getResources(): on some Android 4 firmware each call of the system's costs, and views ask for them constantly
  private android.content.res.Resources tgx101Resources;

  @Override
  public android.content.res.Resources getResources () {
    if (Build.VERSION.SDK_INT >= 21) {
      return super.getResources();
    }
    android.content.res.Resources resources = tgx101Resources;
    if (resources == null) {
      tgx101Resources = resources = super.getResources();
    }
    return resources;
  }

  public void markActivityReady () {
    if (!activityReady) {
      activityReady = true;
      try {
        reportFullyDrawn();
      } catch (Throwable t) {
        Log.i("Unable to call reportFullyDrawn()", t);
      }
    }
  }
}
