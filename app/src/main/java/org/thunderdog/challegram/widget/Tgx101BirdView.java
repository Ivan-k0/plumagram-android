/*
 * This file is a part of TGx101, a modification of Telegram X
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

/**
 * TGx101 (user 2026-10-20/21, mockup «Кнопка-птица» №8 «Язычок у края» + «Веер» Б, first ring): a half-capsule with the
 * bird pressed to the screen's edge, over every chat list, when the side menu is on and ✎ is off.
 * Tap — the side menu. Hold — a ring of up to 5 actions around the finger; the finger slides to one and lets go.
 * Holding 2.5 s without moving lifts the bird: it follows the finger and sticks to the nearer edge where it is let go.
 * A hint at the bottom says so until the bird was moved once, or for its first minute on screen.
 */
public class Tgx101BirdView extends View {
  public interface Callback {
    /** the message field she stands over (and rides with), or null */
    @Nullable View birdField ();
    /** the emoji panel is in the keyboard's place */
    boolean birdPanelShown ();
    /** how far the field's card still stands over its rest once that panel has gone */
    float birdFieldTail ();
    /** an action of the ring ({@link org.thunderdog.challegram.ui.Tgx101Bird#ACTION_STORAGE} etc.) */
    void onBirdAction (int action);
    /** the accounts ring: an account was picked ({@code accountId}) or «Add account» ({@code -1}) */
    void onBirdAccount (int accountId);
    /** room taken at the bottom by the host (folders at the bottom etc.) */
    default int birdBottomInset () { return 0; }
    /** the ring's items as they are now (null — keep) */
    default @Nullable Item[] birdItems () { return null; }
    /** whether two taps on the bird do something (MagiX → Features → Bird) */
    default boolean birdHasDoubleTap () { return false; }
    /** two taps on the bird, while {@link #birdHasDoubleTap()} */
    default void onBirdDoubleTap () { }
  }

  public static final class Item {
    final int id, icon, color;
    final String title;
    final int accountId; // the account's id (0 is a real one) — in the accounts ring the avatar instead of the icon
    @Nullable AvatarReceiver avatar;
    @Nullable Drawable drawable;
    // a folded mini app: its bot's avatar
    long userId;
    @Nullable Tdlib userTdlib;

    // a folded site: its icon, or its first letter
    @Nullable android.graphics.Bitmap siteIcon;
    @Nullable String siteLetter;

    public Item setSite (@Nullable android.graphics.Bitmap icon, String title) {
      this.siteIcon = icon;
      String t = title != null ? title.trim() : "";
      this.siteLetter = t.isEmpty() ? "?" : t.substring(0, Character.charCount(t.codePointAt(0))).toUpperCase();
      return this;
    }

    public Item setUser (Tdlib tdlib, long userId) {
      this.userTdlib = tdlib;
      this.userId = userId;
      return this;
    }

    public Item (int id, int icon, int color, String title) {
      this(id, icon, color, title, 0);
    }

    public Item (int id, int icon, int color, String title, int accountId) {
      this.id = id; this.icon = icon; this.color = color; this.title = title; this.accountId = accountId;
    }
  }

  // (user 2026-10-21 «будем менять кнопку: вариант 5, птица без круга, отступ от края стандартный»): the faceted bird
  // itself is the button — 44 dp with a shadow, no plate; a 56 dp invisible circle takes the finger, 16 dp from the edge
  private static final float BUTTON = 56f, BIRD_SIZE = 44f, MARGIN = 16f, RING_R = 84f, ITEM = 46f;
  private static final long HOLD_MS = 400, MOVE_MS = 2500;
  // the bird of the mockup, 24×24
  private static final String BIRD = "M22.96,9.56 L20.39,8.82 L18.58,7.12 L16.47,7.24 L14.19,9.11 L14.03,9.11 L11.42,4.31 L6.79,1.41 L6.46,1.29 L7.00,3.56 L6.95,3.89 L6.38,3.73 L1.95,1.87 L2.32,2.70 L8.15,13.08 L8.32,13.57 L1.25,22.30 L1.00,22.71 L16.47,14.23 L16.71,13.61 L17.91,9.31 L18.08,9.15 L18.66,9.15 L18.66,9.44 L18.24,10.84 L18.33,11.17 L22.26,12.21 L22.38,12.08 L23.00,9.77 Z";

  private Drawable closeDrawable;
  private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  {
    ringPaint.setStyle(Paint.Style.STROKE);
    ringPaint.setStrokeCap(Paint.Cap.ROUND);
  }
  private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG),
    textPaint = new Paint(Paint.ANTI_ALIAS_FLAG), birdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path birdPath = new Path(), birdScaled = new Path();
  // the mockup's facets over the outline, each in its own shade of the accent
  private static final String[] FACETS = {
    "M8.28,13.70 L1.04,22.63 L7.45,19.11 Z",
    "M22.71,9.52 L20.39,8.86 L18.66,7.20 L18.33,7.12 L16.38,7.33 L13.57,9.60 L13.45,9.85 L16.51,14.07 L18.41,7.66 L18.66,7.78 L18.74,9.06 L18.24,11.01 L18.41,11.17 L22.26,12.17 L22.83,10.30 L22.88,9.81 L20.73,10.72 L20.48,10.72 L20.39,10.47 L21.59,10.10 L22.67,9.64 Z",
    "M1.99,1.91 L8.36,13.36 L10.10,5.34 Z",
    "M10.10,5.30 L10.14,5.59 L8.36,13.53 L16.42,14.19 L16.55,14.07 L16.34,13.98 L13.49,10.02 L13.53,9.60 L13.20,9.60 Z",
    "M7.45,19.20 L16.55,14.11 L15.89,14.19 L8.40,13.57 L8.32,13.45 L8.32,13.74 L8.15,13.78 L8.32,13.82 L8.32,14.23 Z",
    "M6.46,1.33 L7.04,3.69 L7.00,3.94 L10.10,5.26 L13.32,9.68 L14.03,9.19 L11.46,4.39 L7.24,1.70 Z"
  };
  private static final float[] FACET_ALPHA = {.82f, .95f, .66f, .5f, .42f, .72f};
  private final Path[] facets = new Path[FACETS.length];
  private final Path[] facetsScaled = new Path[FACETS.length];
  private float scaledX = Float.NaN, scaledY = Float.NaN, scaledSize = Float.NaN;
  private final Matrix matrix = new Matrix();
  private final RectF rect = new RectF();
  // (user 2026-10-21 «номер 1»): the header's blue, lighter facets, a 2 dp shadow
  private static int birdColor () {
    return org.thunderdog.challegram.theme.Theme.isDark() ? 0xff5ea8e6 : 0xff3d8fd6;
  }
  private final Paint facetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private int shadowFor = -1;
  private final int touchSlop;

  private @Nullable Callback callback;
  private @Nullable Tdlib tdlib;
  private boolean active;

  // place: side and height (a share of the room), per orientation
  private boolean right = true;
  // dp from the bottom of the room; 0 — the default place (user 2026-10-21 photo: low, near the last chats; with the
  // navigation buttons right above them). A share of the room moved the bird whenever the room changed — «сместилась сама»
  private int fromBottomDp;

  // the ring
  private Item[] items = new Item[0];
  private float[] highlight = new float[0];

  private float labelTargetX, labelTargetY, labelTargetAlpha;
  private @androidx.annotation.Nullable String labelTargetTitle, labelTitle, labelOldTitle;
  private float labelX, labelY, labelShown, labelSwap = 1f;
  private boolean labelInit;
  private long labelLastStep;

  private boolean tgx101StepLabel (Canvas c) {
    long now = android.os.SystemClock.uptimeMillis();
    float dt = labelLastStep == 0 ? 16f : Math.min(48f, now - labelLastStep);
    labelLastStep = now;
    float k = 1f - (float) Math.exp(-dt / 70f); // ~0.2 s to settle
    boolean more = false;
    if (labelTargetTitle != null) {
      if (!labelInit) {
        labelX = labelTargetX;
        labelY = labelTargetY;
        labelInit = true;
      }
      if (!labelTargetTitle.equals(labelTitle)) {
        labelOldTitle = labelShown > .05f ? labelTitle : null;
        labelTitle = labelTargetTitle;
        labelSwap = labelOldTitle != null ? 0f : 1f;
      }
      labelX += (labelTargetX - labelX) * k;
      labelY += (labelTargetY - labelY) * k;
      labelShown += (labelTargetAlpha - labelShown) * k;
      if (Math.abs(labelTargetX - labelX) > .5f || Math.abs(labelTargetY - labelY) > .5f) more = true; else { labelX = labelTargetX; labelY = labelTargetY; }
    } else {
      labelShown += (0f - labelShown) * k;
    }
    if (labelSwap < 1f) {
      labelSwap = Math.min(1f, labelSwap + dt / 160f);
      more = true;
    }
    if (Math.abs(labelShown - (labelTargetTitle != null ? labelTargetAlpha : 0f)) > .01f) more = true;
    if (labelShown > .02f && labelTitle != null) {
      if (labelOldTitle != null && labelSwap < 1f) {
        drawLabel(c, labelOldTitle, labelX, labelY - Screen.dp(6f) * labelSwap, labelShown * (1f - labelSwap), true);
        drawLabel(c, labelTitle, labelX, labelY + Screen.dp(6f) * (1f - labelSwap), labelShown * labelSwap, true);
      } else {
        drawLabel(c, labelTitle, labelX, labelY, labelShown, true);
      }
    }
    if (labelShown <= .02f && labelTargetTitle == null) {
      labelInit = false;
      labelTitle = null;
    }
    return more;
  }
  private int highlighted = -1;
  private boolean ringOpen, accountsRing, ringByFinger;
  private float ring; // 0..1
  private float ringCx, ringCy;
  private long ringAnimStart;
  private float ringFrom;

  // the finger
  private boolean pressed, moved, moving;
  private float downX, downY, fingerX, fingerY;
  private float press; // 0..1
  private float lift; // 0..1 — off the edge, following the finger
  private float liftX, liftY; // where the lifted bird is
  private long liftAnimStart = -1;
  private boolean liftOpening;
  private float hint; // 0..1
  private long hintShownSince;
  private static final long HINT_MS = 60_000;
  private long lastFrame;
  // (user 2026-10-21, variant 1 «как AssistiveTouch»): 3 s untouched the bird pales to 40%; a finger brings it back
  private static final long IDLE_MS = 3000;
  // (user 2026-10-21 «ещё бледнее, но только фон»): the half-capsule pales to 20%, the bird in it is a see-through hole
  private static final float IDLE_ALPHA = .2f; // (user 2026-10-21 «ещё более прозрачной, 80%»)
  private long lastTouch = SystemClock.uptimeMillis();
  private float shown = IDLE_ALPHA;

  private final Runnable holdRunnable = () -> {
    if (pressed && !moving && !ringOpen) {
      tgx101TakeOver();
      openRing(false, true);
    }
  };

  // (user 2026-11-23 «птичку активной только по короткому удержанию, обычный клик вообще не должен на неё реагировать;
  // затупы при скролле или открытии меню — приложение ждёт, будет ли долгое нажатие»): the finger goes to what lies under
  // the bird at once — a tap, a scroll, a hold of the list — and the bird takes it only after a short hold
  private static final long PASS_HOLD_MS = 300;
  private @Nullable View passTarget;

  /** the hold came: what lay under the bird lets the finger go, the bird takes it */
  private void tgx101TakeOver () {
    View target = passTarget;
    passTarget = null;
    if (target == null) return;
    if (downEvent == null) return;
    MotionEvent cancel = MotionEvent.obtain(downEvent);
    cancel.setAction(MotionEvent.ACTION_CANCEL);
    forward(target, cancel);
    cancel.recycle();
    animatePress();
    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
  }
  private final Runnable moveRunnable = () -> {
    if (pressed && !moved) startMove();
  };

  public Tgx101BirdView (Context context) {
    super(context);
    touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    birdPaint.setColor(birdColor());
    textPaint.setTypeface(Fonts.getRobotoMedium());
    textPaint.setTextSize(Screen.dp(12f));
    try {
      Path p = androidx.core.graphics.PathParser.createPathFromPathData(BIRD);
      if (p != null) birdPath.set(p);
    } catch (Throwable ignored) { }
    for (int i = 0; i < FACETS.length; i++) {
      try {
        facets[i] = androidx.core.graphics.PathParser.createPathFromPathData(FACETS[i]);
      } catch (Throwable ignored) { }
    }
    hint = Settings.instance().tgx101BirdMoveLearned() ? 0f : 1f;
    readPlace();
    setAlpha(0f); // nowhere yet: the first screen that wants her has her fly in
    setVisibility(INVISIBLE);
  }

  public void setCallback (@Nullable Callback callback, @Nullable Tdlib tdlib) {
    this.callback = callback;
    this.tdlib = tdlib;
  }

  public void setActive (boolean active) {
    if (this.active == active) return;
    this.active = active;
    tgx101Fly();
  }

  // (user 2026-12-23 «пусть просто аккуратно затухает и появляется», after a flight up to her edge and a ride with the field):
  // whatever takes her away — another screen, the search, a panel — she pales in her place, and comes back the same way.
  // A turn half way starts from where she is. (the same evening, «практически как будто нет анимации, но чтобы не разом»): 160 and
  // 220 ms were too long — four or five frames, no more
  private static final long FADE_OUT_MS = 70, FADE_IN_MS = 80, TAP_WAIT_MS = 900;
  private float flight = 1f; // 0 — in her place, 1 — gone
  private boolean flightOut = true; // where she is going
  private @Nullable android.animation.ValueAnimator flightAnimator;

  private void tgx101Fly () {
    final boolean out = !active || tgx101MadeRoom;
    if (flightOut == out) {
      if (out && !active && flightAnimator == null) setVisibility(INVISIBLE);
      return;
    }
    flightOut = out;
    if (flightAnimator != null) {
      android.animation.ValueAnimator old = flightAnimator;
      flightAnimator = null; // first: a cancel ends the animation too, and she would jump to where it led
      old.cancel();
    }
    if (out) closeRing(false);
    // (video 2026-11-05 23:23, «подёргивания, когда свайп не завершён»): GONE asked the whole window for a new layout each time a
    // swipe «back» showed the screen below and hid it again; INVISIBLE does not, and a hidden bird takes no touches either way
    setVisibility(VISIBLE);
    final float from = flight, to = out ? 1f : 0f;
    final android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
    animator.setDuration(Math.max(32, Math.round((out ? FADE_OUT_MS : FADE_IN_MS) * Math.min(1f, Math.abs(to - from)))));
    animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
    animator.addUpdateListener(an -> tgx101ApplyFlight(from + (to - from) * (float) an.getAnimatedValue()));
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (flightAnimator != animator) return; // turned back half way
        flightAnimator = null;
        tgx101ApplyFlight(to);
        if (!Tgx101BirdView.this.active) setVisibility(INVISIBLE);
      }
    });
    flightAnimator = animator;
    animator.start();
  }

  private void tgx101ApplyFlight (float value) {
    flight = value;
    setAlpha(Math.max(0f, Math.min(1f, 1f - value)) * rideAlpha);
  }

  // (user 2026-12-23): in a chat she is gone before the rising field gets to her — a fade of its own time alone let the field
  // run over her — and comes back once it is down again. Read from where the field is drawn, in the same frame, so every
  // keyboard, the emoji panel and an interrupted ride are followed alike
  private float rideAlpha = 1f;
  private float rideRestGap; // the field's bottom at rest, over the navigation
  private int rideLegacyRest, rideLegacyWidth;
  private boolean rideBusy;
  private int rideClearFrames;
  private long rideTapDone, ridePanelAt;
  private long rideFrame;
  private final int[] rideAt = new int[2];

  private final android.view.ViewTreeObserver.OnPreDrawListener rideWatch = () -> {
    if (active || flight < 1f) rideStep();
    return true;
  };

  /** the field or what holds it is drawn off its place: a ride is on */
  private static boolean rideMoving (View field) {
    View view = field;
    for (int i = 0; i < 3 && view != null; i++) {
      if (view.getTranslationY() != 0f) return true;
      view = view.getParent() instanceof View ? (View) view.getParent() : null;
    }
    return false;
  }

  private void rideStep () {
    final View field = callback != null ? callback.birdField() : null;
    final View root = getRootView();
    boolean busy = false, asked = false;
    if (field != null && root != null && root.getHeight() > 0 && field.getHeight() > 0 && androidx.core.view.ViewCompat.isAttachedToWindow(field)) {
      if (field.getParent() instanceof View) { // the field itself tells a held place for 0.45 s after the emoji panel (its cursor handles need that)
        ((View) field.getParent()).getLocationInWindow(rideAt);
        rideAt[1] += Math.round(field.getTop() + field.getTranslationY());
      } else {
        field.getLocationInWindow(rideAt);
      }
      final int bottom = rideAt[1] + field.getHeight();
      int keyboard = 0;
      float rest;
      if (Build.VERSION.SDK_INT >= 23 && getRootWindowInsets() != null) {
        int nav = getRootWindowInsets().getStableInsetBottom();
        keyboard = Math.max(0, getRootWindowInsets().getSystemWindowInsetBottom() - nav);
        int floor = root.getHeight() - nav;
        // «Send as» keeps the field up with no keyboard: that is not its rest
        if (keyboard == 0 && !rideMoving(field) && !callback.birdPanelShown() && floor - bottom < Screen.dp(120f)) rideRestGap = floor - bottom;
        rest = floor - rideRestGap;
      } else {
        if (rideLegacyWidth != root.getWidth()) {
          rideLegacyWidth = root.getWidth();
          rideLegacyRest = bottom;
        }
        rideLegacyRest = Math.max(rideLegacyRest, bottom);
        rest = rideLegacyRest;
      }
      float lift = Math.max(0f, rest - bottom);
      // the tap comes well before the keyboard: she uses that time to pale softly, not in the few frames the field takes to reach her
      long sinceTap = field instanceof org.thunderdog.challegram.component.chat.InputView
        ? SystemClock.uptimeMillis() - ((org.thunderdog.challegram.component.chat.InputView) field).tgx101TappedAt() : Long.MAX_VALUE;
      long tappedAt = SystemClock.uptimeMillis() - sinceTap;
      if (keyboard > 0) rideTapDone = tappedAt; // it has come: from here on its own place tells
      asked = sinceTap < TAP_WAIT_MS && Math.abs(tappedAt - rideTapDone) > 2;
      // up: away at once; down: back as soon as the field is under her, not when the last of its slide is over
      float clear = Screen.dp(16f);
      if (lastDrawnCy >= 0 && getParent() instanceof View) {
        ((View) getParent()).getLocationInWindow(at);
        clear = Math.max(clear, rideAt[1] + lift - (at[1] + getTop() + lastDrawnCy + Screen.dp(BIRD_SIZE / 2f)) - Screen.dp(4f));
      }
      final boolean panel = callback.birdPanelShown();
      busy = asked || keyboard > 0 || Math.max(lift, callback.birdFieldTail()) > clear || panel;
      if (panel) ridePanelAt = SystemClock.uptimeMillis();
      // the layout goes first, its slide is put on a frame later: one frame «down» is not down yet
      if (busy) rideClearFrames = 0;
      else if (rideBusy && ++rideClearFrames < 2) {
        busy = true;
        postInvalidateOnAnimation();
      }
    }
    if (busy && !rideBusy) closeRing(false);
    if (busy != rideBusy) {
      rideBusy = busy;
      if (asked) postInvalidateDelayed(TAP_WAIT_MS + 20); // no keyboard came (a hardware one): a frame to come back in
      org.thunderdog.challegram.Tgx101Diag.mark("bird: " + (busy ? "away — the field goes up" : "back — the field is down"));
    }
    final float target = busy ? 0f : 1f;
    long now = SystemClock.uptimeMillis();
    float dt = rideFrame == 0 ? 16f : Math.max(1f, Math.min(34f, now - rideFrame));
    float alpha = busy ? Math.max(0f, rideAlpha - dt / FADE_OUT_MS) : Math.min(1f, rideAlpha + dt / FADE_IN_MS);
    if (callback != null && callback.birdPanelShown()) alpha = 0f; // it stands up at once, with no ride: she must not hang over it
    if (alpha == rideAlpha) {
      rideFrame = 0;
      // the emoji panel's slide ends with no frame after it: she waited for the cursor's blink, half a second
      if (busy && !callback.birdPanelShown() && SystemClock.uptimeMillis() - ridePanelAt < 1200) postInvalidateOnAnimation();
      return;
    }
    rideFrame = now;
    rideAlpha = alpha;
    tgx101ApplyFlight(flight);
    if (alpha != target) postInvalidateOnAnimation();
  }

  private boolean tgx101MadeRoom;

  private boolean tgx101AwayForPlayer, tgx101AwayForKeyboard, tgx101AwayForBottom, tgx101AwayForMenu;

  public void tgx101AwayForMenu (boolean away) {
    if (tgx101AwayForMenu == away) return;
    tgx101AwayForMenu = away;
    tgx101ApplyAway();
  }

  /** (user 2026-12-01 11:25 «открыл смайлы — птичка всё равно появилась»): the chat's bottom is taken by something that is not the
   *  keyboard — the emoji / sticker / GIF panel, selected messages, a voice or round being recorded, the field's suggestions */
  public void tgx101SetBottomBusy (boolean busy) {
    if (tgx101AwayForBottom == busy) return;
    tgx101AwayForBottom = busy;
    org.thunderdog.challegram.Tgx101Diag.mark("bird: " + (busy ? "away — the chat's bottom is taken" : "back — the chat's bottom is free"));
    tgx101ApplyAway();
  }

  /** (2026-11-13) the input field's player out: the bird fades away and takes no touches, then comes back */
  public void tgx101MakeRoom (boolean away) {
    tgx101AwayForPlayer = away;
    tgx101ApplyAway();
  }

  // (vivo 2026-12-20 05:40, perfetto of the keyboard opened and closed, h64): the bird covers the whole window, and while it
  // faded away with the keyboard the GPU drew the whole window again into a layer of its own («alpha caused saveLayer
  // 1440x3200») each frame of the ride. Its parts are drawn with the fade each, no layer
  @Override
  public boolean hasOverlappingRendering () {
    return false;
  }

  private void tgx101ApplyAway () {
    boolean away = tgx101AwayForPlayer || tgx101AwayForKeyboard || tgx101AwayForBottom || tgx101AwayForMenu;
    if (tgx101MadeRoom == away) return;
    tgx101MadeRoom = away;
    tgx101Fly();
  }

  private final Runnable tgx101RecheckKeyboard = () -> tgx101KeyboardWatchRun();
  private void tgx101KeyboardWatchRun () { tgx101KeyboardWatch.onGlobalLayout(); }

  // (user 2026-11-29 «когда открыта клавиатура, птички быть не должно»): it fades away while the keyboard is up
  private final android.view.ViewTreeObserver.OnGlobalLayoutListener tgx101KeyboardWatch = () -> {
    androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(this);
    boolean keyboard = insets != null && insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime());
    // (user 2026-12-08 video, «Send as» over the keyboard): the keyboard went only for the window and comes back when it
    // closes — the bird came back meanwhile and sat on the microphone (the field stays where the keyboard kept it)
    if (!keyboard && getContext() instanceof org.thunderdog.challegram.BaseActivity
      && ((org.thunderdog.challegram.BaseActivity) getContext()).tgx101IsAnyKeyboardHeld()) {
      keyboard = true;
      removeCallbacks(tgx101RecheckKeyboard);
      postDelayed(tgx101RecheckKeyboard, 800); // the hold may end with no keyboard and no layout to tell
    }
    if (callback != null && callback.birdField() != null) keyboard = false; // she rides with the field (rideStep)
    if (keyboard != tgx101AwayForKeyboard) {
      tgx101AwayForKeyboard = keyboard;
      org.thunderdog.challegram.Tgx101Diag.mark("bird: " + (keyboard ? "away — the keyboard is up" : "back — the keyboard went"));
      tgx101ApplyAway();
    }
  };


  public boolean isActive () {
    return active && getVisibility() == VISIBLE;
  }

  public void setItems (Item[] items) {
    for (Item old : this.items) {
      if (old.userId != 0 && old.avatar != null) {
        old.avatar.destroy();
        old.avatar = null;
      }
    }
    for (Item item : items) {
      if (item.userId != 0 && item.userTdlib != null && item.avatar == null) {
        AvatarReceiver avatar = new AvatarReceiver(this);
        avatar.requestUser(item.userTdlib, item.userId, AvatarReceiver.Options.NONE);
        if (androidx.core.view.ViewCompat.isAttachedToWindow(this)) avatar.attach();
        item.avatar = avatar;
      }
    }
    this.items = items;
    this.highlight = new float[items.length];
  }

  // TGx101 (user 2026-12-09, mockup «Птичка» А «тянуться в самый верх — что за удобство? под веером всегда должно быть
  // место»): folded mini apps stand in a row at the bird's own height, where the finger already is; the ring goes above them
  // (user 2026-12-09 «два полукольца… в приоритете системные значки, вторым рядом ссылки; в поле зрения не больше 3, краешки
  // других еле видны — крутится, как барабан»): «Досмотреть» and the folded mini apps on an outer arc beyond the ring
  private static final int DRUM_VISIBLE = 3;
  private float drumOffset, drumScroll; // the first shown one; the turn while the finger is at the drum's end
  private int closeTarget = -1; // the folded mini app whose ✕ is under the finger

  private boolean isDrum (int i) {
    return isApp(i); // «Досмотреть» is one of the ring's own (user 2026-12-09: in Music's place, the ring takes six)
  }

  private int drumIndex (int i) {
    int k = 0;
    for (int j = 0; j < i; j++) if (isDrum(j)) k++;
    return k;
  }

  private int drumCount () {
    int k = 0;
    for (int j = 0; j < items.length; j++) if (isDrum(j)) k++;
    return k;
  }

  private float drumR () {
    return (twoRows() ? RING_R_OUTER : RING_R) + ITEM + 10f;
  }

  private float drumStep () {
    return (float) Math.toDegrees(Screen.dp(ITEM + 8f) / (float) Screen.dp(drumR()));
  }

  /** where the item stands on the drum: 0 is the middle of the three shown */
  private float drumPos (int i) {
    int shown = Math.min(DRUM_VISIBLE, drumCount());
    return drumIndex(i) - drumOffset - (shown - 1) / 2f;
  }

  private float drumAlpha (int i) {
    float p = Math.abs(drumPos(i)), edge = (Math.min(DRUM_VISIBLE, drumCount()) - 1) / 2f;
    if (p <= edge + .05f) return 1f;
    if (p >= edge + 1.2f) return 0f;
    return .18f * (1f - (p - edge - 1f) / .2f > 1f ? 1f : Math.max(0f, 1f - (p - edge - 1f) / .2f)) + (p < edge + 1f ? (1f - (p - edge)) * .82f : 0f);
  }

  private boolean tgx101DrumStep (float dt) {
    if (drumScroll == 0f || !ringOpen) return false;
    float max = Math.max(0, drumCount() - DRUM_VISIBLE);
    float next = Math.max(0f, Math.min(max, drumOffset + drumScroll * dt / 1000f * 3.2f));
    if (next == drumOffset) return false;
    drumOffset = next;
    updateHighlight();
    return true;
  }

  private boolean isApp (int i) {
    if (accountsRing || i >= items.length) return false;
    int id = items[i].id;
    return id >= org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP || id == org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP_CLOSE_ALL;
  }

  private int firstApp () {
    for (int i = 0; i < items.length; i++) if (isApp(i)) return i;
    return -1;
  }

  private final Runnable tgx101AppsChanged = this::invalidate;
  {
    org.thunderdog.challegram.ui.Tgx101MiniApps.addListener(tgx101AppsChanged);
  }

  public boolean isRingOpen () {
    return ringOpen;
  }

  /** back pressed: the ring closes */
  public boolean onBackPressed () {
    if (ringOpen) {
      closeRing(false);
      return true;
    }
    return false;
  }

  @Override
  protected void onConfigurationChanged (Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    readPlace();
    invalidate();
  }

  private boolean landscape () {
    return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
  }

  // (user 2026-10-26 «птица не держит расположение, где бы я её ни выставил — везде на этом месте»): every bird (chat
  // lists, archive, chats) re-reads the place once any of them was moved
  private static int placeGeneration;
  private int readGeneration = -1;

  private void readPlace () {
    readGeneration = placeGeneration;
    int value = Settings.instance().tgx101BirdSpot(landscape());
    right = value >= 0;
    fromBottomDp = Math.max(0, Math.abs(value) - 1);
  }

  private boolean navButtons () {
    return Build.VERSION.SDK_INT >= 23 && getRootWindowInsets() != null && getRootWindowInsets().getStableInsetBottom() > Screen.dp(32f);
  }

  // room

  // (user video 2026-10-21 19:04 «иконка сама поднялась и опустилась»): the room's bottom is the screen's (above the
  // navigation), not the list's own — the list growing, shrinking or sliding for a moment no longer moves the bird
  private final int[] at = new int[2];

  private int bottomRoom () {
    int bottom = getHeight();
    if (Build.VERSION.SDK_INT >= 23 && getRootWindowInsets() != null && getRootView() != null && getRootView().getHeight() > 0) {
      // the navigation only — not the keyboard (log 2026-10-22: the bird jumped 286 dp up whenever a keyboard showed)
      int nav = getRootWindowInsets().getStableInsetBottom();
      if (getParent() instanceof View) { // not her own place in the window: it moves with her flight
        ((View) getParent()).getLocationInWindow(at);
        at[1] += getTop();
      } else {
        getLocationInWindow(at);
      }
      bottom = getRootView().getHeight() - nav - at[1];
    }
    // (user 2026-12-14 «птица в списке чатов не привязана к месту, должна быть везде на одной высоте»): one room on every screen —
    // the bottom menu only keeps the bird off itself (tabCy)
    return bottom;
  }

  private float lastDrawnCy = -1, lastTargetCy = -1;
  private int lastHeight = -1;
  private float glide = 1f; // the share of the way to her height made in this frame
  private int lastRoom = -1;

  private float minCy () {
    return Screen.dp(BUTTON / 2f + 12f);
  }

  // (user 2026-12-14 «не давай разрешение опускать так низко птицу, даже без нижнего меню»): never lower than just above where the
  // bottom menu stands — on every screen, with it or without it
  private float maxCy () {
    float floor = Screen.dp(Tgx101NavCapsule.HEIGHT_DP + 8f + BUTTON / 2f + 6f);
    return Math.max(minCy(), bottomRoom() - floor);
  }

  private float tabCy () {
    if (readGeneration != placeGeneration) readPlace();
    float min = minCy(), max = maxCy();
    int capsule = callback != null ? callback.birdBottomInset() : 0;
    if (capsule > 0) max = Math.max(min, Math.min(max, bottomRoom() - capsule - Screen.dp(BUTTON / 2f + 6f))); // never on the bottom menu
    float cy = fromBottomDp > 0 ? bottomRoom() - Screen.dp(fromBottomDp) : bottomRoom() - Screen.dp(navButtons() ? BUTTON / 2f + 4f : 90f);
    if (splitWindow()) {
      // (user 2026-12-16 10:57, photo; vivo 15:46: in the top half the bird stood in the chat's header under ⋮, in the bottom
      // half over a bubble): the place the user picked is of the whole screen — in half of it the same distance from the
      // bottom is half the window up. In a split window the bird sits at its lowest place, over the field, as by default
      cy = max;
    }
    return Math.max(min, Math.min(max, cy));
  }

  /** the app shares the screen with another one (Android 7+ split screen or a free window) */
  private boolean splitWindow () {
    if (Build.VERSION.SDK_INT < 24) return false;
    android.app.Activity activity = org.thunderdog.challegram.tool.UI.getContext(getContext());
    return activity != null && activity.isInMultiWindowMode();
  }

  /** the centre of the bird where it sits at its edge */
  private float restCx (boolean right) {
    // (user 2026-10-21 screenshot «ближе к краю, крыло — у края времени»): the wing tip (x 23 of 24), not the touch
    // circle, stands 16 dp from the edge — where the chat list's times end
    float off = Screen.dp(MARGIN) + Screen.dp(BIRD_SIZE) * (23f / 24f - .5f);
    return right ? getWidth() - off : off;
  }

  // (group 2026-11-29 17:15, someone's video: «пока интерфейс подпрыгивает, птичка неактивна — нажатия не воспринимаются»)
  // a finger down near the bird that it doesn't take: why — for the test build's journal
  private void tgx101LogMissedDown (MotionEvent e) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    float x = e.getX(), y = e.getY();
    double distance = Math.hypot(x - restCx(right), y - tabCy());
    if (distance > Screen.dp(BUTTON * 1.5f)) return;
    String why = tgx101MadeRoom || rideBusy ? "made room" : !active ? "not active" : getVisibility() != VISIBLE ? "hidden" : ringOpen ? "ring open" : !hitsTab(x, y) ? "beside the tab" : null;
    if (why == null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("bird: finger down not taken — " + why + ", " + Math.round(distance / Screen.dp(1f)) + " dp from the tab centre (tab y " + Math.round(tabCy() / Screen.dp(1f)) + ", drawn y " + Math.round(lastDrawnCy / Screen.dp(1f)) + " dp), alpha " + getAlpha());
  }

  private boolean hitsTab (float x, float y) {
    // (user 2026-12-14 «не могу птичку вызвать по долгому удержанию из списка чатов», log: tab y 443, drawn y 509 dp): the finger
    // aims at the bird it sees — where it was drawn last, not where the room counted right now would put it
    float cy = !moving && lastDrawnCy >= 0 ? lastDrawnCy : tabCy();
    return Math.hypot(x - restCx(right), y - cy) <= Screen.dp(BUTTON / 2f + 4f);
  }

  /** the screen under it changed (its room may differ — the bottom menu's height over the chat lists): drawn at once */
  public void tgx101Replace () {
    invalidate();
  }

  // touches

  @SuppressLint("ClickableViewAccessibility")
  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) tgx101LogMissedDown(e);
    if (tgx101MadeRoom || rideBusy) return false;
    if (!isActive()) return false;
    if (readGeneration != placeGeneration && !moving) readPlace();
    if (forwardTarget != null) {
      forward(forwardTarget, e);
      int action = e.getActionMasked();
      if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) forwardTarget = null;
      return true;
    }
    if (passTarget != null) {
      int action = e.getActionMasked();
      if (action == MotionEvent.ACTION_MOVE && !moved && Math.hypot(e.getX() - downX, e.getY() - downY) > touchSlop) {
        // moved before the hold: a scroll of what lies under — the bird stays out of it
        moved = true;
        pressed = false;
        removeCallbacks(holdRunnable);
        removeCallbacks(moveRunnable);
      }
      View target = passTarget;
      if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
        pressed = false;
        removeCallbacks(holdRunnable);
        removeCallbacks(moveRunnable);
        passTarget = null;
      }
      forward(target, e);
      return true;
    }
    float x = e.getX(), y = e.getY();
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        if (ringOpen && !ringByFinger) {
          // the accounts ring waits for a tap
          pressed = true;
          fingerX = x; fingerY = y;
          updateHighlight();
          return true;
        }
        if (ringOpen || !hitsTab(x, y)) return false;
        {
          // pass-through: no waiting, no press look — the bird only starts counting the short hold. With the double tap
          // on (by default) a tap waits for a second one — but not while the list under the bird still moves (user
          // 2026-11-24 «выключим двойной тап, когда экран движется»): then the tap goes through at once and stops it
          if (downEvent != null) downEvent.recycle();
          downEvent = MotionEvent.obtain(e);
          boolean waitsForSecond = callback != null && callback.birdHasDoubleTap() && !tgx101ListMoving(downEvent);
          View under = waitsForSecond ? null : findUnder(downEvent);
          if (under != null) {
            pressed = true;
            moved = moving = false;
            downX = fingerX = x; downY = fingerY = y;
            forwardTarget = null;
            passTarget = under;
            tgx101LastTap = 0;
            postDelayed(holdRunnable, PASS_HOLD_MS);
            postDelayed(moveRunnable, MOVE_MS);
            return true;
          }
        }
        pressed = true;
        moved = moving = false;
        downX = fingerX = x; downY = fingerY = y;
        if (downEvent != null) downEvent.recycle();
        downEvent = MotionEvent.obtain(e);
        forwardTarget = null;
        animatePress();
        postDelayed(holdRunnable, HOLD_MS);
        postDelayed(moveRunnable, MOVE_MS); // (user 2026-10-21 18:2x «всё-таки удержание 2,5 с лучше, верни как было»)
        getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      }
      case MotionEvent.ACTION_MOVE: {
        if (!pressed) return false;
        fingerX = x; fingerY = y;
        if (!moved && Math.hypot(x - downX, y - downY) > touchSlop) {
          moved = true;
          removeCallbacks(moveRunnable);
          if (!ringOpen && !moving) {
            // (user 2026-10-21 «только по удержанию, случайные свайпы не должны её активировать»): moved before the
            // hold — nothing happens, the finger is let go
            removeCallbacks(holdRunnable);
            pressed = false;
            animatePress();
            // (user 2026-10-21 «свайп по птице должен срабатывать, как будто её нет»): the gesture goes on to what lies
            // under the bird — the list, the folders, the side menu's or the system's swipe
            forwardTarget = findUnder(downEvent);
            if (forwardTarget != null) {
              forward(forwardTarget, e);
            }
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
          }
        }
        if (moving) {
          liftX = x; liftY = y;
          invalidate();
        } else if (ringOpen) {
          updateHighlight();
        }
        return true;
      }
      case MotionEvent.ACTION_UP: {
        if (!pressed) return false;
        pressed = false;
        removeCallbacks(holdRunnable);
        removeCallbacks(moveRunnable);
        animatePress();
        if (moving) {
          finishMove(x, y);
        } else if (ringOpen) {
          fingerX = x; fingerY = y;
          updateHighlight();
          if (highlighted >= 0) {
            pick(highlighted);
          } else if (ringByFinger && !moved) {
            // held and let go on the bird: the ring stays for a tap
            ringByFinger = false;
          } else {
            closeRing(false);
          }
        }
        else if (!moved) {
          // TGx101 (user 2026-10-26): a second tap within 350 ms is the bird's double tap (its action is chosen in MagiX);
          // while one is set, the first tap waits that long before it goes to what lies under the bird
          long now = android.os.SystemClock.uptimeMillis();
          boolean doubleTap = callback != null && callback.birdHasDoubleTap();
          if (doubleTap && now - tgx101LastTap < TGX101_DOUBLE_TAP_MS) {
            tgx101LastTap = 0;
            tgx101CancelPendingTap();
            org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.VIRTUAL_KEY);
            callback.onBirdDoubleTap();
            return true;
          }
          tgx101LastTap = now;
          if (doubleTap && downEvent != null) {
            tgx101CancelPendingTap();
            final MotionEvent down = MotionEvent.obtain(downEvent), up = MotionEvent.obtain(e);
            tgx101PendingTap = () -> {
              tgx101PendingTap = null;
              View under = findUnder(down);
              if (under != null) forward(under, up);
              down.recycle();
              up.recycle();
            };
            postDelayed(tgx101PendingTap, TGX101_DOUBLE_TAP_MS);
            return true;
          }
          // (user 2026-10-21 16:34 «птичка должна пропускать клики»): a tap goes to what lies under the bird
          View under = findUnder(downEvent);
          if (under != null) forward(under, e);
        }
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (!pressed) return false;
        pressed = false;
        removeCallbacks(holdRunnable);
        removeCallbacks(moveRunnable);
        animatePress();
        if (moving) finishMove(x, y); else closeRing(false);
        return true;
      }
    }
    return pressed;
  }

  // (user 2026-10-28 «время отклика»): a tap on the bird waited 330 ms before it reached what lies under it, in case a
  // second tap came; the user's double taps lift 130–165 ms apart (diagnostics log) — 230 ms is enough
  private static final long TGX101_DOUBLE_TAP_MS = 230;
  private long tgx101LastTap;
  private @Nullable Runnable tgx101PendingTap;

  private void tgx101CancelPendingTap () {
    if (tgx101PendingTap != null) {
      removeCallbacks(tgx101PendingTap);
      tgx101PendingTap = null; // its events are left to the collector: rare
    }
  }
  private @Nullable MotionEvent downEvent;
  private @Nullable View forwardTarget;

  /** the view under the bird that takes this finger: its siblings below it, top first */
  private @Nullable View findUnder (@Nullable MotionEvent down) {
    if (down == null || !(getParent() instanceof android.view.ViewGroup)) return null;
    android.view.ViewGroup parent = (android.view.ViewGroup) getParent();
    float px = down.getX() + getLeft(), py = down.getY() + getTop();
    for (int i = parent.indexOfChild(this) - 1; i >= 0; i--) {
      View child = parent.getChildAt(i);
      if (child.getVisibility() != VISIBLE) continue;
      float cx = px + parent.getScrollX() - child.getLeft() - child.getTranslationX();
      float cy = py + parent.getScrollY() - child.getTop() - child.getTranslationY();
      if (cx < 0 || cy < 0 || cx >= child.getWidth() || cy >= child.getHeight()) continue;
      if (forward(child, down)) return child;
    }
    return null;
  }

  /** a list under this point is scrolling or flinging */
  private boolean tgx101ListMoving (MotionEvent down) {
    if (!(getParent() instanceof android.view.ViewGroup)) return false;
    android.view.ViewGroup parent = (android.view.ViewGroup) getParent();
    float px = down.getX() + getLeft(), py = down.getY() + getTop();
    for (int i = parent.indexOfChild(this) - 1; i >= 0; i--) {
      View child = parent.getChildAt(i);
      if (child.getVisibility() != VISIBLE) continue;
      float cx = px - child.getLeft() - child.getTranslationX(), cy = py - child.getTop() - child.getTranslationY();
      if (cx < 0 || cy < 0 || cx >= child.getWidth() || cy >= child.getHeight()) continue;
      return tgx101Moving(child, cx, cy, 0);
    }
    return false;
  }

  private static boolean tgx101Moving (View view, float x, float y, int depth) {
    if (view instanceof androidx.recyclerview.widget.RecyclerView) {
      return ((androidx.recyclerview.widget.RecyclerView) view).getScrollState() != androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE;
    }
    if (!(view instanceof android.view.ViewGroup) || depth > 12) return false;
    android.view.ViewGroup group = (android.view.ViewGroup) view;
    for (int i = group.getChildCount() - 1; i >= 0; i--) {
      View child = group.getChildAt(i);
      if (child.getVisibility() != VISIBLE) continue;
      float cx = x + group.getScrollX() - child.getLeft() - child.getTranslationX(), cy = y + group.getScrollY() - child.getTop() - child.getTranslationY();
      if (cx < 0 || cy < 0 || cx >= child.getWidth() || cy >= child.getHeight()) continue;
      if (tgx101Moving(child, cx, cy, depth + 1)) return true;
    }
    return false;
  }

  private boolean forward (View child, MotionEvent e) {
    android.view.ViewGroup parent = (android.view.ViewGroup) getParent();
    MotionEvent copy = MotionEvent.obtain(e);
    copy.offsetLocation(getLeft() + parent.getScrollX() - child.getLeft() - child.getTranslationX(),
      getTop() + parent.getScrollY() - child.getTop() - child.getTranslationY());
    boolean handled = child.dispatchTouchEvent(copy);
    copy.recycle();
    return handled;
  }

  private float closeX (int i) {
    double a = Math.toRadians(drumAngle(i));
    return ringCx + (float) Math.cos(a) * Screen.dp(drumR() + ITEM * .5f + 18f);
  }

  private float closeY (int i) {
    double a = Math.toRadians(drumAngle(i));
    return ringCy - (float) Math.sin(a) * Screen.dp(drumR() + ITEM * .5f + 18f);
  }

  private void pick (int index) {
    if (closeTarget >= 0 && closeTarget == index && items[index].id >= org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP) {
      org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.VIRTUAL_KEY);
      int id = items[index].id;
      // (user 2026-12-09 «если я закрываю одну ссылку крестиком, барабан не должен закрываться»): the ring stays, waiting
      // for a tap, with that one gone
      if (callback != null) callback.onBirdAction(id - org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP + org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP_CLOSE);
      Item[] fresh = callback != null ? callback.birdItems() : null;
      if (fresh != null) setItems(fresh);
      closeTarget = -1;
      highlighted = -1;
      ringByFinger = false;
      drumOffset = Math.max(0f, Math.min(drumOffset, Math.max(0, drumCount() - DRUM_VISIBLE)));
      if (items.length == 0) closeRing(false);
      invalidate();
      return;
    }
    Item item = items[index];
    org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.VIRTUAL_KEY);
    if (accountsRing) {
      closeRing(false);
      // (user video 2026-10-27 17:14): the first account's id is 0 — it was taken for «Add account»; that is the item -1
      if (callback != null) callback.onBirdAccount(item.id == -1 ? -1 : item.accountId);
      return;
    }
    if (item.id == org.thunderdog.challegram.ui.Tgx101Bird.ACTION_ACCOUNTS && tdlib != null) {
      openAccounts();
      return;
    }
    closeRing(false);
    if (callback != null) callback.onBirdAction(item.id);
  }

  private void updateHighlight () {
    int best = -1;
    float d = (float) Math.hypot(fingerX - ringCx, fingerY - ringCy);
    // the drum: the finger past its first or last shown one turns it
    drumScroll = 0f;
    // (user 2026-12-09 «тяну палец к серой иконке — барабан должен прокручиваться, чтобы она стала активной»): the band is
    // wider, it turns sooner past the last bright one, faster the further the finger goes, and the finger on a faded one
    // turns it toward that one
    if (ringOpen && drumCount() > DRUM_VISIBLE && Math.abs(d - Screen.dp(drumR())) < Screen.dp(ITEM * 1.5f)) {
      float fa = (float) Math.toDegrees(Math.atan2(fingerY - ringCy, fingerX - ringCx));
      float rel = right ? 180f - fa : fa; // degrees from straight out; + is down on the screen
      if (rel < -180f) rel += 360f;
      if (rel > 180f) rel -= 360f;
      float edge = drumStep() * ((DRUM_VISIBLE - 1) / 2f + .3f);
      // (user video 2026-12-09 22:43 «тянусь к серой иконке, а барабан крутится в другую сторону»): a higher place on the
      // drum is a larger pos, so the finger below turns the offset back and above — forward
      if (rel > edge) drumScroll = -Math.min(2f, 1f + (rel - edge) / drumStep());
      else if (rel < -edge) drumScroll = Math.min(2f, 1f + (-rel - edge) / drumStep());
      for (int i = 0; i < items.length && drumScroll == 0f; i++) {
        if (!isDrum(i)) continue;
        float a = drumAlpha(i);
        if (a > 0f && a < .5f && Math.hypot(fingerX - itemX(i, 1f), fingerY - itemY(i, 1f)) < Screen.dp(ITEM * .8f)) {
          drumScroll = drumPos(i) > 0 ? 1f : -1f;
        }
      }
      if (drumScroll != 0f) postInvalidateOnAnimation();
    }
    // a folded mini app under the finger shows its ✕ further out; the finger on it closes that one
    if (highlighted >= 0 && isApp(highlighted) && items[highlighted].id >= org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP) {
      float cx = closeX(highlighted), cy = closeY(highlighted);
      boolean on = Math.hypot(fingerX - cx, fingerY - cy) < Screen.dp(20f);
      int was = closeTarget;
      closeTarget = on ? highlighted : -1;
      if (on) {
        if (was != closeTarget) { org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.CLOCK_TICK); invalidate(); }
        return;
      } else if (was >= 0) invalidate();
    } else if (closeTarget >= 0) {
      closeTarget = -1;
      invalidate();
    }
    if (d > Screen.dp(30f) || !ringByFinger) {
      float bestD = Float.MAX_VALUE;
      for (int i = 0; i < items.length; i++) {
        if (isDrum(i) && drumAlpha(i) < .5f) continue;
        float ix = itemX(i, 1f), iy = itemY(i, 1f);
        float di = (float) Math.hypot(fingerX - ix, fingerY - iy);
        if (di < bestD) { bestD = di; best = i; }
      }
      float limit = ringByFinger ? Screen.dp(RING_R * .8f) : Screen.dp(ITEM * .75f);
      if (bestD > limit) best = -1;
    }
    if (best != highlighted) {
      highlighted = best;
      if (best >= 0) org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.CLOCK_TICK);
      invalidate();
    }
  }

  // the ring

  private float angleOf (int i) {
    int n = accountsRing ? items.length : layoutCount();
    float from = 100f, to = 260f; // opens away from the edge
    if (n <= 1) return 180f;
    float spread = Math.min(160f, (accountsRing ? 60f : 40f) * (n - 1));
    from = 180f - spread / 2f; to = 180f + spread / 2f;
    float a = from + (to - from) * i / (n - 1);
    return right ? a : 180f - a;
  }

  // (user 2026-10-22 «7 кнопок, для удобства в два ряда — четыре и три»): more than five actions sit on two arcs — four on
  // the outer one, the rest on the inner one, each centred
  private static final float RING_R_OUTER = RING_R + ITEM + 10f;

  private boolean twoRowsFor (boolean accounts) {
    return !accounts && layoutCount() > 5;
  }

  private boolean twoRows () {
    return !accountsRing && layoutCount() > 5;
  }

  /** (mockup «Птичка: скрыть» А) the «×» of a new user's first ring stands under the ring along the edge, apart from the rest */
  private static final float HIDE_R = 110f;

  private boolean isHide (int i) {
    return !accountsRing && i < items.length && items[i].id == org.thunderdog.challegram.ui.Tgx101Bird.ACTION_HIDE;
  }

  /** the ring's own actions, without the «×» and «Досмотреть» */
  private int layoutCount () {
    int n = items.length;
    while (n > 0 && isApp(n - 1)) n--;
    if (n > 0 && items[n - 1].id == org.thunderdog.challegram.ui.Tgx101Bird.ACTION_HIDE) n--;
    return n;
  }

  /** «Досмотреть»: the eighth, straight out from the bird, beyond the rows (user 2026-11-27 22:14) */
  private final android.graphics.Rect frameSrc = new android.graphics.Rect();
  private final android.graphics.Path framePath = new android.graphics.Path();
  private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

  private boolean isResume (int i) {
    return !accountsRing && i < items.length && items[i].id == org.thunderdog.challegram.ui.Tgx101Bird.ACTION_RESUME_VIDEO;
  }

  private float radiusOf (int i) {
    if (isHide(i)) return HIDE_R;
    return twoRows() && i < 4 ? RING_R_OUTER : RING_R;
  }

  private float rowAngle (int k, int n, float step) {
    if (n <= 1) return right ? 180f : 0f;
    float spread = step * (n - 1);
    float a = 180f - spread / 2f + spread * k / (n - 1);
    return right ? a : 180f - a;
  }

  private float angleFor (int i) {
    if (isHide(i)) return right ? 250f : -70f;
    if (!twoRows()) return angleOf(i);
    return i < 4 ? rowAngle(i, 4, 30f) : rowAngle(i - 4, layoutCount() - 4, 40f);
  }

  private float drumAngle (int i) {
    float a = 180f - drumPos(i) * drumStep(); // the first one on top
    return right ? a : 180f - a;
  }

  private float itemX (int i, float open) {
    if (isDrum(i)) {
      double a = Math.toRadians(drumAngle(i));
      return ringCx + (float) Math.cos(a) * Screen.dp(drumR()) * open;
    }
    double a = Math.toRadians(angleFor(i));
    return ringCx + (float) Math.cos(a) * Screen.dp(radiusOf(i)) * open;
  }

  private float itemY (int i, float open) {
    if (isDrum(i)) {
      double a = Math.toRadians(drumAngle(i));
      return ringCy - (float) Math.sin(a) * Screen.dp(drumR()) * open;
    }
    double a = Math.toRadians(angleFor(i));
    return ringCy - (float) Math.sin(a) * Screen.dp(radiusOf(i)) * open;
  }

  private void openRing (boolean accounts, boolean byFinger) {
    if (!accounts && !ringOpen && callback != null) {
      Item[] fresh = callback.birdItems();
      if (fresh != null) setItems(fresh);
    }
    if (items.length == 0) return;
    accountsRing = accounts;
    ringByFinger = byFinger;
    float r = Screen.dp((twoRowsFor(accounts) ? RING_R_OUTER : RING_R) + ITEM / 2f + 6f);
    float cy = tabCy();
    ringCy = Math.max(r, Math.min(bottomRoom() - r, cy));
    ringCx = restCx(right);
    drumOffset = 0f;
    drumScroll = 0f;
    closeTarget = -1;
    if (!accounts && drumCount() > 0) {
      float rd = Screen.dp((twoRowsFor(false) ? RING_R_OUTER : RING_R) + ITEM + 10f + ITEM / 2f + 6f);
      float half = Math.min(rd, Screen.dp(ITEM * 1.5f + 14f) + (float) Math.sin(Math.toRadians(drumStep())) * Screen.dp(drumR()));
      ringCy = Math.max(half, Math.min(bottomRoom() - half, cy));
    }
    highlighted = -1;
    if (!ringOpen) {
      ringOpen = true;
      ringFrom = ring;
      ringAnimStart = SystemClock.uptimeMillis();
      UI.forceVibrate(this, false);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("bird: " + (accounts ? "accounts ring" : "ring") + " open");
    invalidate();
  }

  private void openAccounts () {
    java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> accounts = org.thunderdog.challegram.telegram.TdlibManager.instance().getActiveAccounts();
    int n = Math.min(accounts.size(), 4);
    Item[] next = new Item[n + 1];
    for (int i = 0; i < n; i++) {
      org.thunderdog.challegram.telegram.TdlibAccount account = accounts.get(i);
      Item item = new Item(i, 0, 0xffa695e7, account.getName(), account.id);
      AvatarReceiver avatar = new AvatarReceiver(this);
      avatar.requestAccount(tdlib, account.id, AvatarReceiver.Options.NONE);
      if (androidx.core.view.ViewCompat.isAttachedToWindow(this)) avatar.attach(); // View#isAttachedToWindow: Android 4.4+
      item.avatar = avatar;
      next[i] = item;
    }
    next[n] = new Item(-1, org.thunderdog.challegram.R.drawable.baseline_add_24, 0xff6b7f95, org.thunderdog.challegram.core.Lang.getString(org.thunderdog.challegram.R.string.AddAccount));
    savedItems = items;
    setItems(next);
    ringOpen = false;
    ring = 0f;
    openRing(true, false);
  }

  private @Nullable Item[] savedItems;

  private void closeRing (boolean now) {
    if (!ringOpen && ring == 0f) return;
    ringOpen = false;
    highlighted = -1;
    ringFrom = ring;
    ringAnimStart = SystemClock.uptimeMillis();
    if (now) ring = 0f;
    invalidate();
  }

  private void restoreItems () {
    if (savedItems != null) {
      for (Item item : items) if (item.avatar != null) item.avatar.destroy();
      setItems(savedItems);
      savedItems = null;
      accountsRing = false;
    }
  }

  // moving

  private void startMove () {
    moving = true;
    closeRing(false);
    liftX = fingerX; liftY = fingerY;
    liftOpening = true;
    liftAnimStart = SystemClock.uptimeMillis();
    UI.forceVibrate(this, true);
    org.thunderdog.challegram.Tgx101Diag.mark("bird: lifted to move");
    invalidate();
  }

  private void finishMove (float x, float y) {
    moving = false;
    liftX = x; liftY = y;
    right = x > getWidth() / 2f;
    float min = minCy(), max = maxCy();
    float cy = Math.max(min, Math.min(max, y));
    // in a split window only the side is kept: the height there is always the lowest, the full screen's stays as it was
    if (!splitWindow()) fromBottomDp = Math.max(1, Math.round((bottomRoom() - cy) / Screen.dp(1f)));
    Settings.instance().setTgx101BirdSpot(landscape(), (right ? 1 : -1) * (fromBottomDp + 1));
    readGeneration = ++placeGeneration;
    if (!Settings.instance().tgx101BirdMoveLearned()) Settings.instance().setTgx101BirdMoveLearned(true);
    liftOpening = false;
    liftAnimStart = SystemClock.uptimeMillis();
    org.thunderdog.challegram.Tgx101Diag.mark("bird: put " + (right ? "right" : "left") + ", " + fromBottomDp + " dp from the bottom");
    invalidate();
  }

  private void animatePress () {
    invalidate();
  }

  // drawing

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    getViewTreeObserver().addOnGlobalLayoutListener(tgx101KeyboardWatch);
    getViewTreeObserver().addOnPreDrawListener(rideWatch);
    for (Item item : items) if (item.avatar != null) item.avatar.attach();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    getViewTreeObserver().removeOnGlobalLayoutListener(tgx101KeyboardWatch);
    getViewTreeObserver().removeOnPreDrawListener(rideWatch);
    for (Item item : items) if (item.avatar != null) item.avatar.detach();
  }

  private static float decelerate (float x) {
    x = Math.max(0f, Math.min(1f, x));
    return 1f - (1f - x) * (1f - x) * (1f - x);
  }

  private boolean step () {
    long now = SystemClock.uptimeMillis();
    float dt = lastFrame == 0 ? 16f : Math.min(48f, now - lastFrame);
    lastFrame = now;
    boolean more = false;
    float k = 1f - (float) Math.exp(-dt / 45f);
    glide = 1f - (float) Math.exp(-dt / 70f);

    float pressTarget = 0f; // (user 2026-10-21 «свайпаю по птичке, и она активируется»): a touch alone shows nothing — only the hold
    press += (pressTarget - press) * k;
    if (Math.abs(pressTarget - press) > .005f) more = true; else press = pressTarget;

    // ring: 240 ms open, 170 ms close
    long dur = ringOpen ? 240 : 170;
    float t = Math.min(1f, (now - ringAnimStart) / (float) dur);
    float target = ringOpen ? 1f : 0f;
    ring = ringOpen ? ringFrom + (target - ringFrom) * decelerate(t) : ringFrom * (1f - decelerate(t));
    if (t < 1f) more = true;
    else {
      ring = target;
      if (!ringOpen) restoreItems();
    }
    if (tgx101DrumStep(dt)) more = true;
    for (int i = 0; i < highlight.length; i++) {
      float h = i == highlighted ? 1f : 0f;
      highlight[i] += (h - highlight[i]) * k * 1.4f;
      if (Math.abs(h - highlight[i]) > .005f) more = true; else highlight[i] = h;
    }

    if (liftAnimStart >= 0) {
      float lt = Math.min(1f, (now - liftAnimStart) / (liftOpening ? 180f : 260f));
      lift = liftOpening ? decelerate(lt) : 1f - decelerate(lt);
      if (lt < 1f) more = true; else liftAnimStart = -1;
    } else {
      lift = moving ? 1f : 0f;
    }

    boolean busy = moving || ringOpen || lift > 0f || ring > 0f;
    if (busy) lastTouch = now;
    // (user 2026-10-26 «подсвечивать её только при долгом удержании, во всех остальных случаях — прозрачная»)
    float shownTarget = busy ? 1f : IDLE_ALPHA;
    shown += (shownTarget - shown) * (1f - (float) Math.exp(-dt / (shownTarget > shown ? 40f : 220f)));
    if (Math.abs(shownTarget - shown) > .005f) more = true; else shown = shownTarget;
    // (user 2026-11-16 «показываем 1 минуту — потом она пропадает»): the hint stays a minute of being shown, then fades
    // and doesn't come back, as if the bird was moved
    if (!Settings.instance().tgx101BirdMoveLearned() && getVisibility() == VISIBLE) {
      long nowHint = SystemClock.uptimeMillis();
      if (hintShownSince == 0) {
        hintShownSince = nowHint;
        postInvalidateDelayed(HINT_MS + 50);
      } else if (nowHint - hintShownSince >= HINT_MS) {
        Settings.instance().setTgx101BirdMoveLearned(true);
      }
    }
    float hintTarget = Settings.instance().tgx101BirdMoveLearned() ? 0f : 1f;
    hint += (hintTarget - hint) * k * .5f;
    if (Math.abs(hintTarget - hint) > .005f) more = true; else hint = hintTarget;
    return more;
  }

  @Override
  protected void onDraw (Canvas c) {
    if (!active && flight >= 1f) return; // still drawn while she flies away
    if (readGeneration != placeGeneration && !moving) readPlace();
    boolean more = step();
    int width = getWidth();

    // dim
    if (ring > 0f) {
      fill.setColor(org.thunderdog.challegram.theme.Theme.isDark() ? ((int) (0x8c * ring) << 24) | 0x070b10 : ((int) (0x66 * ring) << 24) | 0x0b1520);
      c.drawRect(0, 0, width, getHeight(), fill);
    }

    // the ring
    if (ring > 0f) {
      for (int i = 0; i < items.length; i++) {
        float o = decelerate((ring - i * .06f) / .76f);
        if (o <= 0f) continue;
        Item item = items[i];
        float x = itemX(i, o), y = itemY(i, o);
        float scale = (.5f + .5f * o) * (1f + .22f * highlight[i]);
        float r = Screen.dp(ITEM / 2f) * scale;
        float da = isDrum(i) ? drumAlpha(i) : 1f;
        if (da <= 0f) continue;
        int alpha = (int) (255 * Math.min(1f, o * 1.4f) * da);
        if (highlight[i] > 0f) {
          fill.setColor(((int) (alpha * highlight[i]) << 24) | 0xffffff);
          c.drawCircle(x, y, r + Screen.dp(3f), fill);
        }
        if (item.siteLetter != null) {
          // a folded site: its icon on a light circle, or its first letter
          fill.setColor((alpha << 24) | 0xe6edf3);
          c.drawCircle(x, y, r, fill);
          if (item.siteIcon != null) {
            float s2 = r * 1.1f;
            rect.set(x - s2 / 2f, y - s2 / 2f, x + s2 / 2f, y + s2 / 2f);
            Paint bp = Paints.getBitmapPaint();
            int old = bp.getAlpha();
            bp.setAlpha(alpha);
            c.drawBitmap(item.siteIcon, null, rect, bp);
            bp.setAlpha(old);
          } else {
            textPaint.setTextSize(r * .8f);
            textPaint.setColor((alpha << 24) | 0x185fa5);
            float tw = textPaint.measureText(item.siteLetter);
            c.drawText(item.siteLetter, x - tw / 2f, y + r * .28f, textPaint);
            textPaint.setTextSize(Screen.dp(12f));
          }
        } else if (item.avatar != null) {
          int ar = (int) r;
          item.avatar.setBounds((int) x - ar, (int) y - ar, (int) x + ar, (int) y + ar);
          item.avatar.setPaintAlpha(alpha / 255f);
          if (item.avatar.needPlaceholder()) item.avatar.drawPlaceholder(c);
          item.avatar.draw(c);
          item.avatar.restorePaintAlpha();
        } else {
          fill.setColor((alpha << 24) | (item.color & 0xffffff));
          c.drawCircle(x, y, r, fill);
          if (isResume(i)) {
            // (user 2026-12-19 «превью видео… на кнопке»): the frame the video was left at, under a shade, the ring and ▶ over it
            android.graphics.Bitmap frame = org.thunderdog.challegram.mediaview.Tgx101VideoResume.lastFrame();
            if (frame != null && !frame.isRecycled()) {
              float side = Math.min(frame.getWidth(), frame.getHeight());
              frameSrc.set(Math.round((frame.getWidth() - side) / 2f), Math.round((frame.getHeight() - side) / 2f), Math.round((frame.getWidth() + side) / 2f), Math.round((frame.getHeight() + side) / 2f));
              rect.set(x - r, y - r, x + r, y + r);
              framePath.reset();
              framePath.addCircle(x, y, r, android.graphics.Path.Direction.CW);
              c.save();
              c.clipPath(framePath);
              framePaint.setAlpha(alpha);
              c.drawBitmap(frame, frameSrc, rect, framePaint);
              fill.setColor(((int) (alpha * .38f) << 24));
              c.drawCircle(x, y, r, fill);
              c.restore();
            }
            // (user 2026-12-09, icon «А»): play inside a ring of how much was watched
            org.thunderdog.challegram.mediaview.Tgx101VideoResume.Last last = org.thunderdog.challegram.mediaview.Tgx101VideoResume.last();
            float part = last != null && last.durationMs > 0 ? Math.max(.03f, Math.min(1f, last.positionMs / (float) last.durationMs)) : 0f;
            float rr = r - Screen.dp(4f);
            rect.set(x - rr, y - rr, x + rr, y + rr);
            ringPaint.setStrokeWidth(Screen.dp(2.5f));
            ringPaint.setColor(((int) (alpha * .3f) << 24) | 0xffffff);
            c.drawArc(rect, 0, 360, false, ringPaint);
            ringPaint.setColor((alpha << 24) | 0xffffff);
            c.drawArc(rect, -90, 360 * part, false, ringPaint);
          }
          if (item.icon != 0) {
            if (item.drawable == null) item.drawable = Drawables.get(getResources(), item.icon);
            Paint ip = Paints.getPorterDuffPaint(0xffffffff);
            int old = ip.getAlpha();
            ip.setAlpha(alpha);
            c.save();
            c.scale(scale, scale, x, y);
            Drawables.drawCentered(c, item.drawable, x, y, ip);
            c.restore();
            ip.setAlpha(old);
          }
        }
        if (i == highlighted && isApp(i) && items[i].id >= org.thunderdog.challegram.ui.Tgx101Bird.ACTION_MINIAPP && o > .5f) {
          // its ✕, further out on the same line: the finger slides onto it to close this one
          float cx = closeX(i), cy = closeY(i);
          boolean on = closeTarget == i;
          fill.setColor(((int) (alpha * (on ? 1f : .85f)) << 24) | (on ? 0xe53935 : 0x3a4756));
          c.drawCircle(cx, cy, Screen.dp(on ? 15f : 13f), fill);
          Paint ip = Paints.getPorterDuffPaint(0xffffffff);
          if (closeDrawable == null) closeDrawable = Drawables.get(getResources(), org.thunderdog.challegram.R.drawable.baseline_close_24);
          c.save();
          c.scale(.75f, .75f, cx, cy);
          Drawables.drawCentered(c, closeDrawable, cx, cy, ip);
          c.restore();
        }
        // the name over the one under the finger (all of them in the accounts ring)
        float labelAlpha = accountsRing ? o : highlight[i];
        if (labelAlpha > .02f && item.title != null) {
          boolean hl = highlight[i] > .5f;
          if (accountsRing) {
            // every name, beside its circle on the screen's side — over it they covered the next one (2026-10-21 test)
            drawSideLabel(c, item.title, right ? x - r - Screen.dp(8f) : x + r + Screen.dp(8f), y, labelAlpha * Math.min(1f, o), hl);
          } else if (i == highlighted) {
            labelTargetX = x; // the one floating name goes there (drawn after the ring)
            labelTargetY = y - r - Screen.dp(16f);
            labelTargetTitle = item.title;
            labelTargetAlpha = Math.min(1f, o);
          }
        }
      }
    }

    // TGx101 (user's video 2026-10-23 16:33 «анимацию переключения названия — приятнее глазу»): one name that glides from
    // circle to circle and changes its words softly — not a name fading out over one circle while another comes over the next
    if (!accountsRing && ring > 0f) {
      more |= tgx101StepLabel(c);
    } else {
      labelShown = 0f;
      labelInit = false;
    }
    labelTargetTitle = null;

    // the bird
    float cy = tabCy();
    if (!moving && lift == 0f && lastTargetCy >= 0 && Math.abs(cy - lastTargetCy) > Screen.dp(8f)) {
      org.thunderdog.challegram.Tgx101Diag.mark("bird: shifted by itself " + Math.round((cy - lastTargetCy) / Screen.dp(1f)) + " dp (room " + lastRoom + " → " + bottomRoom() + ", height " + getHeight() + ", top " + at[1] + ")");
    }
    lastTargetCy = cy;
    // another height on this screen: she glides there in sight; out of sight, in the hand or in a resized window — at once
    if (!moving && lift == 0f && lastDrawnCy >= 0 && lastHeight == getHeight() && flight < 1f && Math.abs(cy - lastDrawnCy) > 1f) {
      cy = lastDrawnCy + (cy - lastDrawnCy) * glide;
      more = true;
    }
    lastHeight = getHeight();
    lastDrawnCy = cy;
    lastRoom = bottomRoom();
    float bx = restCx(right), by = cy;
    if (lift > 0f) {
      bx = lerp(bx, liftX, lift);
      by = lerp(by, liftY, lift);
    }
    float size = Screen.dp(BIRD_SIZE) * (1f + .1f * lift);
    float k = size / 24f;
    matrix.setScale(k, k);
    matrix.postTranslate(bx - size / 2f, by - size / 2f);
    int alpha = (int) (255 * shown);
    // a path changed by transform is drawn anew by the processor and sent to the GPU again on Android 4–6: only when she moved
    boolean rescale = bx != scaledX || by != scaledY || size != scaledSize;
    if (rescale) {
      scaledX = bx;
      scaledY = by;
      scaledSize = size;
      birdPath.transform(matrix, birdScaled);
    }
    boolean dark = org.thunderdog.challegram.theme.Theme.isDark();
    int color = birdColor();
    birdPaint.setColor(color);
    birdPaint.setAlpha(alpha);
    if (Build.VERSION.SDK_INT >= 28 && shadowFor != alpha + (dark ? 1000 : 0)) {
      shadowFor = alpha + (dark ? 1000 : 0);
      birdPaint.setShadowLayer(Screen.dp(3f), 0, Screen.dp(2f), ((int) ((dark ? 0x66 : 0x38) * shown * shown)) << 24); // 2 dp, pales with the bird
    }
    c.drawPath(birdScaled, birdPaint);
    for (int i = 0; i < facets.length; i++) {
      if (facets[i] == null) continue;
      if (facetsScaled[i] == null) {
        facetsScaled[i] = new Path();
        facets[i].transform(matrix, facetsScaled[i]);
      } else if (rescale) {
        facets[i].transform(matrix, facetsScaled[i]);
      }
      facetPaint.setColor(me.vkryl.core.ColorUtils.fromToArgb(color, 0xffffffff, (1f - FACET_ALPHA[i]) * (dark ? .45f : .5f))); // lighter facets
      facetPaint.setAlpha(alpha);
      c.drawPath(facetsScaled[i], facetPaint);
    }

    // the mark of folded mini apps and sites (user 2026-12-09 «не нужно отображать иконку последней игры… просто как
    // уведомление», 2026-12-09 «3, красная точка»): a red dot on the top right corner of the letter in her beak
    if (org.thunderdog.challegram.ui.Tgx101MiniApps.count() > 0 && ring < 1f) {
      float ba = (1f - ring) * shown;
      float dx = bx - size / 2f + 23.1f * k, dy = by - size / 2f + 9.3f * k;
      fill.setColor(((int) (255 * ba) << 24) | (dark ? 0x17212b : 0xffffff));
      c.drawCircle(dx, dy, Screen.dp(4.5f), fill);
      fill.setColor(((int) (255 * ba) << 24) | 0xe24b4a);
      c.drawCircle(dx, dy, Screen.dp(3.2f), fill);
    }

    // the hint
    if (hint > 0.01f && !ringOpen) {
      String text = org.thunderdog.challegram.core.Lang.getString(org.thunderdog.challegram.R.string.Tgx101BirdMoveHint);
      textPaint.setTextSize(Screen.dp(13f));
      float tw = Math.min(width - Screen.dp(48f), textPaint.measureText(text));
      float hh = Screen.dp(34f);
      float bottom = bottomRoom() - Screen.dp(14f);
      rect.set(width / 2f - tw / 2f - Screen.dp(14f), bottom - hh, width / 2f + tw / 2f + Screen.dp(14f), bottom);
      fill.setColor(((int) (0xe6 * hint) << 24) | 0x2a3644);
      c.drawRoundRect(rect, hh / 2f, hh / 2f, fill);
      textPaint.setColor(((int) (255 * hint) << 24) | 0xdfe7f0);
      c.save();
      c.clipRect(rect);
      c.drawText(text, width / 2f - tw / 2f, rect.centerY() + Screen.dp(4.5f), textPaint);
      c.restore();
      textPaint.setTextSize(Screen.dp(12f));
    }

    if (more || pressed) {
      postInvalidateOnAnimation();
    } else {
      lastFrame = 0;
      long idleIn = lastTouch + IDLE_MS - SystemClock.uptimeMillis();
      if (shown > IDLE_ALPHA && idleIn > -1) postInvalidateDelayed(Math.max(16, idleIn + 1));
    }
  }

  /** a name ending at {@code edgeX} (right side) or starting there (left side) */
  private void drawSideLabel (Canvas c, String text, float edgeX, float cy, float alpha, boolean accent) {
    textPaint.setTextSize(Screen.dp(12f));
    float tw = Math.min(textPaint.measureText(text), getWidth() * .5f);
    float w = tw + Screen.dp(16f), h = Screen.dp(22f);
    float left = right ? edgeX - w : edgeX;
    rect.set(left, cy - h / 2f, left + w, cy + h / 2f);
    int a = (int) (255 * Math.max(0f, Math.min(1f, alpha)));
    fill.setColor((a << 24) | (accent ? 0x5eb0ef : 0x1d2733));
    c.drawRoundRect(rect, h / 2f, h / 2f, fill);
    textPaint.setColor((a << 24) | (accent ? 0x08131e : 0xe8edf3));
    c.save();
    c.clipRect(rect);
    c.drawText(text, rect.left + Screen.dp(8f), cy + Screen.dp(4f), textPaint);
    c.restore();
  }

  private void drawLabel (Canvas c, String text, float cx, float cy, float alpha, boolean accent) {
    textPaint.setTextSize(Screen.dp(12f));
    float tw = textPaint.measureText(text);
    float h = Screen.dp(22f);
    float left = Math.max(Screen.dp(6f), Math.min(getWidth() - Screen.dp(6f) - tw - Screen.dp(16f), cx - tw / 2f - Screen.dp(8f)));
    rect.set(left, cy - h / 2f, left + tw + Screen.dp(16f), cy + h / 2f);
    int a = (int) (255 * Math.max(0f, Math.min(1f, alpha)));
    fill.setColor((a << 24) | (accent ? 0x5eb0ef : 0x1d2733));
    c.drawRoundRect(rect, h / 2f, h / 2f, fill);
    textPaint.setColor((a << 24) | (accent ? 0x08131e : 0xe8edf3));
    c.drawText(text, rect.left + Screen.dp(8f), cy + Screen.dp(4f), textPaint);
  }

  private static float lerp (float a, float b, float f) {
    return a + (b - a) * f;
  }
}
