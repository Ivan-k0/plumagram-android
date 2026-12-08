package org.thunderdog.challegram.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.service.TGCallService;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.voip.Tgx101GroupCall;
import org.thunderdog.challegram.widget.AvatarView;

/**
 * TGx101 (approved mockup «Групповой звонок», 8 · «Фоновый режим»; user 2026-10-19 «такая кнопка нужна»): while a call
 * (one-to-one or group) goes on and PlumaGram is in the background, a capsule floats over the other apps — the avatar of
 * who speaks with a green ring, and the microphone. A tap on the avatar brings the call back, a tap on the microphone (or
 * a double tap anywhere) turns it on / off; it can be dragged, and stays at the side it was let go at. Needs «Display
 * over other apps»; switched in the group call's ⋮ («Background mode») and in MagiX → Calls.
 */
public final class Tgx101CallBubble {
  private static @Nullable Tgx101CallBubble shown;
  private static int lastX = Integer.MIN_VALUE, lastY = Integer.MIN_VALUE;

  public static boolean canDrawOverlays (Context context) {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || android.provider.Settings.canDrawOverlays(context);
  }

  /** opens the system screen where «Display over other apps» is allowed for PlumaGram */
  public static void requestPermission (Context context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
    Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + context.getPackageName()));
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      context.startActivity(intent);
    } catch (Throwable ignored) { }
  }

  // The app's window came / went (BaseActivity onStart / onStop)

  // TGx101 (user 2026-12-08 «плавающее окно делаем чтобы было видео собеседника. и на рабочем столе как миниатюра от видео»):
  // while the other person's video is on and the call screen is not in sight — the app shows another screen, or the app is
  // gone (Home) — a small window with that video floats instead of the capsule: drag it to a side, a tap brings the call back,
  // its buttons turn the microphone and end the call. Without video it is the capsule, and only outside the app, as before.
  private static final int MODE_NONE = 0, MODE_PILL = 1, MODE_VIDEO = 2;
  private static boolean appVisible = true, callScreenShown;
  private static @Nullable Context appContext;

  public static void onAppHidden (Context context) {
    appContext = context.getApplicationContext();
    appVisible = false;
    sync();
  }

  public static void onAppShown () {
    appVisible = true;
    sync();
  }

  /** the one-to-one call screen came in sight (true) or went (false) */
  public static void onCallScreenShown (Context context, boolean visible) {
    appContext = context.getApplicationContext();
    if (callScreenShown == visible) return;
    callScreenShown = visible;
    UI.cancel(syncLater);
    if (visible) {
      sync();
    } else {
      // (vivo log 14:54:46: shown and gone 4 ms apart on the way back to the call) — a moment's wait, so a blur that is only
      // a step of the screen coming back doesn't flash the window
      UI.post(syncLater, 300);
    }
  }

  private static final Runnable syncLater = Tgx101CallBubble::sync;

  private static int wantedMode () {
    Context context = appContext;
    if (context == null || !canDrawOverlays(context) || !hasCall()) return MODE_NONE;
    TGCallService service = TGCallService.currentInstance();
    boolean oneToOne = service != null && service.tgx101ActiveCall() != null;
    boolean bubbleOutside = Settings.instance().tgx101CallBubble();
    // (user 2026-12-08 «на раб столе окна нет»: the capsule's switch was off on vivo and took the video window with it) —
    // the video window doesn't ask that switch
    if (oneToOne && Tgx101CallFloatVideo.isRemoteVideoActive() && !(appVisible && callScreenShown)) {
      return MODE_VIDEO;
    }
    return !appVisible && bubbleOutside ? MODE_PILL : MODE_NONE;
  }

  private static final Runnable watcher = new Runnable() {
    @Override
    public void run () {
      sync();
    }
  };

  static void sync () {
    UI.cancel(watcher);
    int mode = wantedMode();
    if (shown != null && shown.mode != mode) {
      org.thunderdog.challegram.Tgx101Diag.mark("call bubble: " + (shown.mode == MODE_VIDEO ? "video window" : "capsule") + " goes (app " + (appVisible ? "shown" : "hidden") + ", call screen " + callScreenShown + ")");
      shown.detach();
      shown = null;
    }
    if (shown == null && mode != MODE_NONE && appContext != null) {
      shown = new Tgx101CallBubble(appContext, mode);
      shown.attach();
    }
    if (hasCall()) {
      UI.post(watcher, 500); // the other person's video comes and goes; the call ends
    }
  }

  static boolean hasCall () { // also Tgx101SystemPip: no video window during a call
    TGCallService service = TGCallService.currentInstance();
    if (service != null && service.tgx101ActiveCall() != null) return true;
    Tgx101GroupCall group = Tgx101GroupCall.current();
    return group != null && group.getState() == Tgx101GroupCall.STATE_CONNECTED;
  }

  // The capsule

  private final Context context;
  private final int mode;
  private final WindowManager windowManager;
  private final WindowManager.LayoutParams params;
  private final View root; // the capsule or the video window
  private LinearLayout pill;
  private AvatarView avatar;
  private FrameLayout avatarWrap;
  private ImageView mic;
  private @Nullable View video;
  private final Runnable refresher = new Runnable() {
    @Override
    public void run () {
      if (shown != Tgx101CallBubble.this) return;
      if (!hasCall()) {
        sync();
        return;
      }
      refresh();
      UI.post(this, 400);
    }
  };
  private boolean speaking;
  private String avatarKey = "";

  @SuppressLint("ClickableViewAccessibility")
  private Tgx101CallBubble (Context context, int mode) {
    this.context = context;
    this.mode = mode;
    this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    if (mode == MODE_VIDEO) {
      root = buildVideoWindow();
      params = newParams();
      int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
      int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
      params.width = videoWidth;
      params.height = videoHeight;
      params.x = lastVideoX != Integer.MIN_VALUE ? lastVideoX : screenWidth - videoWidth - Screen.dp(12f);
      params.y = lastVideoY != Integer.MIN_VALUE ? lastVideoY : (int) (screenHeight * .14f);
      return;
    }

    pill = new LinearLayout(context);
    root = pill;
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER_VERTICAL);
    pill.setPadding(Screen.dp(4f), Screen.dp(4f), Screen.dp(8f), Screen.dp(4f));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(0xf01f2731);
    bg.setCornerRadius(Screen.dp(30f));
    pill.setBackground(bg);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) pill.setElevation(Screen.dp(8f));

    avatarWrap = new FrameLayout(context) {
      private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);

      {
        setWillNotDraw(false);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Screen.dp(2.5f));
        ring.setColor(0xff5fd08c);
      }

      @Override
      protected void dispatchDraw (Canvas c) {
        super.dispatchDraw(c);
        if (speaking) c.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - Screen.dp(1.25f), ring);
      }
    };
    avatar = new AvatarView(context);
    FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(Screen.dp(42f), Screen.dp(42f), Gravity.CENTER);
    avatarWrap.addView(avatar, ap);
    pill.addView(avatarWrap, new LinearLayout.LayoutParams(Screen.dp(50f), Screen.dp(50f)));

    mic = new ImageView(context);
    mic.setScaleType(ImageView.ScaleType.CENTER);
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(Screen.dp(34f), Screen.dp(34f));
    mp.leftMargin = Screen.dp(6f);
    pill.addView(mic, mp);

    params = newParams();
    int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
    int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
    params.x = lastX != Integer.MIN_VALUE ? lastX : screenWidth - Screen.dp(110f) - Screen.dp(12f);
    params.y = lastY != Integer.MIN_VALUE ? lastY : (int) (screenHeight * .32f);

    pill.setOnTouchListener(new View.OnTouchListener() {
      private float downRawX, downRawY;
      private int startX, startY;
      private boolean dragging;
      private long lastTapTime;
      private final int slop = ViewConfiguration.get(context).getScaledTouchSlop();

      @Override
      public boolean onTouch (View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downRawX = e.getRawX();
            downRawY = e.getRawY();
            startX = params.x;
            startY = params.y;
            dragging = false;
            // (user 2026-10-20 15:35 «доработать анимацию — появление, нажатие, раскрытие»): it gives under the finger
            pill.animate().scaleX(.9f).scaleY(.9f).setDuration(110).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            return true;
          case MotionEvent.ACTION_MOVE: {
            float dx = e.getRawX() - downRawX, dy = e.getRawY() - downRawY;
            if (!dragging && Math.hypot(dx, dy) > slop) {
              dragging = true;
              pill.animate().scaleX(1.06f).scaleY(1.06f).setDuration(140).start(); // lifted while it moves
            }
            if (dragging) {
              params.x = startX + (int) dx;
              params.y = startY + (int) dy;
              update();
            }
            return true;
          }
          case MotionEvent.ACTION_CANCEL:
            pill.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            return true;
          case MotionEvent.ACTION_UP:
            pill.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.4f)).start();
            if (dragging) {
              snapToSide();
              return true;
            }
            boolean onMic = e.getX() >= mic.getLeft() - Screen.dp(6f);
            long now = android.os.SystemClock.uptimeMillis();
            if (onMic || now - lastTapTime < 230) { // (2026-10-28) 230 ms as everywhere: real double taps lift 130–165 ms apart
              lastTapTime = 0;
              UI.cancel(openLater);
              toggleMic();
            } else {
              lastTapTime = now;
              UI.post(openLater, 230); // a second tap within 300 ms is the microphone (mockup: «двойное нажатие — микрофон»)
            }
            return true;
        }
        return false;
      }
    });
  }

  private final Runnable openLater = this::tgx101Open;

  private void tgx101Open () {
    // the opening: the capsule swells and melts while the call screen comes up
    root.animate().scaleX(1.25f).scaleY(1.25f).alpha(0f).setDuration(180).setInterpolator(new android.view.animation.AccelerateInterpolator()).start();
    openCall();
  }

  private void attach () {
    try {
      root.setScaleX(.4f);
      root.setScaleY(.4f);
      root.setAlpha(0f);
      windowManager.addView(root, params);
      // grows out of a point with a little spring
      root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(320).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
      org.thunderdog.challegram.Tgx101Diag.mark("call bubble: " + (mode == MODE_VIDEO ? "video window" : "capsule") + " shown (app " + (appVisible ? "shown" : "hidden") + ")");
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("call bubble: can't show — " + t);
      shown = null;
      releaseVideo();
      return;
    }
    refresh();
    UI.post(refresher, 400);
  }

  private void detach () {
    UI.cancel(refresher);
    UI.cancel(openLater);
    if (mode == MODE_VIDEO) {
      lastVideoX = params.x;
      lastVideoY = params.y;
      Tgx101CallFloatVideo.giveBack(video); // the frames go back to the call screen at once; the last one stays here
    } else {
      lastX = params.x;
      lastY = params.y;
    }
    if (ending) return; // already shrinking from the tap on «end»: one smooth motion, not restarted half-way
    shrinkAway();
  }

  private boolean ending;

  // TGx101 (user 2026-12-08 «когда я заканчиваю разговор через окошко анимация должна быть плавной. сейчас там прыгают
  // кнопки внутри»): shrinks and fades as one piece, the picture kept until the end, then leaves the screen
  private void shrinkAway () {
    root.animate().cancel();
    root.setPivotX(root.getWidth() / 2f);
    root.setPivotY(root.getHeight() / 2f);
    root.animate().scaleX(.6f).scaleY(.6f).alpha(0f).setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).withEndAction(() -> {
      // (vivo recording 15:13: right after the window was removed the two buttons flashed alone for two frames) —
      // the window is first emptied, drawn blank, and only then removed
      root.setVisibility(View.INVISIBLE);
      if (root instanceof ViewGroup) ((ViewGroup) root).removeAllViews();
      releaseVideo();
      UI.post(() -> {
        try {
          windowManager.removeView(root);
        } catch (Throwable ignored) { }
      }, 120);
    }).start();
  }

  private void releaseVideo () {
    if (video != null) {
      Tgx101CallFloatVideo.release(video);
      video = null;
    }
  }

  private void update () {
    try {
      windowManager.updateViewLayout(root, params);
    } catch (Throwable ignored) { }
  }

  private void snapToSide () {
    int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
    int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
    int width = root.getWidth();
    if (mode == MODE_VIDEO) { // not under the status bar or past the bottom
      int minY = Screen.getStatusBarHeight() + Screen.dp(8f), maxY = screenHeight - root.getHeight() - Screen.dp(56f);
      if (params.y < minY || params.y > maxY) {
        params.y = Math.max(minY, Math.min(maxY, params.y));
        update();
      }
    }
    int target = params.x + width / 2 < screenWidth / 2 ? Screen.dp(12f) : screenWidth - width - Screen.dp(12f);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(params.x, target);
    a.setDuration(200);
    a.setInterpolator(new android.view.animation.DecelerateInterpolator());
    a.addUpdateListener(an -> {
      params.x = (int) an.getAnimatedValue();
      update();
    });
    a.start();
  }

  private void refresh () {
    if (mode == MODE_VIDEO) {
      TGCallService service = TGCallService.currentInstance();
      boolean muted = service != null && service.tgx101IsMicMuted();
      mic.setImageResource(muted ? R.drawable.baseline_mic_off_24 : R.drawable.baseline_mic_24);
      ((GradientDrawable) mic.getBackground()).setColor(muted ? 0xffffffff : 0x8c000000);
      mic.setColorFilter(muted ? 0xff1f2a33 : 0xffffffff);
      return;
    }
    boolean muted;
    TGCallService service = TGCallService.currentInstance();
    TdApi.Call call = service != null ? service.tgx101ActiveCall() : null;
    if (call != null && service.tgx101Tdlib() != null) {
      Tdlib tdlib = service.tgx101Tdlib();
      setAvatarUser(tdlib, call.userId);
      muted = service.tgx101IsMicMuted();
      speaking = true;
    } else {
      Tgx101GroupCall group = Tgx101GroupCall.current();
      if (group == null) return;
      muted = group.isMuted();
      TdApi.GroupCallParticipant speaker = null;
      for (TdApi.GroupCallParticipant p : group.getParticipants()) {
        if (!p.isCurrentUser && group.isSpeaking(p)) {
          speaker = p;
          break;
        }
      }
      speaking = speaker != null;
      if (speaker != null) {
        setAvatarSender(group.tdlib, speaker.participantId);
      } else if (group.chatId != 0) {
        String key = "chat" + group.chatId;
        if (!key.equals(avatarKey)) {
          avatarKey = key;
          avatar.setChat(group.tdlib, group.tdlib.chat(group.chatId));
        }
      } else {
        TdApi.GroupCallParticipant me = group.me();
        if (me != null) setAvatarSender(group.tdlib, me.participantId);
      }
    }
    avatarWrap.invalidate();
    mic.setImageResource(muted ? R.drawable.baseline_mic_off_24 : R.drawable.baseline_mic_24);
    mic.setColorFilter(muted ? 0xffffffff : 0xff0d2a18);
    GradientDrawable micBg = new GradientDrawable();
    micBg.setShape(GradientDrawable.OVAL);
    micBg.setColor(muted ? 0xff3a4552 : 0xff5fd08c);
    mic.setBackground(micBg);
  }

  private void setAvatarUser (Tdlib tdlib, long userId) {
    String key = "user" + userId;
    if (!key.equals(avatarKey)) {
      avatarKey = key;
      avatar.setUser(tdlib, userId, false);
    }
  }

  private void setAvatarSender (Tdlib tdlib, TdApi.MessageSender sender) {
    String key = "sender" + org.thunderdog.challegram.data.TD.makeSenderKey(sender);
    if (!key.equals(avatarKey)) {
      avatarKey = key;
      avatar.setMessageSender(tdlib, sender);
    }
  }

  private void toggleMic () {
    TGCallService service = TGCallService.currentInstance();
    if (service != null && service.tgx101ActiveCall() != null) {
      service.tgx101ToggleMic();
    } else {
      Tgx101GroupCall group = Tgx101GroupCall.current();
      if (group != null) group.toggleMuted();
    }
    refresh();
  }

  private void openCall () {
    TGCallService service = TGCallService.currentInstance();
    Intent intent;
    if (service != null && service.tgx101ActiveCall() != null) {
      intent = Intents.valueOfCall();
    } else {
      intent = new Intent(context, MainActivity.class);
      intent.setAction(org.thunderdog.challegram.service.Tgx101GroupCallService.ACTION_OPEN);
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      context.startActivity(intent);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("call bubble: can't open the call — " + t);
    }
  }

  // The video window

  private static int lastVideoX = Integer.MIN_VALUE, lastVideoY = Integer.MIN_VALUE;
  private int videoWidth, videoHeight;

  private WindowManager.LayoutParams newParams () {
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.START;
    return p;
  }

  private ImageView roundButton (int icon, int color) {
    ImageView b = new ImageView(context);
    b.setScaleType(ImageView.ScaleType.CENTER);
    b.setImageResource(icon);
    b.setColorFilter(0xffffffff);
    GradientDrawable bg = new GradientDrawable();
    bg.setShape(GradientDrawable.OVAL);
    bg.setColor(color);
    b.setBackground(bg);
    return b;
  }

  @SuppressLint("ClickableViewAccessibility")
  private View buildVideoWindow () {
    float aspect = Tgx101CallFloatVideo.remoteAspect();
    boolean landscape = aspect > 1.05f;
    videoWidth = Screen.dp(landscape ? 184f : 120f);
    videoHeight = Screen.dp(landscape ? 112f : 180f);
    float radius = Screen.dp(16f);
    FrameLayout card = new FrameLayout(context);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(0xff10171d);
    bg.setCornerRadius(radius);
    card.setBackground(bg);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      card.setElevation(Screen.dp(8f));
      card.setClipToOutline(true);
    }
    video = Tgx101CallFloatVideo.create(context, radius);
    if (video != null) {
      card.addView(video, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }
    LinearLayout buttons = new LinearLayout(context);
    buttons.setOrientation(LinearLayout.HORIZONTAL);
    mic = roundButton(R.drawable.baseline_mic_24, 0x8c000000);
    mic.setOnClickListener(v -> toggleMic());
    ImageView end = roundButton(R.drawable.baseline_call_end_24, 0xffe5484d);
    end.setOnClickListener(v -> endCall());
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
    buttons.addView(mic, bp);
    LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
    ep.leftMargin = Screen.dp(10f);
    buttons.addView(end, ep);
    FrameLayout.LayoutParams rowParams = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    rowParams.bottomMargin = Screen.dp(8f);
    card.addView(buttons, rowParams);

    final int slop = ViewConfiguration.get(context).getScaledTouchSlop();
    card.setOnTouchListener(new View.OnTouchListener() {
      private float downRawX, downRawY;
      private int startX, startY;
      private boolean dragging;

      @Override
      public boolean onTouch (View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downRawX = e.getRawX();
            downRawY = e.getRawY();
            startX = params.x;
            startY = params.y;
            dragging = false;
            card.animate().scaleX(.95f).scaleY(.95f).setDuration(110).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            return true;
          case MotionEvent.ACTION_MOVE: {
            float dx = e.getRawX() - downRawX, dy = e.getRawY() - downRawY;
            if (!dragging && Math.hypot(dx, dy) > slop) {
              dragging = true;
              card.animate().scaleX(1.04f).scaleY(1.04f).setDuration(140).start();
            }
            if (dragging) {
              params.x = startX + (int) dx;
              params.y = startY + (int) dy;
              update();
            }
            return true;
          }
          case MotionEvent.ACTION_CANCEL:
            card.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
            return true;
          case MotionEvent.ACTION_UP:
            card.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
            if (dragging) {
              snapToSide();
            } else {
              tgx101Open(); // a tap: back to the call
            }
            return true;
        }
        return false;
      }
    });
    return card;
  }

  private void endCall () {
    TGCallService service = TGCallService.currentInstance();
    TdApi.Call call = service != null ? service.tgx101ActiveCall() : null;
    Tdlib tdlib = service != null ? service.tgx101Tdlib() : null;
    if (call != null && tdlib != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("call bubble: end from the video window");
      ending = true;
      root.setEnabled(false);
      shrinkAway(); // at the tap, not when the call service gets around to ending
      tdlib.context().calls().hangUp(tdlib, call.id);
    }
  }
}
