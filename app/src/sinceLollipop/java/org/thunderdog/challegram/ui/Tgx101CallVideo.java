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
package org.thunderdog.challegram.ui;

import android.Manifest;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.telegram.messenger.voip.VideoCapturerDevice;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.voip.Tgx101Video;
import org.webrtc.RendererCommon;
import org.webrtc.SurfaceViewRenderer;

/**
 * TGx101: call screen controls and video. One panel at the bottom (speaker, camera, microphone,
 * chat, end call) replaces Telegram X's controls while the call is outgoing or active; incoming
 * calls keep the original accept/decline swipe. The other person's video fills the screen, your
 * own is a rounded window above the panel with a switch-camera button in its corner.
 */
final class Tgx101CallVideo implements Tgx101Video.Listener {
  /** Actions of the call screen itself (CallController). */
  interface Host {
    boolean isMicMuted ();
    void toggleMicMuted ();
    boolean isSpeakerOn ();
    void toggleSpeaker ();
    void openChat ();
    void hangUp ();
    void showAudioOutput (); // TGx101: earpiece / headset / Bluetooth / loudspeaker picker
    /** Icon of the current audio route for the speaker button */
    int getAudioRouteIcon ();
    /** Sound goes to the loudspeaker, headphones or Bluetooth rather than the earpiece */
    boolean isAudioRouteActive ();
    /** @return whether the loudspeaker was turned on because of the video */
    boolean onVideoStarted ();
    void onVideoStopped ();
    /** the other person's video lies over the whole screen, or went */
    void onVideoOver (boolean over);
  }

  private static final int COLOR_ACCENT = 0xff3f8ae0, COLOR_END = 0xffe5484d, COLOR_BUTTON = 0x29ffffff;

  private final ViewController<?> controller;
  private final Host host;
  private final View[] hideWhenRemoteVideo;
  private final SurfaceViewRenderer remoteView;
  private final Tgx101TextureVideoView localView;
  private final FrameLayout localWrap;
  private ImageView flipButton;
  private boolean swapped;
  private final LinearLayout panel;
  private LinearLayout capsule;
  private GradientDrawable capsuleBackground;
  private final ImageView speakerButton, cameraButton, micButton;
  private final TextView qualityButton;
  private boolean videoWasOn, panelVisible, speakerForVideo;
  // TGx101: the new call screen (MagiX → Calls) — a capsule of icon buttons and a separate end-call button; otherwise the one-row panel
  private final boolean card = Settings.instance().useNewCallScreen();
  private static final int COLOR_CAPSULE_VIDEO = 0x8c0a0f15;
  // (user 2026-12-23) the capsule is see-through over the call's own ground; the colours are the call screen's
  private int cardActive = 0x52ffffff, capsuleColor = 0x17ffffff;
  private final java.util.List<ImageView> capsuleButtons = new java.util.ArrayList<>();

  void setColors (int ink, boolean light) {
    if (!card) return;
    cardActive = light ? ink & 0xffffff | 0x38000000 : 0x52ffffff;
    capsuleColor = light ? 0x57ffffff : 0x17ffffff;
    capsuleBackground.setStroke(Screen.dp(1f), light ? 0x38ffffff : 0x12ffffff);
    for (ImageView button : capsuleButtons) button.setColorFilter(ink);
    update();
  }

  // The loudspeaker turns on only after video has been showing for a moment, so a short video
  // signal in an audio call doesn't switch it
  private final Runnable speakerForVideoRunnable = this::applySpeakerForVideo;

  private void applySpeakerForVideo () {
    if (Tgx101Video.isCameraEnabled() || Tgx101Video.isRemoteVideoActive()) {
      speakerForVideo = host.onVideoStarted();
    }
  }
  private View[] originalControls = new View[0];

  Tgx101CallVideo (ViewController<?> controller, FrameLayout contentView, int index, Host host, View... hideWhenRemoteVideo) {
    this.controller = controller;
    this.host = host;
    this.hideWhenRemoteVideo = hideWhenRemoteVideo;

    remoteView = new SurfaceViewRenderer(controller.context());
    // (user 2026-12-07 20:19 «видео собеседника включилось не сразу»): the log had the stream's state and its frames, not the
    // moment the first one was drawn on screen
    final long tgx101CreatedAt = android.os.SystemClock.elapsedRealtime();
    remoteView.init(Tgx101Video.eglContext(), new org.webrtc.RendererCommon.RendererEvents() {
      private boolean logged;

      @Override
      public void onFirstFrameRendered () {
        if (logged) return;
        logged = true;
        org.thunderdog.challegram.Tgx101Diag.mark("video: first remote frame on screen, +" + (android.os.SystemClock.elapsedRealtime() - tgx101CreatedAt) + " ms after the call screen's video");
      }

      @Override
      public void onFrameResolutionChanged (int videoWidth, int videoHeight, int rotation) {
        org.thunderdog.challegram.Tgx101Diag.mark("video: remote frame size " + videoWidth + "x" + videoHeight + ", rotation " + rotation);
      }
    });
    remoteView.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
    // TGx101 (user 2026-10-07 «мигает периодически экран», logcat 14:40:17/34/52): with the hardware scaler the surface was
    // resized to every new incoming resolution (176x320 → 240x480 → 352x640 as the quality ramps up) and the screen blinked
    remoteView.setEnableHardwareScaler(false);
    remoteView.setVisibility(View.GONE);
    remoteView.setOnClickListener(v -> setChromeHidden(!chromeHidden)); // (user 2026-12-08, variant Б) a tap hides or shows everything
    contentView.addView(remoteView, index, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    // shading at the top and the bottom while the controls show over a video — the text and the buttons read on any picture
    topShade = shade(GradientDrawable.Orientation.TOP_BOTTOM);
    contentView.addView(topShade, index + 1, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.getStatusBarHeight() + Screen.dp(150f), Gravity.TOP));
    bottomShade = shade(GradientDrawable.Orientation.BOTTOM_TOP);
    contentView.addView(bottomShade, index + 2, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(220f), Gravity.BOTTOM));

    // Bottom panel
    panel = new LinearLayout(controller.context());
    if (card) {
      // Capsule with microphone, video, speaker (audio route) and chat, the red end-call button apart on the right
      panel.setOrientation(LinearLayout.HORIZONTAL);
      panel.setGravity(Gravity.CENTER_VERTICAL);
      panel.setVisibility(View.GONE);
      FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
      panelParams.leftMargin = panelParams.rightMargin = Screen.dp(14f);
      panelParams.bottomMargin = Screen.dp(26f);
      contentView.addView(panel, panelParams);
      capsule = new LinearLayout(controller.context());
      capsule.setOrientation(LinearLayout.HORIZONTAL);
      capsule.setGravity(Gravity.CENTER_VERTICAL);
      capsule.setPadding(Screen.dp(4f), Screen.dp(8f), Screen.dp(4f), Screen.dp(8f));
      capsuleBackground = new GradientDrawable();
      capsuleBackground.setCornerRadius(Screen.dp(40f));
      capsuleBackground.setColor(capsuleColor);
      capsuleBackground.setStroke(Screen.dp(1f), 0x0fffffff);
      capsule.setBackground(capsuleBackground);
      panel.addView(capsule, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      micButton = addCapsuleButton(R.drawable.baseline_mic_off_24, R.string.Tgx101CallMic, v -> {
        host.toggleMicMuted();
        update();
      });
      cameraButton = addCapsuleButton(R.drawable.baseline_videocam_24, R.string.Tgx101CallVideoButton, v -> toggleCamera());
      speakerButton = addCapsuleButton(R.drawable.baseline_volume_up_24, R.string.Tgx101CallSpeaker, v -> {
        host.toggleSpeaker();
        update();
      });
      if (org.thunderdog.challegram.tool.Tgx101Torch.isAvailable()) {
        // (user 2026-10-20 18:24) the flashlight during a call
        torchButton = addCapsuleButton(R.drawable.tgx101_flash_off_thin_24, R.string.Tgx101Torch, v -> toggleTorch());
      }
      addCapsuleButton(R.drawable.baseline_chat_bubble_24, R.string.Tgx101CallChat, v -> host.openChat());
      ImageView endButton = new ImageView(controller.context());
      endButton.setImageResource(R.drawable.baseline_call_end_24);
      endButton.setColorFilter(0xffffffff);
      endButton.setScaleType(ImageView.ScaleType.CENTER);
      endButton.setBackground(circle(COLOR_END));
      endButton.setContentDescription(org.thunderdog.challegram.core.Lang.getString(R.string.Tgx101CallEnd));
      endButton.setOnClickListener(v -> host.hangUp());
      addPressAnimation(endButton);
      LinearLayout.LayoutParams endParams = new LinearLayout.LayoutParams(Screen.dp(62f), Screen.dp(62f));
      endParams.leftMargin = Screen.dp(10f);
      panel.addView(endButton, endParams);
    } else {
    panel.setOrientation(LinearLayout.HORIZONTAL);
    panel.setGravity(Gravity.CENTER_VERTICAL);
    int padding = Screen.dp(10f);
    panel.setPadding(padding, padding, padding, padding);
    GradientDrawable panelBackground = new GradientDrawable();
    panelBackground.setCornerRadius(Screen.dp(40f));
    panelBackground.setColor(0x8c0a0f15);
    panel.setBackground(panelBackground);
    panel.setVisibility(View.GONE);
    FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    panelParams.leftMargin = panelParams.rightMargin = Screen.dp(16f);
    panelParams.bottomMargin = Screen.dp(28f);
    contentView.addView(panel, panelParams);
    speakerButton = addPanelButton(R.drawable.baseline_volume_up_24, v -> {
      host.toggleSpeaker();
      update();
    });
    cameraButton = addPanelButton(R.drawable.baseline_videocam_24, v -> toggleCamera());
    micButton = addPanelButton(R.drawable.baseline_mic_24, v -> {
      host.toggleMicMuted();
      update();
    });
    if (org.thunderdog.challegram.tool.Tgx101Torch.isAvailable()) {
      torchButton = addPanelButton(R.drawable.tgx101_flash_off_thin_24, v -> toggleTorch());
    }
    addPanelButton(R.drawable.baseline_chat_bubble_24, v -> host.openChat());
    ImageView endButton = addPanelButton(R.drawable.baseline_call_end_24, v -> host.hangUp());
    ((GradientDrawable) endButton.getBackground()).setColor(COLOR_END);
    }

    // Own camera: rounded window above the panel, switch camera in its corner
    localWrap = new FrameLayout(controller.context());
    localView = new Tgx101TextureVideoView(controller.context(), Tgx101Video.eglContext(), Screen.dp(14f));
    localView.setMirror(Tgx101Video.isFrontCamera());
    localWrap.addView(localView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    View border = new View(controller.context());
    GradientDrawable borderDrawable = new GradientDrawable();
    borderDrawable.setCornerRadius(Screen.dp(14f));
    borderDrawable.setStroke(Screen.dp(1.5f), 0x33ffffff);
    border.setBackground(borderDrawable);
    localWrap.addView(border, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    ImageView flip = flipButton = new ImageView(controller.context());
    flip.setImageResource(R.drawable.baseline_camera_front_24);
    flip.setColorFilter(0xffffffff);
    flip.setScaleType(ImageView.ScaleType.CENTER);
    flip.setBackground(circle(0x73000000));
    flip.setOnClickListener(v -> {
      Tgx101Video.switchCamera();
      localView.setMirror(Tgx101Video.isFrontCamera());
      touchChrome();
    });
    FrameLayout.LayoutParams flipParams = new FrameLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f), Gravity.LEFT | Gravity.TOP);
    flipParams.leftMargin = flipParams.topMargin = Screen.dp(6f);
    localWrap.addView(flip, flipParams);
    localWrap.setVisibility(View.GONE);
    // (user 2026-12-08 «переключение между собеседником по нажатию на миниэкран»): a tap on the small window puts the two
    // pictures the other way round — the own camera big, the other person small; a tap again — back
    localWrap.setOnClickListener(v -> setSwapped(!swapped, true));
    FrameLayout.LayoutParams localParams = new FrameLayout.LayoutParams(Screen.dp(104f), Screen.dp(140f), Gravity.RIGHT | Gravity.BOTTOM);
    localParams.rightMargin = Screen.dp(20f);
    localParams.bottomMargin = card ? Screen.dp(26f + 62f + 14f) : Screen.dp(28f + 68f + 14f); // above the panel
    contentView.addView(localWrap, localParams);

    // SD / HD, top right
    qualityButton = new TextView(controller.context());
    qualityButton.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular()); // TGx101: Manrope
    qualityButton.setTextColor(0xffffffff);
    qualityButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
    qualityButton.setTypeface(Typeface.DEFAULT_BOLD);
    qualityButton.setGravity(Gravity.CENTER);
    qualityButton.setPadding(Screen.dp(10f), Screen.dp(5f), Screen.dp(10f), Screen.dp(5f));
    GradientDrawable chip = new GradientDrawable();
    chip.setCornerRadius(Screen.dp(20f));
    chip.setColor(0x59000000);
    chip.setStroke(Screen.dp(1f), 0x59ffffff);
    qualityButton.setBackground(chip);
    qualityButton.setOnClickListener(v -> {
      Settings settings = Settings.instance();
      settings.setCallVideoQuality(settings.getCallVideoQuality() == Settings.CALL_VIDEO_HD ? Settings.CALL_VIDEO_SD : Settings.CALL_VIDEO_HD);
      VideoCapturerDevice.applyQuality(); // takes effect during the call
      update();
    });
    FrameLayout.LayoutParams qualityParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.TOP);
    qualityParams.topMargin = Screen.getStatusBarHeight() + Screen.dp(52f);
    qualityParams.rightMargin = Screen.dp(16f);
    contentView.addView(qualityButton, qualityParams);

    // Above the call controls layer, which covers the whole screen
    contentView.post(() -> {
      contentView.bringChildToFront(localWrap);
      contentView.bringChildToFront(qualityButton);
      contentView.bringChildToFront(panel);
    });

    Tgx101Video.remoteSink.setTarget(remoteView);
    Tgx101Video.localSink.setTarget(localView);
    Tgx101Video.addListener(this);
    update();
  }

  /** The original controls (bottom buttons, call controls layer) hidden while the panel is shown. */
  // TGx101 (user's Xiaomi screenshot 2026-10-14 21:15, three-button navigation): the panel sat on the system buttons —
  // its fixed gap from the bottom didn't count the navigation bar. It keeps that gap above the bar now (gestures: as before)
  private int bottomInset;

  void setBottomInset (int inset) {
    if (bottomInset == inset) return;
    bottomInset = inset;
    if (panel != null && panel.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
      ((ViewGroup.MarginLayoutParams) panel.getLayoutParams()).bottomMargin = Math.max(Screen.dp(card ? 26f : 28f), inset + Screen.dp(12f));
      panel.requestLayout();
    }
    if (localWrap != null && localWrap.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
      int above = card ? Screen.dp(62f + 14f) : Screen.dp(68f + 14f);
      ((ViewGroup.MarginLayoutParams) localWrap.getLayoutParams()).bottomMargin = Math.max(Screen.dp(card ? 26f : 28f), inset + Screen.dp(12f)) + above;
      localWrap.requestLayout();
    }
  }

  // TGx101 (user 2026-12-08, the reference's video call recorded 2026-12-07 20:19, «делай Б»): a tap on the other person's
  // video takes everything off it in one move — the top (name, time, bars, emoji, add people, SD/HD) goes up and melts,
  // the panel goes down and melts, the shading fades, the own window shrinks into the corner; a tap brings it all back
  // with a soft give. Left alone for 4 s, the controls go by themselves — only the first time («в первый раз через 4
  // секунды. Если я повторно нажимаю, то оно не будет прятаться, пока я сам не спрячу»)
  private View[] topViews = new View[0];
  private boolean[] topClickable = new boolean[0];
  private View topShade, bottomShade;
  private boolean chromeHidden;
  private float chromeFactor; // 0 shown … 1 hidden
  private android.animation.ValueAnimator chromeAnimator;
  private static final long CHROME_AUTO_HIDE = 4000;
  private final Runnable chromeAutoHide = () -> setChromeHidden(true);
  private boolean chromeWasHidden; // once hidden (by itself or by a tap), the controls never go by themselves again

  void setTopViews (View... views) {
    topViews = java.util.Arrays.copyOf(views, views.length + 1);
    topViews[views.length] = qualityButton;
    topClickable = new boolean[topViews.length];
  }

  private View shade (GradientDrawable.Orientation orientation) {
    View view = new View(controller.context());
    view.setBackground(new GradientDrawable(orientation, new int[] {0x73000000, 0x33000000, 0x00000000}));
    view.setVisibility(View.GONE);
    return view;
  }

  private boolean chromeCanHide () {
    return panelVisible && Tgx101Video.isRemoteVideoActive();
  }

  private void setChromeHidden (boolean hidden) {
    UI.removePendingRunnable(chromeAutoHide);
    if (hidden && !chromeCanHide()) hidden = false;
    if (!hidden && chromeCanHide() && !chromeWasHidden) UI.post(chromeAutoHide, CHROME_AUTO_HIDE);
    if (chromeHidden == hidden) return;
    chromeHidden = hidden;
    if (hidden) chromeWasHidden = true;
    org.thunderdog.challegram.Tgx101Diag.mark("call: controls " + (hidden ? "hidden" : "shown"));
    if (chromeAnimator != null) chromeAnimator.cancel();
    chromeAnimator = android.animation.ValueAnimator.ofFloat(chromeFactor, hidden ? 1f : 0f);
    chromeAnimator.setDuration(hidden ? 240 : 320);
    chromeAnimator.setInterpolator(hidden ? new android.view.animation.DecelerateInterpolator(1.5f) : new android.view.animation.OvershootInterpolator(.9f));
    chromeAnimator.addUpdateListener(a -> applyChrome((float) a.getAnimatedValue()));
    chromeAnimator.start();
  }

  /** Any use of the controls keeps them up for another 4 s (till the first hiding) */
  private void touchChrome () {
    if (!chromeHidden && chromeCanHide() && !chromeWasHidden) {
      UI.removePendingRunnable(chromeAutoHide);
      UI.post(chromeAutoHide, CHROME_AUTO_HIDE);
    }
  }

  private float chromeLift;

  /** How far the top views are lifted now (≤ 0); the call screen adds it wherever it places them itself. */
  float chromeLift () {
    return chromeLift;
  }

  private void applyChrome (float f) {
    chromeFactor = f;
    float visible = Math.max(0f, Math.min(1f, 1f - f));
    float lift = -Screen.dp(56f) * f;
    // user 2026-12-08 11:38 (vivo recording): the call screen places the timer and the emoji row by their translationY —
    // set outright here it threw them back: the timer under the emoji, the emoji up at the status bar. The lift is added on top
    float delta = lift - chromeLift;
    chromeLift = lift;
    for (int i = 0; i < topViews.length; i++) {
      View view = topViews[i];
      if (view == null) continue;
      view.setTranslationY(view.getTranslationY() + delta);
      view.setTransitionAlpha(visible);
    }
    boolean gone = f >= .5f;
    for (int i = 0; i < topViews.length; i++) {
      View view = topViews[i];
      if (view == null) continue;
      // hidden ones take no taps — a tap there brings everything back instead
      if (gone && view.isClickable()) { topClickable[i] = true; view.setClickable(false); }
      else if (!gone && topClickable[i]) { topClickable[i] = false; view.setClickable(true); }
    }
    int panelBottom = panel.getLayoutParams() instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) panel.getLayoutParams()).bottomMargin : 0;
    float down = (panel.getHeight() + panelBottom) * f;
    panel.setTranslationY(down);
    panel.setAlpha(visible);
    topShade.setAlpha(visible);
    bottomShade.setAlpha(visible);
    // the own window comes down to where the panel was and shrinks into the corner
    float scale = 1f - .3f * f;
    localWrap.setPivotX(localWrap.getWidth());
    localWrap.setPivotY(localWrap.getHeight());
    localWrap.setScaleX(scale);
    localWrap.setScaleY(scale);
    localWrap.setTranslationY((panel.getHeight() + Screen.dp(14f)) * f);
  }

  void setOriginalControls (View... views) {
    this.originalControls = views;
  }

  /** Panel for outgoing and active calls; incoming calls keep the accept/decline swipe. */
  void onCallStateChanged (TdApi.Call call) {
    int state = call.state.getConstructor();
    panelVisible = (state == TdApi.CallStatePending.CONSTRUCTOR && call.isOutgoing) ||
      state == TdApi.CallStateExchangingKeys.CONSTRUCTOR || state == TdApi.CallStateReady.CONSTRUCTOR;
    panel.setVisibility(panelVisible ? View.VISIBLE : View.GONE);
    for (View view : originalControls) {
      if (view != null) view.setVisibility(panelVisible ? View.GONE : View.VISIBLE);
    }
    update();
  }

  void updateControls () {
    update();
  }

  private ImageView torchButton;

  private void toggleTorch () {
    boolean on = org.thunderdog.challegram.tool.Tgx101Torch.toggle();
    if (torchButton != null) {
      torchButton.setImageResource(on ? R.drawable.baseline_flash_on_24 : R.drawable.tgx101_flash_off_thin_24);
      torchButton.setContentDescription(org.thunderdog.challegram.core.Lang.getString(on ? R.string.Tgx101TorchOff : R.string.Tgx101TorchOn));
    }
    update();
  }

  private ImageView addPanelButton (int icon, View.OnClickListener onClick) {
    ImageView button = new ImageView(controller.context());
    button.setImageResource(icon);
    button.setColorFilter(0xffffffff);
    button.setScaleType(ImageView.ScaleType.CENTER);
    button.setBackground(circle(COLOR_BUTTON));
    button.setOnClickListener(onClick);
    FrameLayout cell = new FrameLayout(controller.context());
    cell.addView(button, new FrameLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f), Gravity.CENTER));
    panel.addView(cell, new LinearLayout.LayoutParams(0, Screen.dp(48f), 1f));
    return button;
  }

  private ImageView addCapsuleButton (int icon, int label, View.OnClickListener onClick) {
    ImageView button = new ImageView(controller.context());
    button.setImageResource(icon);
    button.setColorFilter(0xffffffff);
    button.setScaleType(ImageView.ScaleType.CENTER);
    button.setBackground(circle(Color.TRANSPARENT));
    button.setContentDescription(org.thunderdog.challegram.core.Lang.getString(label));
    button.setOnClickListener(onClick);
    addPressAnimation(button);
    capsuleButtons.add(button);
    FrameLayout cell = new FrameLayout(controller.context());
    cell.addView(button, new FrameLayout.LayoutParams(Screen.dp(46f), Screen.dp(46f), Gravity.CENTER));
    capsule.addView(cell, new LinearLayout.LayoutParams(0, Screen.dp(46f), 1f));
    return button;
  }

  /** Light press feedback: the button shrinks a little under the finger and springs back */
  private static void addPressAnimation (View button) {
    button.setOnTouchListener((v, e) -> {
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_DOWN:
          v.animate().scaleX(.86f).scaleY(.86f).setDuration(90).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
          break;
        case android.view.MotionEvent.ACTION_UP:
        case android.view.MotionEvent.ACTION_CANCEL:
          v.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
          break;
      }
      return false; // the click still goes through
    });
  }

  private static GradientDrawable circle (int color) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setShape(GradientDrawable.OVAL);
    drawable.setColor(color);
    return drawable;
  }

  private void toggleCamera () {
    if (!Tgx101Video.isCallActive()) {
      UI.showToast(R.string.Tgx101VideoWaitCall, Toast.LENGTH_SHORT);
      return;
    }
    if (Tgx101Video.isCameraEnabled()) {
      Tgx101Video.setCameraEnabled(false);
      return;
    }
    if (Tgx101Video.hasCameraPermission()) {
      Tgx101Video.setCameraEnabled(true);
    } else {
      controller.context().requestCustomPermissions(new String[] {Manifest.permission.CAMERA}, (code, permissions, grantResults, grantCount) -> {
        if (grantCount == permissions.length) {
          Tgx101Video.setCameraEnabled(true);
        } else {
          UI.showToast(R.string.Tgx101VideoNoCamera, Toast.LENGTH_LONG);
        }
      });
    }
  }

  /** The big and the small picture change places; only while both the camera and the other person's video are on */
  private void setSwapped (boolean swap, boolean animated) {
    if (swap && !(Tgx101Video.isCameraEnabled() && Tgx101Video.isRemoteVideoActive())) swap = false;
    if (this.swapped == swap) return;
    final boolean to = swap;
    Runnable apply = () -> {
      this.swapped = to;
      boolean front = Tgx101Video.isFrontCamera();
      if (to) {
        Tgx101Video.remoteSink.setTarget(localView);
        Tgx101Video.localSink.setTarget(remoteView);
        localView.setMirror(false);
        remoteView.setMirror(front);
      } else {
        Tgx101Video.remoteSink.setTarget(remoteView);
        Tgx101Video.localSink.setTarget(localView);
        localView.setMirror(front);
        remoteView.setMirror(false);
      }
      flipButton.setVisibility(to ? View.GONE : View.VISIBLE); // the camera is switched where the own picture is
      org.thunderdog.challegram.Tgx101Diag.mark("call: pictures " + (to ? "swapped — the own camera big" : "back — the other person big"));
    };
    if (!animated) {
      apply.run();
      return;
    }
    touchChrome();
    // the small window dips and comes back with the other picture, a soft give at the end
    localWrap.animate().cancel();
    localWrap.animate().scaleX(.86f).scaleY(.86f).alpha(.4f).setDuration(110).setInterpolator(new android.view.animation.AccelerateInterpolator()).withEndAction(() -> {
      apply.run();
      float base = 1f - .3f * chromeFactor;
      localWrap.animate().scaleX(base).scaleY(base).alpha(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
    }).start();
  }

  private void update () {
    boolean camera = Tgx101Video.isCameraEnabled();
    boolean remote = Tgx101Video.isRemoteVideoActive();
    if (swapped && !(camera && remote)) setSwapped(false, false); // one of the pictures went: the other person's back big
    setKeepScreenOn(camera || remote);
    host.onVideoOver(remote);
    if ((camera || remote) && !videoWasOn) {
      UI.post(speakerForVideoRunnable, 1500); // loudspeaker, as in the official app
    } else if (!(camera || remote) && videoWasOn) {
      UI.removePendingRunnable(speakerForVideoRunnable);
      if (speakerForVideo) { // video ended: back to the earpiece if the video had turned the loudspeaker on
        speakerForVideo = false;
        host.onVideoStopped();
      }
    }
    videoWasOn = camera || remote;
    localWrap.setVisibility(camera ? View.VISIBLE : View.GONE);
    remoteView.setVisibility(remote ? View.VISIBLE : View.GONE);
    topShade.setVisibility(remote && panelVisible ? View.VISIBLE : View.GONE);
    bottomShade.setVisibility(remote && panelVisible ? View.VISIBLE : View.GONE);
    if (!chromeCanHide()) {
      if (chromeHidden) setChromeHidden(false); // the video went: everything comes back
      UI.removePendingRunnable(chromeAutoHide);
    } else if (!chromeHidden) {
      touchChrome(); // the video came, or a button was used — the timer starts again
    }
    for (View view : hideWhenRemoteVideo) {
      if (view != null) view.setAlpha(remote ? 0f : 1f);
    }
    if (torchButton != null) {
      // (user 2026-11-04) only with the camera on, not in a voice call; while it is still lit, the button stays to put it out
      ((View) torchButton.getParent()).setVisibility(camera || org.thunderdog.challegram.tool.Tgx101Torch.isOn() ? View.VISIBLE : View.GONE);
    }
    qualityButton.setVisibility(camera ? View.VISIBLE : View.GONE);
    qualityButton.setText(Settings.instance().getCallVideoQuality() == Settings.CALL_VIDEO_HD ? "HD" : "SD");
    boolean muted = host.isMicMuted();
    if (card) {
      // Active buttons: light translucent circle, white icon (never solid white)
      capsuleBackground.setColor(remote ? COLOR_CAPSULE_VIDEO : capsuleColor);
      ((GradientDrawable) cameraButton.getBackground()).setColor(camera ? cardActive : Color.TRANSPARENT);
      // The speaker shows where the sound goes: loudspeaker, wired headset or Bluetooth
      speakerButton.setImageResource(host.getAudioRouteIcon());
      ((GradientDrawable) speakerButton.getBackground()).setColor(host.isAudioRouteActive() ? cardActive : Color.TRANSPARENT);
      ((GradientDrawable) micButton.getBackground()).setColor(muted ? cardActive : Color.TRANSPARENT);
      return; // the microphone button always shows the crossed-out microphone; muted = highlighted
    }
    ((GradientDrawable) cameraButton.getBackground()).setColor(camera ? COLOR_ACCENT : COLOR_BUTTON);
    ((GradientDrawable) speakerButton.getBackground()).setColor(host.isSpeakerOn() ? COLOR_ACCENT : COLOR_BUTTON);
    ((GradientDrawable) micButton.getBackground()).setColor(muted ? 0xffffffff : COLOR_BUTTON);
    micButton.setColorFilter(muted ? 0xff0a0f15 : 0xffffffff);
  }

  @Override
  public void onLocalVideoChanged (boolean enabled) {
    update();
  }

  @Override
  public void onRemoteVideoChanged (boolean active) {
    update();
  }

  private void setKeepScreenOn (boolean keepOn) {
    Window window = controller.context().getWindow();
    if (keepOn) {
      window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    } else {
      window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
  }

  void destroy () {
    UI.removePendingRunnable(speakerForVideoRunnable);
    UI.removePendingRunnable(chromeAutoHide);
    if (chromeAnimator != null) chromeAnimator.cancel();
    // (review: «Message» → back to the call made a new call screen; the old one's destroy blanked its video and let the
    // screen sleep) — only what still belongs to this screen is let go
    boolean stillOurs = Tgx101Video.ownsRemote(remoteView) || Tgx101Video.ownsRemote(localView);
    if (stillOurs) setKeepScreenOn(false);
    Tgx101Video.removeListener(this);
    Tgx101Video.remoteSink.clearTarget(remoteView);
    Tgx101Video.remoteSink.clearTarget(localView);
    Tgx101Video.localSink.clearTarget(localView);
    Tgx101Video.localSink.clearTarget(remoteView);
    remoteView.release();
    localView.release();
  }
}
