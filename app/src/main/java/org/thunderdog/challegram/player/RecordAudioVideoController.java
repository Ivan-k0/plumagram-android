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
 * File created on 10/12/2017
 */
package org.thunderdog.challegram.player;

import android.graphics.Canvas;
import android.os.Build;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.AnyThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.VoiceVideoButtonView;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGRecord;
import org.thunderdog.challegram.filegen.VideoGen;
import org.thunderdog.challegram.filegen.VideoGenerationInfo;
import org.thunderdog.challegram.helper.Recorder;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeChangeListener;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.camera.CameraControlButton;
import org.thunderdog.challegram.ui.camera.CameraController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.widget.CircleFrameLayout;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.SendButton;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.SimpleVideoPlayer;
import org.thunderdog.challegram.widget.VideoTimelineView;

import java.io.File;
import java.lang.ref.Reference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.FileUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.reference.ReferenceUtils;
import tgx.td.ChatId;
import tgx.td.Td;

public class RecordAudioVideoController implements
  Settings.VideoModePreferenceListener, FactorAnimator.Target,
  Recorder.Listener,
  CameraController.ReadyListener,
  RoundVideoRecorder.Delegate,
  TdlibFilesManager.SimpleListener,
  BaseActivity.ActivityListener,
  ThemeChangeListener {
  private static final int MAX_ROUND_DURATION_MS = 59500;

  private final BaseActivity context;

  private FrameLayoutFix rootLayout;
  private RecordBackgroundView videoBackgroundView;
  private ShadowView videoTopShadowView, videoBottomShadowView;
  private RecordButton recordBackground;
  // TGx101 (user 2026-11-21, mockups «Анимация записи голосового» → «Волна и стая»): water in the bar, birds round the button
  private final Tgx101RecordWave tgx101Wave = new Tgx101RecordWave();
  private Tgx101RecordBirds tgx101Birds;
  private float tgx101CloseFactor;
  private VoiceVideoButtonView voiceVideoButtonView;
  private RecordLockView lockView;
  private CameraControlButton switchCameraButton;
  private Tgx101RoundControls tgx101Controls; // TGx101 (user 2026-11-26): zoom and light of round videos
  private RecordControllerButton switchCameraButtonWrap;
  private RecordDisposableSwitchButton disposableSwitchButton;
  private RecordDurationView durationView;
  private FrameLayoutFix inputOverlayView;
  private TextView slideHintView;
  private TextView cancelView;
  private View cornerView;
  private CircleFrameLayout videoLayout;
  private View videoPlaceholderView;
  private RoundProgressView3 progressView;
  private SendButton sendButton;
  private ImageView deleteButton;
  private HapticMenuHelper sendHelper;
  private VideoTimelineView videoTimelineView;
  private SimpleVideoPlayer videoPreviewView;
  private VoiceWaveformView audioPreviewView;
  private ImageView muteIcon;

  private boolean preferVideoMode;

  public RecordAudioVideoController (BaseActivity context) {
    this.context = context;
    context.addActivityListener(this);

    this.preferVideoMode = Settings.instance().preferVideoMode();
    Settings.instance().addVideoPreferenceChangeListener(this);

    Recorder.instance();

    ThemeManager.instance().addThemeListener(this);
  }

  private Tdlib tdlib;

  public void setTdlib (Tdlib tdlib) {
    this.tdlib = tdlib;
  }

  // Theme

  @Override
  public boolean needsTempUpdates () {
    return Math.max(editFactor, recordFactor) > 0f;
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    updateColors();
  }

  private void updateColors () {
    if (rootLayout == null) {
      return;
    }

    tgx101UpdateOverlayBackground();
    this.slideHintView.setTextColor(Theme.textDecentColor());
    this.cancelView.setTextColor(Theme.getColor(ColorId.textNeutral));
    this.videoPlaceholderView.setBackgroundColor(Theme.fillingColor());
    this.deleteButton.setColorFilter(Theme.iconColor());
    this.videoBackgroundView.setBackgroundColor(Theme.getColor(ColorId.previewBackground));

    this.cornerView.invalidate();
    this.switchCameraButton.invalidate();
    this.switchCameraButtonWrap.invalidate();
    this.disposableSwitchButton.invalidate();
    this.videoTimelineView.invalidate();
    this.durationView.invalidate();
    this.lockView.invalidate();
    this.videoBottomShadowView.invalidate();
    this.videoTopShadowView.invalidate();
  }

  // Implementation

  public void onBackPressed () {
    if (recordMode == RECORD_MODE_VIDEO_EDIT) {
      ViewController<?> c = UI.getCurrentStackItem(context);
      if (c != null) {
        c.openAlert(R.string.DiscardVideoMessageTitle, R.string.DiscardVideoMessageDescription, Lang.getString(R.string.Discard), (dialog, which) -> closeVideoEditMode(null));
      }
    } else if (recordMode == RECORD_MODE_AUDIO_EDIT) {
      ViewController<?> c = UI.getCurrentStackItem(context);
      if (c != null) {
        c.openAlert(R.string.DiscardAudioMessageTitle, R.string.DiscardAudioMessageDescription, Lang.getString(R.string.Discard), (dialog, which) -> closeAudioEditMode(null));
      }
    } else {
      finishRecording(true);
    }
  }

  @Override
  public void onActivityPause () {
    videoPreviewView.setActivityPaused(true);
    if (isOpen() && !inRaiseMode) {
      finishRecording(true);
    }
  }

  @Override
  public void onActivityResume () {
    videoPreviewView.setActivityPaused(false);
  }

  @Override
  public void onActivityDestroy () {
    videoPreviewView.setActivityPaused(true);
    if (isOpen()) {
      if (recordMode == RECORD_MODE_VIDEO_EDIT) {
        closeVideoEditMode(null);
      } else if (recordMode == RECORD_MODE_AUDIO_EDIT) {
        closeAudioEditMode(null);
      } else {
        stopRecording(CLOSE_MODE_CANCEL, false);
      }
    }
  }

  @Override
  public void onActivityPermissionResult (int code, boolean granted) {

  }

  @Override
  public void onPreferVideoModeChanged (boolean preferVideoMode) {
    this.preferVideoMode = preferVideoMode;
  }

  // Layout

  public View prepareViews () {
    if (rootLayout == null) {
      this.rootLayout = new FrameLayoutFix(context) {
        @Override
        public boolean onInterceptTouchEvent (MotionEvent ev) {
          return Math.max(recordFactor, editFactor) == 0f;
        }

        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return Math.max(recordFactor, editFactor) != 0f && super.onTouchEvent(event);
        }
      };
      this.rootLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      this.videoBackgroundView = new RecordBackgroundView(context);
      this.videoBackgroundView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      this.rootLayout.addView(videoBackgroundView);

      this.tgx101Controls = new Tgx101RoundControls(context, new Tgx101RoundControls.Host() {
        @Override
        public boolean isFrontCamera () {
          return tgx101RoundFront;
        }

        @Override
        public org.thunderdog.challegram.ui.camera.legacy.CameraManagerLegacy camera () {
          return ownedCamera != null ? ownedCamera.getLegacyManager() : null;
        }

        @Override
        public void onControlsChanged () {
          updateLockY();
        }
      });
      this.rootLayout.addView(tgx101Controls.frontLight);

      this.inputOverlayView = new FrameLayoutFix(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return Views.isValid(this);
        }

        // TGx101: with no room under the field's line the voice's wave is drawn here, over the panel's bottom edge
        @Override
        protected void dispatchDraw (android.graphics.Canvas c) {
          tgx101Wave.draw(c, this, getWidth(), getHeight()); // behind the timer's hint and «Cancel»
          super.dispatchDraw(c);
        }
      };
      this.inputOverlayView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f), Gravity.BOTTOM));
      this.rootLayout.addView(inputOverlayView);

      this.slideHintView = new NoScrollTextView(context) {
        private int prevWidth;
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          super.onMeasure(widthMeasureSpec, heightMeasureSpec);
          int newWidth = getMeasuredWidth();
          if (prevWidth != newWidth) {
            prevWidth = newWidth;
            updateTranslations();
          }
        }
      };
      this.slideHintView.setText(Lang.getString(R.string.slideToCancel));
      this.slideHintView.setTypeface(Fonts.getRobotoRegular());
      this.slideHintView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      this.slideHintView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
      this.inputOverlayView.addView(slideHintView);

      this.cornerView = new View(context) {
        @Override
        protected void onDraw (Canvas c) {
          DrawAlgorithms.drawDirection(c, 0, getMeasuredHeight() / 2, Theme.textDecentColor(), Gravity.LEFT);
        }
      };
      this.cornerView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(12f), Screen.dp(16f), Gravity.CENTER));
      this.inputOverlayView.addView(cornerView);

      this.cancelView = new NoScrollTextView(context) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return Views.onTouchEvent(this, e) && super.onTouchEvent(e);
        }
      };
      this.cancelView.setGravity(Gravity.CENTER);
      this.cancelView.setText(Lang.uppercase(Lang.getString(R.string.Cancel)));
      this.cancelView.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      this.cancelView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      this.cancelView.setTypeface(Fonts.getRobotoMedium());
      this.cancelView.setAlpha(0f);
      this.cancelView.setOnClickListener(v -> {
        if (isReleased) {
          stopRecording(CLOSE_MODE_CANCEL, false);
        }
      });
      this.cancelView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
      this.inputOverlayView.addView(cancelView);

      this.videoTopShadowView = new ShadowView(context);
      this.videoTopShadowView.setSimpleTopShadow(true);
      this.videoTopShadowView.setLayoutParams(Views.newLayoutParams(videoTopShadowView, Gravity.BOTTOM));
      this.rootLayout.addView(videoTopShadowView);

      this.videoBottomShadowView = new ShadowView(context);
      this.videoBottomShadowView.setSimpleBottomTransparentShadow(true);
      this.videoBottomShadowView.setLayoutParams(Views.newLayoutParams(videoBottomShadowView, Gravity.BOTTOM));
      this.rootLayout.addView(videoBottomShadowView);

      // Duration
      this.durationView = new RecordDurationView(context);
      this.durationView.setTimerCallback(() -> {
        float progress = recordingVideo ? getRecordProgress() : 0f;
        progressView.setVisualProgress(MathUtils.clamp(progress));
        // TGx101: Telegram refuses video notes over 12 MB, so a round that gets that big is stopped like at 60 s
        if (progress >= 1f || (recordingVideo && roundBytesWritten >= MAX_VIDEO_NOTE_BYTES_TO_STOP)) {
          finishRecording(true);
        }
      });
      this.durationView.setLayoutParams(Views.newLayoutParams(durationView, Gravity.LEFT | Gravity.BOTTOM));
      // over the chat and the bar, under the timer, the lock and the round button (raised)
      this.tgx101Birds = new Tgx101RecordBirds(context);
      this.tgx101Birds.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      this.rootLayout.addView(tgx101Birds);
      this.rootLayout.addView(durationView);
      // the timer's place follows the hint and the arrow: counted again whenever any of them is laid out anew
      View.OnLayoutChangeListener tgx101Recount = (v, l, t, r, b, ol, ot, or, ob) -> {
        if (isOpen() && (l != ol || r != or || t != ot || b != ob)) updateTranslations();
      };
      this.durationView.addOnLayoutChangeListener(tgx101Recount);
      this.slideHintView.addOnLayoutChangeListener(tgx101Recount);
      this.cornerView.addOnLayoutChangeListener(tgx101Recount);

      this.recordBackground = new RecordButton(context);
      this.recordBackground.setOnClickListener(v -> {
        if (isOpen() && isReleased) {
          finishRecording(false);
        }
      });
      this.rootLayout.addView(recordBackground);

      this.switchCameraButton = new CameraControlButton(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return Views.isValid(this) && super.onTouchEvent(event);
        }
      };
      this.switchCameraButton.setCameraIconRes(Settings.instance().tgx101RoundStartsFront());
      /*this.switchCameraButton.setSpinCallback(new CameraControlButton.SpinCallback() {
        @Override
        public void onSpin (CameraControlButton v, float rotate, float scaleFactor) {
          float scale = 1f + .1f * scaleFactor;
          videoLayout.setRotationY(rotate);
          videoLayout.setScaleX(scale);
          videoLayout.setScaleY(scale);
        }
      });*/
      this.switchCameraButton.setIsSmall();
      this.switchCameraButtonWrap = new RecordControllerButton(context);
      this.switchCameraButtonWrap.init(null);
      this.switchCameraButtonWrap.setOnClickListener(v -> {
        if (ownedCamera != null) {
          ownedCamera.switchCamera();
        }
      });
      this.switchCameraButtonWrap.addView(switchCameraButton);
      this.rootLayout.addView(switchCameraButtonWrap);
      this.rootLayout.addView(tgx101Controls.lightButton);

      this.disposableSwitchButton = new RecordDisposableSwitchButton(context);
      this.disposableSwitchButton.init(null);
      this.disposableSwitchButton.setOnClickListener(v -> disposableSwitchButton.toggleActive(true));
      this.rootLayout.addView(disposableSwitchButton);

      this.lockView = new RecordLockView(context);
      Views.setSimpleStateListAnimator(lockView);
      rootLayout.addView(lockView);
      this.lockView.setOnClickListener(v -> {
        if (recordMode == RECORD_MODE_AUDIO_EDIT) {
          resumeRecordingImpl(RECORD_MODE_AUDIO);
        } else if (recordMode == RECORD_MODE_VIDEO_EDIT) {
          resumeRecordingImpl(RECORD_MODE_VIDEO);
        } else if (isReleased) {
          finishRecording(true);
        }
      });

      this.voiceVideoButtonView = new VoiceVideoButtonView(context) {
        @Override
        protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
          super.onLayout(changed, left, top, right, bottom);
          updateTranslations();
          updatePositions();
        }
      };
      this.voiceVideoButtonView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(50f), Screen.dp(49f), Gravity.RIGHT | Gravity.BOTTOM));
      ViewSupport.setHigherElevation(voiceVideoButtonView, recordBackground, true);
      rootLayout.addView(voiceVideoButtonView);

      this.videoLayout = new CircleFrameLayout(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return Views.isValid(this) && super.onTouchEvent(event);
        }

        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          final int width = MeasureSpec.getSize(widthMeasureSpec);
          final int height = MeasureSpec.getSize(heightMeasureSpec);

          final int size = Math.min(Math.min(width - Screen.dp(80), height - Screen.dp(80)), Screen.dp(640));
          final int sizeSpec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);

          super.onMeasure(sizeSpec, sizeSpec);
        }
      };
      this.videoLayout.setOnClickListener(v -> {
        if (recordMode == RECORD_MODE_VIDEO_EDIT) {
          videoPreviewView.toggleMuted();
        }
      });
      this.videoLayout.setTransparentOutline(false);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        this.videoLayout.setTranslationZ(Screen.dp(1.5f));
        this.videoLayout.setElevation(Screen.dp(1f));
      }
      this.videoLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL));
      this.rootLayout.addView(videoLayout);

      this.videoPlaceholderView = new View(context);
      this.videoPlaceholderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      this.videoLayout.addView(videoPlaceholderView);

      this.progressView = new RoundProgressView3(context) {
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          final int width = MeasureSpec.getSize(widthMeasureSpec);
          final int height = MeasureSpec.getSize(heightMeasureSpec);

          final int size = Math.min(Math.min(width - Screen.dp(80), height - Screen.dp(80)), Screen.dp(640)) + Screen.dp(RoundProgressView3.PADDING * 2 + 20);
          final int sizeSpec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);

          super.onMeasure(sizeSpec, sizeSpec);
        }
      };
      this.progressView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL));
      this.progressView.setDelegate(new RoundProgressView3.Delegate() {

        @Override
        public void onTrimSliderDown (RoundProgressView3 view, float start, float end, boolean isEnd) {
          videoTimelineView.performSliderDown(isEnd);
        }

        @Override
        public void onTrimSliderMove (RoundProgressView3 view, float start, float end, boolean isEnd) {
          videoTimelineView.performSliderMove(isEnd ? end : start, isEnd);
        }

        @Override
        public void onTrimSliderUp (RoundProgressView3 view, float start, float end, boolean isEnd) {
          videoTimelineView.performSliderUp(isEnd);
        }
      });
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        this.progressView.setTranslationZ(Screen.dp(2f));
        this.progressView.setElevation(Screen.dp(1.5f));
      }
      this.rootLayout.addView(progressView);
      this.rootLayout.addView(tgx101Controls.zoomBar);
      this.rootLayout.addView(tgx101Controls.drum);
      this.videoLayout.setOnTouchListener((v, e) -> tgx101Controls.onCircleTouch(e));

      this.deleteButton = new ImageView(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return editFactor > 0f && Views.isValid(this) && super.onTouchEvent(event);
        }
      };
      this.deleteButton.setScaleType(ImageView.ScaleType.CENTER);
      this.deleteButton.setImageResource(R.drawable.baseline_delete_24);
      Views.setClickable(deleteButton);
      this.deleteButton.setOnClickListener(v -> {
        if (recordMode == RECORD_MODE_VIDEO_EDIT) {
          closeVideoEditMode(null);
        } else if (recordMode == RECORD_MODE_AUDIO_EDIT) {
          // (user 2026-11-12: the confirmation asked before is not wanted with the bar of the reference) — at once, as before
          closeAudioEditMode(null);
        }
      });
      this.deleteButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
      this.inputOverlayView.addView(deleteButton);

      this.sendButton = new SendButton(context, R.drawable.deproko_baseline_send_24) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return editFactor > 0f && Views.isValid(this) && super.onTouchEvent(event);
        }
      };
      Views.setClickable(sendButton);
      this.sendButton.setOnClickListener(v -> {
        if (!targetController.showSlowModeRestriction(v, null)) {
          if (recordMode == RECORD_MODE_VIDEO_EDIT) {
            sendVideo(Td.newSendOptions());
          } else if (recordMode == RECORD_MODE_AUDIO_EDIT) {
            sendAudio(Td.newSendOptions());
          }
        }
      });
      this.sendButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(55f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
      this.inputOverlayView.addView(sendButton);

      this.videoTimelineView = new VideoTimelineView(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return editFactor > 0f && Views.isValid(this) && super.onTouchEvent(event);
        }
      };
      this.videoTimelineView.setDelegate(new VideoTimelineView.TimelineDelegate() {
        @Override
        public boolean canTrimTimeline (VideoTimelineView v) {
          return videoPreviewView != null && videoPreviewView.canTrimRegion();
        }

        @Override
        public void onTrimStartEnd (VideoTimelineView v, boolean isStarted) {
          videoPreviewView.setPlaying(!isStarted);
        }

        @Override
        public void onTimelineTrimChanged (VideoTimelineView v, double totalDuration, double startTimeSeconds, double endTimeSeconds) {
          videoPreviewView.setTrimRegion(totalDuration, startTimeSeconds, endTimeSeconds);
        }

        @Override
        public void onTimelineVisualTrimChanged (VideoTimelineView v, double totalDuration, double startTimeSeconds, double endTimeSeconds) {
          if (totalDuration == 0.0) {
            progressView.setTrimFactors(0f, 1f);
          } else {
            progressView.setTrimFactors((float) (startTimeSeconds / totalDuration), (float) (endTimeSeconds / totalDuration));
          }
        }

        @Override
        public void onSeekTo (VideoTimelineView v, float progress) {
          videoPreviewView.seekTo(progress);
        }
      });
      videoTimelineView.setPadding(Screen.dp(14f), Screen.dp(5f), Screen.dp(14f), Screen.dp(5f));
      FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
      params.leftMargin = params.rightMargin = Screen.dp(56f) - Screen.dp(14f);
      this.videoTimelineView.setLayoutParams(params);
      this.inputOverlayView.addView(videoTimelineView);

      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
      params.leftMargin = params.rightMargin = Screen.dp(56f);
      this.audioPreviewView = new VoiceWaveformView(context);
      this.audioPreviewView.setLayoutParams(params);
      // TGx101 (user 2026-11-12, mockup «Голосовое: прослушка и обрезка»): the scissors open the editor for cutting pieces out
      this.audioPreviewView.setCallback(edit -> {
        org.thunderdog.challegram.navigation.ViewController<?> c = context.navigation().getCurrentStackItem();
        if (c != null) {
          org.thunderdog.challegram.Tgx101Diag.mark("voice edit: editor opened");
          Tgx101VoiceCutSheet.show(c, edit, audioPreviewView::invalidate);
        }
      });
      this.inputOverlayView.addView(audioPreviewView);

      this.videoPreviewView = new SimpleVideoPlayer(context);
      this.videoPreviewView.setMuted(true);
      this.videoPreviewView.setPlaying(true);
      this.videoPreviewView.setLooping(true);
      this.videoPreviewView.setDelegate(new SimpleVideoPlayer.Delegate() {
        @Override
        public void onVideoRenderStateChanged (boolean hasFrame) {
          renderAnimator.setValue(hasFrame, hasFrame);
        }

        @Override
        public void onVideoMuteStateChanged (boolean isMuted) {
          muteAnimator.setValue(isMuted, editFactor > 0f);
        }
      });
      this.videoPreviewView.setAlpha(0f);
      this.videoPreviewView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      this.videoLayout.addView(videoPreviewView);

      this.muteIcon = new ImageView(context) {
        @Override
        protected void onDraw (Canvas c) {
          c.drawCircle(getMeasuredWidth() / 2, getMeasuredHeight() / 2, Screen.dp(12f), Paints.fillingPaint(0x40000000));
          super.onDraw(c);
        }
      };
      this.muteIcon.setScaleType(ImageView.ScaleType.CENTER);
      this.muteIcon.setImageResource(R.drawable.deproko_baseline_sound_muted_24);
      this.muteIcon.setColorFilter(0xffffffff);
      params = FrameLayoutFix.newParams(Screen.dp(12f) * 2 + Screen.dp(2f), Screen.dp(12f) * 2 + Screen.dp(2), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
      params.bottomMargin = Screen.dp(8f);
      this.muteIcon.setLayoutParams(params);
      this.videoLayout.addView(muteIcon);

      updateColors();

      setRecordFactor(0f);
    }
    return rootLayout;
  }

  private float getRecordProgress () {
    return startTime != 0 ? (float) ((double) (SystemClock.uptimeMillis() - startTime + lastDuration) / (double) MAX_ROUND_DURATION_MS) : 0f;
  }

  @Override
  public void onCameraCompletelyReady (CameraController camera) {
    if (recordMode == RECORD_MODE_VIDEO) {
      isCameraReady = true;
      tgx101Controls.reapply(); // zoom and light as they were (after a pause the camera is opened anew)
      checkActualRecording(CLOSE_MODE_CANCEL);
    }
  }

  // private int[] inputPos = new int[2];

  // TGx101 (user 2026-11-20 «область свайпа при удалении нужно продлить»): with «Wave and flock» the finger goes 110 dp
  // left to cancel; the standard look keeps Telegram X's 50 (user 2026-11-21 «на выбор… волну и стандарт»)
  private boolean tgx101WaveLook = true;

  private int tgx101SlidePx () {
    return Screen.dp(tgx101WaveLook ? 110f : 50f);
  }

  private void updateMiddle () {
    float actualX = Math.max(-tgx101SlidePx(), getActualTranslateX());
    float closeFactor = MathUtils.clamp(-actualX / (float) tgx101SlidePx());

    // TGx101 (user's screenshot 2026-10-05): a call stopped the recording into the preview without «release» —
    // «Slide left to cancel» stayed on top of the waveform; it goes with the preview too
    float slideAlpha = (1f - releaseFactor) * (1f - closeFactor) * (1f - this.editFactor);
    slideHintView.setAlpha(slideAlpha);
    cornerView.setAlpha(slideAlpha);

    float editFactor = this.editFactor * (1f - recordFactor);

    cancelView.setAlpha(releaseFactor * (1f - editFactor));

    float dy = inputOverlayView.getMeasuredHeight() / 2;
    float addDy = editFactor * dy;
    cancelView.setTranslationY(-dy * (1f - releaseFactor) + addDy);
    slideHintView.setTranslationY(dy * releaseFactor);
    cornerView.setTranslationY(dy * releaseFactor);

    float editDy = -dy + addDy;
    sendButton.setAlpha(this.editFactor);
    deleteButton.setAlpha(editFactor);
    deleteButton.setTranslationY(editDy);
    videoTimelineView.setAlpha(editFactor);
    videoTimelineView.setTranslationY(editDy);
    audioPreviewView.setAlpha(editFactor);
    audioPreviewView.setTranslationY(editDy);
  }

  private void updateTranslations () {
    float actualY = getActualTranslateY();
    int threshold = -Screen.dp(33f) * 2;
    if (!isReleased) {
      float collapseFactor = actualY <= threshold ? 1f : actualY / threshold;
      lockView.setCollapseFactor(collapseFactor);

      if (collapseFactor == 1f) {
        setReleased(true, true);
      }
    }
    float actualX = Math.max(-tgx101SlidePx(), getActualTranslateX());
    float closeFactor = MathUtils.clamp(-actualX / (float) tgx101SlidePx());

    // TGx101 (user 2026-10-08 12:42 «красная кнопка слишком близко к стрелке — подвинь „← Отмена“ ближе к центру»): in test
    // builds the hint with its arrow stands 36 dp further left
    float hintShift = 0f;
    if (true /* all T changes in the release (user 2026-10-08) */ && slideHintView.getMeasuredWidth() > 0 && recordBackground != null) {
      // the hint's right end stays 28 dp left of the red button, but never past the capsule's middle
      int[] hint = new int[2], btn = new int[2];
      slideHintView.getLocationOnScreen(hint);
      recordBackground.getLocationOnScreen(btn);
      float hintRight = hint[0] - slideHintView.getTranslationX() + slideHintView.getMeasuredWidth();
      float btnLeft = btn[0] - tgx101AppliedShift + recordBackground.getMeasuredWidth() * .5f - Screen.dp(40f); // where the button stands at rest
      hintShift = Math.min(0f, btnLeft - Screen.dp(16f) - hintRight /* 16:06 «слова со стрелкой слегка вправо» */);
      hintShift = Math.max(hintShift, -slideHintView.getLeft() + Screen.dp(96f) - (slideHintView.getMeasuredWidth() / 2f));
    }
    float cornerX = -slideHintView.getMeasuredWidth() / 2 + actualX + hintShift - cornerView.getMeasuredWidth();
    slideHintView.setTranslationX(actualX + hintShift);
    cornerView.setTranslationX(cornerX);
    updateMiddle();
    cornerX += cornerView.getLeft();

    // TGx101: air between the red dot and «‹». The finger's way left doesn't push the timer (2026-11-21: the way is 110 dp
    // now — the timer stays put)
    // (user 2026-12-07 «секунды не идут… через раз»): counted while the hint was not laid out yet the timer went past the
    // left edge and stayed there while the finger held still — it never goes off the bar now, and a re-layout counts again
    float durationX = Math.min(0, cornerX - (tgx101WaveLook ? actualX : 0f) - durationView.getMeasuredWidth() - Screen.dp(8f));
    durationView.setTranslationX(Math.max(durationX, -durationView.getLeft()));

    updateVideoY();
    updateDuration();

    inputOverlayView.setTranslationY(overallTranslation);
    videoTopShadowView.setTranslationY(overallTranslation - inputOverlayView.getMeasuredHeight());
    videoBottomShadowView.setTranslationY(overallTranslation + videoBottomShadowView.getMeasuredHeight());

    float y = overallTranslation + actualY;
    voiceVideoButtonView.setTranslationY(y);

    // TGx101 (user 2026-11-20 «кнопка должна двигаться вместе с пальцем при свайпе, а не стоять на месте»; 2026-11-21 «кнопка
    // статична… пусть едет»): the button stands still otherwise, but goes left with the finger (up it already went); a big
    // jump — the finger let go, the recording reset — is eased back over 220 ms. The lock and the camera keep their column
    tgx101FollowFinger(tgx101WaveLook ? actualX : 0f);
    voiceVideoButtonView.setTranslationX(tgx101ButtonShift);

    // Relative to voiceVideoButtonView

    float top = voiceVideoButtonView.getTop() + voiceVideoButtonView.getTranslationY();

    float cx = voiceVideoButtonView.getLeft() + voiceVideoButtonView.getTranslationX() + voiceVideoButtonView.getMeasuredWidth() / 2;
    float cy = top + voiceVideoButtonView.getMeasuredHeight() / 2;

    videoBackgroundView.setPivot((int) cx, (int) cy);

    recordBackground.setTranslationX(cx - recordBackground.getMeasuredWidth() / 2);
    recordBackground.setTranslationY(cy - recordBackground.getMeasuredHeight() / 2);
    tgx101AppliedShift = tgx101ButtonShift; // what the button's place on screen holds now

    // TGx101 «Волна и стая»: the birds circle by the button; sliding left reddens them and drains the bar's water
    tgx101CloseFactor = recordingVideo ? 0f : closeFactor;
    tgx101Birds.setActive(!recordingVideo && tgx101WaveLook);
    tgx101Birds.setCircle(cx, cy, Screen.dp(41f) * MathUtils.clamp(recordFactor));
    tgx101Birds.setCancel(tgx101CloseFactor);
    tgx101UpdateWave();

    float columnX = cx - tgx101ButtonShift;
    lockView.setTranslationX(columnX - lockView.getMeasuredWidth() / 2);
    switchCameraButtonWrap.setTranslationX(columnX - switchCameraButtonWrap.getMeasuredWidth() / 2f);
    tgx101Controls.lightButton.setTranslationX(columnX - tgx101Controls.lightButton.getMeasuredWidth() / 2f);
    disposableSwitchButton.setTranslationX(columnX - disposableSwitchButton.getMeasuredWidth() / 2f);
    updateLockY();

    if (closeFactor * recordFactor == 1f) {
      stopRecording(CLOSE_MODE_CANCEL, false);
    }
  }

  private float tgx101ButtonShift, tgx101ShiftTarget, tgx101AppliedShift;
  private android.animation.ValueAnimator tgx101ShiftAnimator;

  private void tgx101FollowFinger (float target) {
    if (tgx101ShiftTarget == target) return;
    tgx101ShiftTarget = target;
    if (tgx101ShiftAnimator != null) tgx101ShiftAnimator.cancel();
    if (Math.abs(target - tgx101ButtonShift) > Screen.dp(24f) && rootLayout != null && rootLayout.getParent() != null) {
      tgx101ShiftAnimator = android.animation.ValueAnimator.ofFloat(tgx101ButtonShift, target);
      tgx101ShiftAnimator.setDuration(220L);
      tgx101ShiftAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      tgx101ShiftAnimator.addUpdateListener(a -> {
        tgx101ButtonShift = (float) a.getAnimatedValue();
        updateTranslations();
      });
      tgx101ShiftAnimator.start();
    } else {
      tgx101ShiftAnimator = null;
      tgx101ButtonShift = target;
    }
  }

  private void tgx101ResetShift () {
    if (tgx101ShiftAnimator != null) {
      tgx101ShiftAnimator.cancel();
      tgx101ShiftAnimator = null;
    }
    tgx101ButtonShift = tgx101ShiftTarget = tgx101AppliedShift = 0f;
    if (voiceVideoButtonView != null) voiceVideoButtonView.setTranslationX(0f);
  }

  /** the bar's water shows while a voice note is being recorded, not a round video, not the preview */
  private void tgx101UpdateWave () {
    if (inputOverlayView == null) return;
    // (user 2026-11-26 «нашу волну во время записи кружка, но без птиц»): the bar's water for rounds too
    tgx101Wave.setState(inputOverlayView, !tgx101WaveLook ? 0f : MathUtils.clamp(recordFactor), tgx101CloseFactor);
  }

  private void updateButtons () {
    float editFactor = editAnimator.getValue() ? 1f : (recordAnimator.getValue() ? 1f : this.editFactor);
    float factor = Math.max(recordFactor, editFactor);
    float scale = .6f + .4f * factor;

    lockView.setScaleX(scale);
    lockView.setScaleY(scale);
    switchCameraButtonWrap.setScaleX(scale);
    switchCameraButtonWrap.setScaleY(scale);
    tgx101Controls.lightButton.setScaleX(scale);
    tgx101Controls.lightButton.setScaleY(scale);
    disposableSwitchButton.setScaleX(scale);
    disposableSwitchButton.setScaleY(scale);

    recordBackground.setExpand(recordFactor);
    tgx101UpdateWave();
  }

  private void updateVideoY () {
    float editFactor = recordMode != RECORD_MODE_NONE && editAnimator.getFloatValue() > 0f ? 1f : this.editFactor;

    final int bottom = inputOverlayView.getTop() + overallTranslation;
    final float y = bottom / 2f - videoLayout.getMeasuredHeight() / 2f + (bottom / 3f * (1f - Math.max(recordFactor, editFactor)));

    videoLayout.setTranslationY(y);
    progressView.setTranslationY(y - Screen.dp(RoundProgressView3.PADDING + 10));
    tgx101Controls.layoutUnder(y + videoLayout.getMeasuredHeight());
  }

  private void updateLockY () {
    float cy = voiceVideoButtonView.getTop() + voiceVideoButtonView.getTranslationY() + voiceVideoButtonView.getMeasuredHeight() / 2;
    float y = cy - lockView.getMeasuredHeight() - Screen.dp(11f) - Screen.dp(41f) + Screen.dp(RecordLockView.BUTTON_EXPANDED) * releaseFactor + Screen.dp(24f) * (1f - MathUtils.clamp(recordFactor));
    y -= Screen.dp(12) * editFactor;

    lockView.setTranslationY(y);
    y -= Screen.dp(5) + Screen.dp(50) * (recordingVideo ? lockView.getAlpha() : 1f);
    y += Screen.dp(24f) * (1f - MathUtils.clamp(recordFactor)) * (1f - releaseFactor);

    switchCameraButtonWrap.setTranslationY(y);
    if (recordMode == RECORD_MODE_VIDEO_EDIT) {
      y -= switchCameraButtonWrap.getMeasuredHeight() * switchCameraButtonWrap.getAlpha();
    } else {
      if (Views.isValid(switchCameraButtonWrap)) {
        y -= switchCameraButtonWrap.getMeasuredHeight();
      }
    }

    tgx101Controls.lightButton.setTranslationY(y);
    y -= tgx101Controls.lightButton.getMeasuredHeight() * tgx101Controls.lightButton.getAlpha();

    disposableSwitchButton.setTranslationY(y);
    if (Views.isValid(disposableSwitchButton)) {
      y -= disposableSwitchButton.getMeasuredHeight();
    }
  }

  private boolean isReleased;
  private static final int ANIMATOR_RELEASE = 2;
  private BoolAnimator releaseAnimator = new BoolAnimator(ANIMATOR_RELEASE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private float releaseFactor;

  private void setReleased (boolean isReleased, boolean animated) {
    if (this.isReleased != isReleased) {
      this.isReleased = isReleased;
      if (isReleased && animated) org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK); // TGx101: locked hands-free
      releaseAnimator.setValue(isReleased, animated);
    }
  }

  private void setReleaseFactor (float factor) {
    if (this.releaseFactor != factor) {
      this.releaseFactor = factor;
      voiceVideoButtonView.setSendFactor(factor);
      lockView.setSendFactor(factor);
      updateTranslations();
    }
  }

  public void updatePositions () {
    ViewController<?> c = UI.getCurrentStackItem(context);
    if (c instanceof MessagesController) {
      View view = ((MessagesController) c).getBottomWrap();
      // TGx101 (user 2026-10-05): our input row is taller than the 49dp recording bar — its lower part stayed visible
      // under the bar as a grey strip. The bar now has the row's height (without the bottom gap below it).
      // (user 2026-12-04 10:32 snapshots + «делай как в эталоне»): with the emoji panel open the wrap holds the panel too
      // (1299 px, the row ~196) — the white bar covered the whole panel, the timer and the hint hung in its middle. The
      // bar takes the row only, the panel stays seen under it as in the reference
      int panels = ((MessagesController) c).tgx101PanelsUnderInput();
      int rowHeight = view.getHeight() - view.getPaddingBottom() - panels;
      ViewGroup.LayoutParams lp = inputOverlayView.getLayoutParams();
      int want = Math.max(Screen.dp(49f), rowHeight);
      // TGx101 (user 2026-10-07 19:14, mockup «Запись-голосового» 1): with the floating field the bar is the same capsule —
      // side gaps and bubble corners — instead of a full-width strip over the bottom
      boolean floating = ((MessagesController) c).tgx101FloatingLook();
      // user 2026-12-06 08:56 «внутри поля есть ещё поле что рисует волну, смотри левую часть»: the bar stood 10 dp in
      // from the sides while the field's capsule stands 8 dp in — the field's edge showed around the wave on the left.
      // The bar now takes the field's own place
      int side = floating ? Math.max(0, Views.getLocationInWindow(view)[0] - Views.getLocationInWindow(rootLayout)[0]) : 0;
      if (tgx101OverlayFloating != floating || tgx101BarChat != c) {
        tgx101OverlayFloating = floating;
        tgx101BarChat = (MessagesController) c;
        tgx101UpdateOverlayBackground();
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) inputOverlayView.invalidateOutline(); // a quote above: square top
      // user 2026-10-08 10:3x «во время записи время слишком смещено влево поля ввода — смести правее»: inside the capsule
      ViewGroup.LayoutParams dlp = durationView != null ? durationView.getLayoutParams() : null;
      int durationLeft = floating ? Screen.dp(20f) : 0; // where it stood with the 10 dp bar
      if (dlp instanceof ViewGroup.MarginLayoutParams && ((ViewGroup.MarginLayoutParams) dlp).leftMargin != durationLeft) {
        ((ViewGroup.MarginLayoutParams) dlp).leftMargin = durationLeft;
        durationView.setLayoutParams(dlp);
      }
      // user 2026-10-08 16:06 «запись не помещается в окне ввода… отцентруй красный круг со стрелкой»: the button and the
      // timer were 49 dp high at the bottom while the bar is taller — the blue circle sat low and off the screen edge,
      // the red dot under the hint's line. Both now take the bar's height; the button stands over the capsule's mic.
      for (View v : new View[] {voiceVideoButtonView, durationView}) {
        ViewGroup.MarginLayoutParams vlp = v != null && v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams ? (ViewGroup.MarginLayoutParams) v.getLayoutParams() : null;
        int right = v == voiceVideoButtonView ? (floating ? Screen.dp(10f) : 0) : vlp != null ? vlp.rightMargin : 0;
        if (vlp != null && (vlp.height != want || vlp.rightMargin != right)) {
          vlp.height = want;
          vlp.rightMargin = right;
          v.setLayoutParams(vlp);
        }
      }
      if (lp != null && (lp.height != want || ((ViewGroup.MarginLayoutParams) lp).leftMargin != side)) {
        lp.height = want;
        ((ViewGroup.MarginLayoutParams) lp).leftMargin = ((ViewGroup.MarginLayoutParams) lp).rightMargin = side;
        inputOverlayView.setLayoutParams(lp);
      }
      // (user 2026-12-10 15:08 «голосовое наезжает на поле, на клавиатуру», journal: lp height 196 while the button stood
      // with top 1312 in a 2097 root — still 785 high from the 4-line field): a height set while the root was being laid
      // out (this runs from the button's onLayout) is dropped by Android, and the next call saw lp == want and did nothing.
      // The bar and the button stayed 785 high, their content centred in them — under the keyboard. A view whose real
      // height is not the wanted one is laid out again on the next frame, and the place is taken from the wanted height
      boolean stale = false;
      for (View v : new View[] {voiceVideoButtonView, durationView, inputOverlayView}) {
        if (v != null && v.getHeight() != want) stale = true;
      }
      if (stale && !tgx101RelayoutPosted) {
        tgx101RelayoutPosted = true;
        rootLayout.post(() -> {
          tgx101RelayoutPosted = false;
          for (View v : new View[] {voiceVideoButtonView, durationView, inputOverlayView}) {
            if (v != null) v.requestLayout();
          }
        });
      }
      int fieldY = Views.getLocationInWindow(view)[1];
      int rootY = Views.getLocationInWindow(rootLayout)[1];
      setOverallTranslation(fieldY - rootY - (rootLayout.getHeight() - want));
    }
  }

  private int overallTranslation;
  private boolean tgx101RelayoutPosted;
  private boolean tgx101OverlayFloating;
  private MessagesController tgx101BarChat;

  private void tgx101UpdateOverlayBackground () {
    if (inputOverlayView == null) return;
    if (tgx101OverlayFloating && tgx101BarChat != null && !tgx101BarChat.isDestroyed()) {
      // (user 2026-12-07 «цитата выезжает из поля не равномерно… во время записи поле ввода тоже должно быть прозрачным»):
      // the bar is drawn as the field itself — the same glass, density and corners, square on top under a quote
      inputOverlayView.setBackground(tgx101BarChat.tgx101RecordBarBackground(inputOverlayView));
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) inputOverlayView.setClipToOutline(true);
    } else if (tgx101OverlayFloating) {
      android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
      d.setCornerRadius(Screen.dp(18f));
      d.setColor(Theme.fillingColor());
      d.setStroke(Math.max(1, Screen.dp(.5f)), Theme.separatorColor());
      inputOverlayView.setBackground(d);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) inputOverlayView.setClipToOutline(true);
    } else {
      inputOverlayView.setBackgroundColor(Theme.fillingColor());
    }
  }

  /** (user 2026-12-10 «опять снизу появилась какая-то белая плашка… то появляется, то не появляется… черный ящик записывает?»):
   *  after a voice is let go, what lies over the bottom of the screen — the recording bar's own views (shown, alpha, place)
   *  and every layer over the field's band — at 0.06, 0.2, 0.4, 0.8 and 1.5 s. Only classes, numbers and colours */
  private void tgx101WatchRelease (String how) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || rootLayout == null) return;
    for (long at : new long[] {60, 200, 400, 800, 1500}) {
      UI.post(() -> {
        try {
          StringBuilder b = new StringBuilder("voice " + how + " +" + at + " ms: bar");
          for (View v : new View[] {rootLayout, inputOverlayView, recordBackground, voiceVideoButtonView, durationView, slideHintView, lockView, audioPreviewView}) {
            if (v == null) continue;
            int[] loc = Views.getLocationInWindow(v);
            b.append(" | ").append(v.getClass().getSimpleName()).append(v.getVisibility() == View.VISIBLE ? "" : v.getVisibility() == View.GONE ? " gone" : " hidden")
              .append(" a ").append(Math.round(v.getAlpha() * 100) / 100f).append(" at ").append(loc[1]).append("+").append(v.getHeight())
              .append(v.getTranslationY() != 0f ? " ty " + Math.round(v.getTranslationY()) : "");
            if (v.getBackground() instanceof android.graphics.drawable.ColorDrawable) b.append(" bg #").append(Integer.toHexString(((android.graphics.drawable.ColorDrawable) v.getBackground()).getColor()));
            else if (v.getBackground() != null) b.append(" bg ").append(v.getBackground().getClass().getSimpleName());
          }
          b.append(", recording ").append(currentRecording).append(", animating ").append(recordAnimator.isAnimating() + " " + recordAnimator.getFloatValue());
          org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
          View decor = context.getWindow().getDecorView();
          int h = decor.getHeight();
          org.thunderdog.challegram.Tgx101Diag.markLayersOver(decor, h - Screen.dp(260f), h, "voice " + how + " +" + at + " ms");
          View overlayRoot = rootLayout.getRootView();
          if (overlayRoot != decor) org.thunderdog.challegram.Tgx101Diag.markLayersOver(overlayRoot, overlayRoot.getHeight() - Screen.dp(260f), overlayRoot.getHeight(), "voice " + how + " +" + at + " ms (record window)");
        } catch (Throwable ignored) { }
      }, at);
    }
  }

  private void tgx101MarkBarPlace () {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    ViewController<?> c = UI.getCurrentStackItem(context);
    View field = c instanceof MessagesController ? ((MessagesController) c).getBottomWrap() : null;
    if (field == null || rootLayout == null) return;
    int[] f = Views.getLocationInWindow(field).clone(), r = Views.getLocationInWindow(rootLayout).clone(), b = Views.getLocationInWindow(voiceVideoButtonView).clone();
    org.thunderdog.challegram.Tgx101Diag.mark("voice bar place: field at " + f[1] + " h " + field.getHeight() + " pad " + field.getPaddingBottom() + " ty " + field.getTranslationY() + " panels " + ((MessagesController) c).tgx101PanelsUnderInput()
      + ", overlay root at " + r[1] + " h " + rootLayout.getHeight() + ", button top " + voiceVideoButtonView.getTop() + " h " + voiceVideoButtonView.getHeight() + " now at " + b[1] + ", bar wants " + (inputOverlayView != null ? inputOverlayView.getLayoutParams().height + " is " + inputOverlayView.getHeight() : "-") + ", translation " + overallTranslation);
    UI.post(() -> {
      int[] f2 = Views.getLocationInWindow(field).clone(), b2 = Views.getLocationInWindow(voiceVideoButtonView).clone();
      org.thunderdog.challegram.Tgx101Diag.mark("voice bar place +300 ms: field at " + f2[1] + " h " + field.getHeight() + " pad " + field.getPaddingBottom() + ", button at " + b2[1] + " h " + voiceVideoButtonView.getHeight() + ", bar h " + inputOverlayView.getHeight() + ", translation " + overallTranslation);
    }, 300);
  }

  private void setOverallTranslation (int translation) {
    if (this.overallTranslation != translation) {
      this.overallTranslation = translation;
      updateTranslations();
    }
  }

  private void resetViews () {
    lastDuration = 0;
    tgx101WaveLook = Settings.instance().tgx101VoiceAnim() != Settings.TGX101_VOICE_ANIM_STANDARD; // MagiX → «Voice recording animation»
    tgx101ResetShift();
    tgx101Birds.reset();
    tgx101Wave.reset();
    setTranslations(0f, 0f);
    switchCameraButton.setCameraIconRes(Settings.instance().tgx101RoundStartsFront());
    progressView.reset();
    durationView.reset();
    lockView.setCollapseFactor(0f);
    disposableSwitchButton.setActive(false, false);
    disposableSwitchButton.setVisibility(canSendSelfDestructMessages() ? View.VISIBLE : View.GONE);
    recordBackground.setVolume(0f, false);
    editAnimator.setValue(false, false);
    videoPreviewView.performDestroy();
    videoTimelineView.performDestroy();
    videoPreviewView.setMuted(true);
    videoPreviewView.setPlaying(true);
    sendButton.destroySlowModeCounterController();
    audioPreviewView.clearData();
    setReleased(false, false);
    resetState();
  }

  @Override
  public void onCameraSwitched (boolean isForward, boolean toFrontFace) {
    tgx101RoundFront = toFrontFace;
    tgx101Controls.onCameraSwitched();
    switchCameraButton.spinAround(isForward, toFrontFace);
  }

  private float translateX, translateY;

  private float getActualTranslateX () {
    return translateX * (1f - verticalFactor);
  }

  private float getActualTranslateY () {
    return translateY * verticalFactor * (1f - releaseFactor);
  }

  public boolean setTranslations (float x, float y) {
    float prevX = getActualTranslateX();
    float prevY = getActualTranslateY();

    this.translateX = x;
    this.translateY = y;

    if (prevX != getActualTranslateX() || prevY != getActualTranslateY()) {
      updateTranslations();
    }

    return !isReleased && isOpen();
  }

  private boolean applyVerticalDrag;

  public void setApplyVerticalDrag (boolean applyVerticalDrag) {
    if (this.applyVerticalDrag != applyVerticalDrag) {
      this.applyVerticalDrag = applyVerticalDrag;
      checkAxis();
    }
  }

  private boolean currentAxis;
  private static final int ANIMATOR_AXIS = 1;
  private BoolAnimator axisAnimator = new BoolAnimator(ANIMATOR_AXIS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private void checkAxis () {
    boolean axis = this.applyVerticalDrag;
    if (this.currentAxis != axis) {
      this.currentAxis = axis;
      axisAnimator.setValue(axis, Math.max(Math.abs(getActualTranslateX()), Math.abs(getActualTranslateY())) > 0);
    }
  }

  // Duration

  private long startTime;
  private long lastStartDuration;
  private long lastDuration;

  private void startTimers (long ms) {
    startTime = ms;
    lastStartDuration = SystemClock.uptimeMillis();
    durationView.start(startTime, lastDuration);
  }

  private void stopTimers () {
    lastDuration += SystemClock.uptimeMillis() - lastStartDuration;
    startTime = 0;
    durationView.stop();
  }

  // State

  public boolean isOpen () {
    return recordMode != RECORD_MODE_NONE || Math.max(recordFactor, editFactor) > 0f;
  }

  private final List<Runnable> actsOnceClosed = new ArrayList<>();

  public void runOnceClosed (Runnable act) {
    if (isOpen()) {
      actsOnceClosed.add(act);
    } else {
      act.run();
    }
  }

  private void checkClosed () {
    if (!isOpen() && !actsOnceClosed.isEmpty()) {
      // Posted: with animations off, a round video resumed from its preview closes and opens again
      UI.post(() -> {
        if (isOpen()) {
          return;
        }
        List<Runnable> acts = new ArrayList<>(actsOnceClosed);
        actsOnceClosed.clear();
        for (Runnable act : acts) {
          act.run();
        }
      });
    }
  }

  // Permissions check

  private boolean requestPermissions (boolean video, boolean allowRequest) {
    if (allowRequest) {
      if (video) {
        return context.permissions().requestRecordVideoPermissions(null);
      } else {
        return context.permissions().requestRecordAudioPermissions(null);
      }
    } else {
      if (video) {
        return context.permissions().canRecordVideo();
      } else {
        return context.permissions().canRecordAudio();
      }
    }
  }

  // Entry points

  public interface RecordStateListeners {
    void onRecordStateChanged (boolean isRecording);
  }

  private final List<Reference<RecordStateListeners>> recordListeners = new ArrayList<>();

  public void addRecordStateListener (RecordStateListeners listener) {
    ReferenceUtils.addReference(recordListeners, listener);
  }

  public void removeRecordStateListener (RecordStateListeners listener) {
    ReferenceUtils.removeReference(recordListeners, listener);
  }

  private void notifyRecordStateChanged (boolean isRecording) {
    context.navigation().getStack().setIsLocked(isRecording);

    if (isRecording) {
      UI.forceVibrate(voiceVideoButtonView, true, true);
      if (Settings.instance().getNewSetting(Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD)) {
        tdlib.context().player().setPauseReason(TGPlayerController.PAUSE_REASON_RECORD_AUDIO_VIDEO, true);
      }
    } else {
      // Clear unconditionally, in case the setting was switched off mid-recording
      tdlib.context().player().setPauseReason(TGPlayerController.PAUSE_REASON_RECORD_AUDIO_VIDEO, false);
    }
    ExternalAudioFocus.instance().setActive(ExternalAudioFocus.REASON_RECORD, isRecording);
    if (isRecording) tgx101WatchCalls(); // TGx101: an incoming phone call pauses the recording

    final int size = recordListeners.size();
    for (int i = size - 1; i >= 0; i--) {
      RecordStateListeners listener = recordListeners.get(i).get();
      if (listener != null) {
        listener.onRecordStateChanged(isRecording);
      } else {
        recordListeners.remove(i);
      }
    }
  }

  private static final int RECORD_MODE_NONE = 0;
  private static final int RECORD_MODE_AUDIO = 1;
  private static final int RECORD_MODE_VIDEO = 2;
  private static final int RECORD_MODE_VIDEO_EDIT = 3;
  private static final int RECORD_MODE_AUDIO_EDIT = 4;

  private static final long EXPAND_DURATION = 160l;
  private static final long COLLAPSE_DURATION = 140l;

  private static final int ANIMATOR_RECORDING = 0;
  private int recordMode;
  private final BoolAnimator recordAnimator = new BoolAnimator(ANIMATOR_RECORDING, this, AnimatorUtils.DECELERATE_INTERPOLATOR, EXPAND_DURATION);
  private boolean recordingVideo;

  private static final int ANIMATOR_EDIT = 4;
  private float editFactor;
  private final BoolAnimator editAnimator = new BoolAnimator(ANIMATOR_EDIT, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private static final int ANIMATOR_RENDER = 5;
  private float renderFactor;
  private final BoolAnimator renderAnimator = new BoolAnimator(ANIMATOR_RENDER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private static final int ANIMATOR_MUTE = 6;
  private float muteFactor = 1f;
  private final BoolAnimator muteAnimator = new BoolAnimator(ANIMATOR_MUTE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, true);

  private void updateMuteAlpha () {
    float factor = editFactor * (1f - recordFactor) * muteFactor;
    muteIcon.setAlpha(factor);
    float scale = .6f + .4f * factor;
    muteIcon.setScaleX(scale);
    muteIcon.setScaleY(scale);
  }

  // TGx101 (user 2026-10-05): a phone call during a voice recording — Android silences the mic for us and the
  // recording kept running «frozen» until swiped away. Like the official app, the call pauses it into the preview.
  private final Runnable tgx101CallWatch = new Runnable() {
    @Override
    public void run () {
      if (recordMode != RECORD_MODE_AUDIO && recordMode != RECORD_MODE_VIDEO) return;
      android.media.AudioManager am = (android.media.AudioManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.AUDIO_SERVICE);
      int mode = am != null ? am.getMode() : android.media.AudioManager.MODE_NORMAL;
      if (mode == android.media.AudioManager.MODE_RINGTONE || mode == android.media.AudioManager.MODE_IN_CALL || mode == android.media.AudioManager.MODE_IN_COMMUNICATION) {
        org.thunderdog.challegram.Tgx101Diag.mark("record: phone call (audio mode " + mode + ") — paused into the preview");
        finishRecording(true);
        return;
      }
      UI.post(this, 400);
    }
  };

  private void tgx101WatchCalls () {
    UI.removePendingRunnable(tgx101CallWatch);
    UI.post(tgx101CallWatch, 400);
  }

  private void setEditFactor (float factor) {
    if (this.editFactor != factor) {
      boolean wasOpen = isOpen();
      this.editFactor = factor;
      lockView.setEditFactor(factor);
      updateMainAlphas();
      updateButtons();
      updateMiddle();
      updateLockY();
      if (isOpen() != wasOpen) {
        context.notifyBackPressAvailabilityChanged();
      }
    }
  }

  private void setMuteFactor (float factor) {
    if (this.muteFactor != factor) {
      this.muteFactor = factor;
      updateMuteAlpha();
    }
  }

  private void setRenderFactor (float factor) {
    if (this.renderFactor != factor) {
      this.renderFactor = factor;
      videoPreviewView.setAlpha(factor);
    }
  }

  private static boolean isVideoMode (int mode) {
    return mode == RECORD_MODE_VIDEO || mode == RECORD_MODE_VIDEO_EDIT;
  }

  private static boolean isInRecording (int mode) {
    return mode != RECORD_MODE_NONE && mode != RECORD_MODE_VIDEO_EDIT && mode != RECORD_MODE_AUDIO_EDIT;
  }

  private void setRecordModeImpl (int mode) {
    this.recordMode = mode;
    context.notifyBackPressAvailabilityChanged();
    checkClosed();
  }

  private void setRecordMode (int mode, boolean animated) {
    boolean wasRecording = isInRecording(this.recordMode);
    boolean isRecording = isInRecording(mode);
    this.recordingVideo = isVideoMode(this.recordMode) || isVideoMode(mode);
    setRecordModeImpl(mode);
    if (mode == RECORD_MODE_VIDEO && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR2) RoundVideoRecorder.tgx101AmplitudeListener = this::tgx101OnRoundAmplitude; // the recorder is Android 4.3+
    if (targetController != null) {
      if (mode != RECORD_MODE_NONE) {
        targetController.tgx101SetRecordOverlay(true); // the chat's «scroll down» arrow away until the screen closes
        tgx101OverlayChat = targetController;
      }
      targetController.setChatAction(recordingVideo ? TdApi.ChatActionRecordingVideoNote.CONSTRUCTOR : TdApi.ChatActionRecordingVoiceNote.CONSTRUCTOR, mode != RECORD_MODE_NONE, false);
      targetController.hideBottomHint();
    }
    recordAnimator.setDuration(isRecording ? EXPAND_DURATION : COLLAPSE_DURATION);
    if (isRecording) {
      updatePositions();
      updateTranslations();
      tgx101MarkBarPlace(); // (user 2026-12-10 video: after the field shrank from 4 lines the bar stood ~120 px low, under the keyboard's strip)
      recordAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    } else {
      recordAnimator.setInterpolator(AnimatorUtils.ACCELERATE_INTERPOLATOR);
    }
    this.recordAnimator.setValue(isRecording, animated);
    if (isRecording) {
      voiceVideoButtonView.setInVideoMode(mode == RECORD_MODE_VIDEO, recordFactor > 0f);
    }

    videoTimelineView.setVisibility(mode == RECORD_MODE_VIDEO_EDIT ? View.VISIBLE : View.GONE);
    audioPreviewView.setVisibility(mode == RECORD_MODE_AUDIO_EDIT ? View.VISIBLE : View.GONE);

    if (wasRecording != isRecording) {
      notifyRecordStateChanged(isRecording);
      if (!isRecording) {
        onRecordBlur();
      }
    }
  }

  private CameraController ownedCamera;
  private boolean isCameraReady;
  private boolean inRaiseMode;

  private long targetChatId;
  private @Nullable TdApi.MessageTopic targetMessageTopicId;
  private MessagesController targetController;

  /** TGx101: a round from the camera menu — with that camera, at once hands-free (the finger is already up) */
  public boolean tgx101StartRoundWithCamera (View view, boolean front) {
    Settings.instance().tgx101SetRoundOneShotFront(front);
    boolean started = startRecording(view, false);
    if (started) {
      setReleased(true, true);
      // (user 2026-11-26 «почему пауза как капля?»): hands-free from the start, the capsule is the short round button
      // at once — it stayed stretched as while sliding up to the lock, its bottom under the send button
      lockView.setCollapseFactor(1f);
    } else {
      Settings.instance().tgx101SetRoundOneShotFront(null);
    }
    return started;
  }

  public boolean startRecording (View view, boolean inRaiseMode) {
    tgx101ConfirmPending = false; // TGx101: a question left from a recording that never reached its preview
    if (this.recordMode != RECORD_MODE_NONE) {
      return false;
    }

    if (tdlib.context().calls().promptActiveCall()) {
      return false;
    }

    final boolean needVideo = !inRaiseMode && preferVideoMode;
    if (requestPermissions(needVideo, !inRaiseMode)) {
      return false;
    }

    this.targetController = findMessagesController();
    if (targetController == null) {
      return false;
    }

    this.savedRoundDurationSeconds = 0;
    this.roundBytesWritten = 0;
    this.prevVideoPath = null;
    this.targetChatId = targetController.getChatId();
    this.targetMessageTopicId = targetController.getMessageTopicId();
    if (needVideo && !tdlib.chatSupportsRoundVideos(targetChatId)) {
      TdApi.User user = tdlib.chatUser(targetChatId);
      String name = user != null ? user.firstName : tdlib.chatTitle(targetChatId);
      UI.showToast(Lang.getString(R.string.SecretChatFeatureUnsupported, name), Toast.LENGTH_SHORT);
      return false;
    }

    CharSequence restrictionText = tdlib.getVoiceVideoRestrictionText(tdlib.chat(targetChatId), needVideo);
    if (restrictionText != null) {
      if (view != null) {
        context.tooltipManager().builder(view).controller(targetController).icon(R.drawable.baseline_warning_24).show(tdlib, restrictionText).hideDelayed();
      } else {
        UI.showToast(restrictionText, Toast.LENGTH_SHORT);
      }
      return false;
    }

    if (awaitingRoundResult()) {
      return false;
    }

    if (recordAnimator != null && recordAnimator.isAnimating()) {
      return false;
    }

    if (UI.getContext(context).isActivityBusyWithSomething()) {
      return false;
    }

    UI.getContext(context).closeAllMedia(true);

    if (needVideo) {
      if (ownedCamera != null) {
        throw new IllegalStateException();
      }
      isCameraReady = false;
      ownedCamera = context.takeCameraOwnership(new ViewController.CameraOpenOptions()
        .mode(CameraController.MODE_ROUND_VIDEO)
        .readyListener(this)
      );
      if (ownedCamera == null) {
        return false;
      }
      prepareVideoRecording();
    }

    if (sendHelper != null)
      sendHelper.detachFromView(sendButton);
    sendHelper = tdlib.ui()
      .createSimpleHapticMenu(targetController, targetChatId, () -> editFactor == 1f, null, null, null, (sendOptions, disableMarkdown) -> {
        if (recordMode == RECORD_MODE_AUDIO_EDIT) {
          sendAudio(sendOptions);
        } else {
          sendVideo(sendOptions);
        }
      }, null)
      .attachToView(sendButton);
    if (!inRaiseMode) {
      context.setScreenFlagEnabled(BaseActivity.SCREEN_FLAG_RECORDING, true);
    }
    context.setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_RECORDING, true);

    resetViews();
    this.inRaiseMode = inRaiseMode;
    setReleased(inRaiseMode, false);
    if (inRaiseMode) {
      lockView.setCollapseFactor(1f);
    }
    lockView.setMode(needVideo ? RecordLockView.MODE_VIDEO : RecordLockView.MODE_AUDIO);
    setRecordMode(needVideo ? RECORD_MODE_VIDEO : RECORD_MODE_AUDIO, !inRaiseMode);

    if (!needVideo) {
      // TGx101 (user 2026-11-11 «как только я нажал на кнопку, секунды и запись должны сразу идти»): a voice note starts
      // with the press, not when the panel's 160 ms opening ends (the camera still waits for it)
      onRecordFocus();
    }

    // checkActualRecording(CLOSE_MODE_CANCEL);

    return true;
  }

  private static final int CLOSE_MODE_CANCEL = 0;
  private static final int CLOSE_MODE_SEND = 1;
  private static final int CLOSE_MODE_PREVIEW = 2;
  private static final int CLOSE_MODE_PREVIEW_SCHEDULE = 3;

  private static final long MINIMUM_VIDEO_RECORDING_DURATION = 1000l;
  private static final long MINIMUM_AUDIO_RECORDING_DURATION = 500l;

  private boolean canSendRecording () {
    return totalDuration() >= (recordingVideo ? MINIMUM_VIDEO_RECORDING_DURATION : MINIMUM_AUDIO_RECORDING_DURATION);
  }

  private long totalDuration () {
    return (startTime != 0 ? SystemClock.uptimeMillis() - startTime : 0) + lastDuration;
  }

  public boolean finishRecording (boolean needPreview) {
    boolean forcePreview = tdlib.getSlowModeRestrictionText(targetChatId) != null;
    int closeMode = canSendRecording() ? (needPreview || forcePreview ? CLOSE_MODE_PREVIEW : (hasValidOutputTarget() && targetController.areScheduledOnly()) ? CLOSE_MODE_PREVIEW_SCHEDULE : CLOSE_MODE_SEND) : CLOSE_MODE_CANCEL;
    if (closeMode == CLOSE_MODE_SEND && hasValidOutputTarget() && Settings.instance().tgx101Confirm(Settings.CONFIRM_VOICE)) {
      // TGx101 «Подтверждение» (user 2026-11-13): the recording stops into its preview and the card asks — «Cancel»
      // leaves it there (listen, cut, delete), nothing is lost
      closeMode = CLOSE_MODE_PREVIEW;
      tgx101ConfirmPending = true;
      tgx101ConfirmSeconds = Math.max(1, totalDuration() / 1000);
      tgx101ConfirmVideo = recordingVideo;
    }
    boolean stopped = stopRecording(closeMode, true);
    if (!stopped) tgx101ConfirmPending = false; // nothing was stopped: no card for a later, unrelated preview
    return stopped;
  }

  private boolean tgx101ConfirmPending, tgx101ConfirmVideo;
  private long tgx101ConfirmSeconds;

  private void tgx101AskBeforeSending () {
    tgx101ConfirmPending = false;
    if (targetController == null || targetController.isDestroyed()) return;
    final boolean video = tgx101ConfirmVideo;
    org.thunderdog.challegram.ui.Tgx101SendConfirmSheet.ask(targetController, Settings.CONFIRM_VOICE, targetChatId,
      Lang.getString(video ? R.string.Tgx101ConfirmRoundTitle : R.string.Tgx101ConfirmVoiceTitle), null,
      org.thunderdog.challegram.tool.Strings.buildDuration(tgx101ConfirmSeconds), () -> {
        if (targetController != null && !targetController.showSlowModeRestriction(sendButton, null)) {
          if (recordMode == RECORD_MODE_VIDEO_EDIT) {
            sendVideo(Td.newSendOptions());
          } else if (recordMode == RECORD_MODE_AUDIO_EDIT) {
            sendAudio(Td.newSendOptions());
          }
        }
      }, null);
  }

  private boolean stopRecording (int closeMode, boolean showPrompt) {
    if (recordMode == RECORD_MODE_NONE || recordMode == RECORD_MODE_VIDEO_EDIT || recordMode == RECORD_MODE_AUDIO_EDIT) {
      return false;
    }

    if (closeMode == CLOSE_MODE_CANCEL) {
      org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.HEAVY); // TGx101: thrown away
      if (showPrompt) {
        Settings.instance().notifyRecordAudioVideoError();
      }
    }

    int mode = RECORD_MODE_NONE;

    boolean async = (closeMode == CLOSE_MODE_PREVIEW || closeMode == CLOSE_MODE_PREVIEW_SCHEDULE);
    if (async) {
      mode = recordingVideo ? RECORD_MODE_VIDEO_EDIT : RECORD_MODE_AUDIO_EDIT;
      editAnimator.setValue(true, true);
      // TGx101 (user 2026-11-13, photo: the paused voice with «lock + mic» standing on the right; log 12:34:04 «voice:
      // finger up — preview» + «activity paused»): stopped into the preview while still held (app left, call, slow
      // mode) the lock was never reached — its tall «slide up to lock» column stayed. The preview always gets the
      // small «continue» button a locked recording gets.
      if (!isReleased) {
        isReleased = true;
        releaseAnimator.setValue(true, true);
      }
      lockView.setCollapseFactor(1f);
      if (sendButton != null) {
        sendButton.getSlowModeCounterController(tdlib).setCurrentChat(targetChatId);
      }
    }

    if (recordingVideo && (closeMode == CLOSE_MODE_PREVIEW || closeMode == CLOSE_MODE_PREVIEW_SCHEDULE)) {
      if (ownedCamera != null) {
        ownedCamera.getLegacyManager().setNoPreviewBlur(true);
      } else {
        Log.w(Log.TAG_ROUND, "ownedCamera.setNoPreviewBlur() failed: null");
      }
    }
    setRecordMode(mode, true);
    if (recordingVideo) {
      destroyVideoRecording(closeMode == CLOSE_MODE_CANCEL);
    }
    checkActualRecording(closeMode);

    return true;
  }

  // Backend

  private boolean isVideoRecordingReady () {
    return ownedCamera != null && isCameraReady && isRoundVideoFileReady();
  }

  private boolean isAudioRecordingReady () {
    return !Recorder.instance().isRecording();
  }

  private boolean hasValidOutputTarget () {
    return targetController != null && !targetController.isDestroyed() && targetController.compareChat(targetChatId, targetMessageTopicId) && targetChatId != 0 && tdlib != null;
  }

  private void checkActualRecording (int closeMode) {
    boolean isRecording = this.recordMode != RECORD_MODE_NONE && this.recordMode != RECORD_MODE_VIDEO_EDIT && this.recordMode != RECORD_MODE_AUDIO_EDIT && gotFocus;
    boolean actuallyRecording = this.currentRecording != RECORD_MODE_NONE;
    if (!actuallyRecording && isRecording) {
      switch (recordMode) {
        case RECORD_MODE_AUDIO:
          isRecording = isAudioRecordingReady();
          break;
        case RECORD_MODE_VIDEO:
          isRecording = isVideoRecordingReady();
          break;
      }
    }
    if (actuallyRecording != isRecording) {
      if (isRecording) {
        startRecordingImpl(this.recordMode);
      } else {
        stopRecordingImpl(hasValidOutputTarget() ? closeMode : CLOSE_MODE_CANCEL);
      }
    }
  }

  private boolean awaitingRoundResult () {
    return roundCloseMode != CLOSE_MODE_CANCEL;
  }

  private boolean awaitingVoiceResult () {
    return voiceCloseMode != CLOSE_MODE_CANCEL;
  }

  private Throwable releasedTrace;
  private boolean cleanupVideoPending;

  private void cleanupVideoRecording () {
    if (recordingVideo && Math.max(recordFactor, editFactor) * (1f - renderFactor) == 0f && ownedCamera != null && !awaitingRoundResult()) {
      if (recordingRoundVideo) {
        cleanupVideoPending = true;
        return;
      }
      ownedCamera.onCleanAfterHide();
      ownedCamera.releaseCameraLayout();

      if (Settings.instance().tgx101RoundRememberCamera()) {
        Settings.instance().tgx101SetRoundLastFront(ownedCamera.getManager().preferFrontFacingCamera()); // the camera it ended with
      }
      setupCamera(false);
      context.releaseCameraOwnership();
      releasedTrace = Log.generateException();
      ownedCamera = null;

      resetRoundState();
    }
  }

  // Raise to Speak

  public boolean enterRaiseRecordMode () {
    return startRecording(null, true);
  }

  public boolean leaveRaiseRecordMode () {
    return finishRecording(true);
  }

  // Animations

  private float recordFactor = -1f;
  private float verticalFactor = 0f;

  private void setVerticalFactor (float factor) {
    if (this.verticalFactor != factor) {
      this.verticalFactor = factor;
      updateTranslations();
    }
  }

  private void updateDuration () {
    float range = MathUtils.clamp(recordFactor);
    float editDyTotal = inputOverlayView.getMeasuredHeight() / 2;
    float editDy = editFactor * (1f - recordFactor) * editDyTotal;
    durationView.setAlpha(range);
    durationView.setTranslationY(overallTranslation + editDy);
  }

  private void updateMainAlphas () {
    float editFactor = editAnimator.getValue() ? 1f : (recordAnimator.getValue() ? 1f : this.editFactor);

    float range = MathUtils.clamp(recordFactor);
    float editRange = Math.max(range, editFactor);
    voiceVideoButtonView.setAlpha(range);
    inputOverlayView.setAlpha(editRange);
    lockView.setAlpha(editRange);

    float videoRange = recordingVideo ? editRange : 0f;
    videoBackgroundView.setFactor(videoRange);
    videoTopShadowView.setAlpha(videoRange);
    videoBottomShadowView.setAlpha(videoRange);
    videoLayout.setAlpha(videoRange);
    progressView.setAlpha(videoRange * Math.max(recordFactor, editFactor));
    progressView.setEditFactor(editAnimator.getFloatValue());

    float videoScale = .4f + .6f * videoRange;
    videoLayout.setScaleX(videoScale);
    videoLayout.setScaleY(videoScale);
    progressView.setScaleX(videoScale);
    progressView.setScaleY(videoScale);
    switchCameraButtonWrap.setAlpha(recordingVideo ? editRange : 0);
    tgx101Controls.setVisibility(videoRange, 1f - editAnimator.getFloatValue());
    disposableSwitchButton.setAlpha(editRange);

    updateMuteAlpha();

    updateVideoY();
  }

  private void setRecordFactor (float factor) {
    if (this.recordFactor != factor) {
      boolean wasOpen = isOpen();
      this.recordFactor = factor;

      updateMainAlphas();
      updateButtons();
      updateLockY();
      updateDuration();
      updateMiddle();

      if (wasOpen != isOpen()) {
        context.notifyBackPressAvailabilityChanged();
      }
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_RECORDING: {
        setRecordFactor(factor);
        break;
      }
      case ANIMATOR_AXIS: {
        setVerticalFactor(factor);
        break;
      }
      case ANIMATOR_RELEASE: {
        setReleaseFactor(factor);
        break;
      }
      case ANIMATOR_EDIT: {
        setEditFactor(factor);
        break;
      }
      case ANIMATOR_RENDER: {
        setRenderFactor(factor);
        break;
      }
      case ANIMATOR_MUTE: {
        setMuteFactor(factor);
        break;
      }
    }
  }

  private boolean gotFocus;

  private void onRecordFocus () {
    if (gotFocus) {
      return;
    }
    gotFocus = true;
    if (recordingVideo) {
      if (ownedCamera != null) {
        ownedCamera.onFocus();
      } else {
        Log.w(Log.TAG_ROUND, "ownedCamera.onFocus() failed: null");
      }
    }
    checkActualRecording(CLOSE_MODE_CANCEL);
  }

  private MessagesController tgx101OverlayChat;

  private void onRecordRemoved () {
    tgx101Controls.reset();
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN_MR2) RoundVideoRecorder.tgx101AmplitudeListener = null;
    if (tgx101OverlayChat != null) {
      tgx101OverlayChat.tgx101SetRecordOverlay(false);
      tgx101OverlayChat = null;
    }
    // note: when animations disabled happens before finishVideoRecording
    context.setScreenFlagEnabled(BaseActivity.SCREEN_FLAG_RECORDING, false);
    context.setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_RECORDING, false);
    cleanupVideoRecording();
  }

  private void onRecordBlur () {
    if (!gotFocus) {
      return;
    }
    if (recordingVideo && ownedCamera != null) {
      ownedCamera.onBlur();
    }
    gotFocus = false;
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_RECORDING: {
        if (finalFactor == 1f) {
          onRecordFocus();
        } else if (finalFactor == 0f) {
          onRecordRemoved();
        }
        break;
      }
      case ANIMATOR_RELEASE: {
        if (finalFactor == 1f) {
          videoPreviewView.preparePlayer();
        }
        break;
      }
      case ANIMATOR_EDIT: {
        if (finalFactor == 0f) {
          cleanupVideoRecording();
          deleteVoiceRecord();
        } else if (finalFactor == 1f && roundCloseMode == CLOSE_MODE_PREVIEW_SCHEDULE) {
          sendVideo(Td.newSendOptions());
        } else if (finalFactor == 1f && voiceCloseMode == CLOSE_MODE_PREVIEW_SCHEDULE) {
          sendAudio(Td.newSendOptions());
        } else if (finalFactor == 1f && tgx101ConfirmPending) {
          tgx101AskBeforeSending();
        }
        break;
      }
      case ANIMATOR_RENDER: {
        if (finalFactor == 1f) {
          cleanupVideoRecording();
        }
        break;
      }
    }
    checkClosed();
  }

  // Record  impl

  private int currentRecording;
  private int roundCloseMode;
  private int voiceCloseMode;

  private void startRecordingImpl (int mode) {
    this.currentRecording = mode;
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.HEAVY); // TGx101: recording starts
    switch (mode) {
      case RECORD_MODE_AUDIO:
        if (tdlib != null) {
          Recorder.instance().record(tdlib, ChatId.isSecret(targetChatId), this);
        }
        break;
      case RECORD_MODE_VIDEO:
        startVideoRecording();
        break;
    }
  }

  private void resumeRecordingImpl (int mode) {
    if (audioPreviewView != null) audioPreviewView.stopPlayback(); // TGx101: listening stops when recording goes on
    editAnimator.setValue(false, true);
    if (mode == RECORD_MODE_AUDIO) {
      currentRecording = mode;
      if (tdlib != null) {
        Recorder.instance().resume(tdlib, ChatId.isSecret(targetChatId), this);
      }
    } else if (mode == RECORD_MODE_VIDEO) {
      if (recordingRoundVideo) {
        cleanupVideoPending = true;
        return;
      }

      ownedCamera.getLegacyManager().setUseRoundRender(false);

      setRecordModeImpl(RECORD_MODE_NONE);
      resetRoundState();
      // editFactor = 0f;

      prevVideoHasTrim = videoPreviewView.hasTrim();
      prevVideoTrimStart = videoPreviewView.getStartTime();
      prevVideoTrimEnd = videoPreviewView.getEndTime();

      videoPreviewView.performDestroy();
      videoPreviewView.setMuted(true);
      videoPreviewView.setPlaying(true);
      resetRoundState();
      isCameraReady = false;

      // TGx101 (user 2026-11-26 «начинаю на заднюю, пауза, продолжаю — а продолжает с фронтальной»): the round goes on
      // with the camera it was being shot with, not the one new rounds start with
      Settings.instance().tgx101SetRoundOneShotFront(tgx101RoundFront);
      org.thunderdog.challegram.Tgx101Diag.mark("round: resumed with " + (tgx101RoundFront ? "front" : "rear"));
      prepareVideoRecording();
    }
    setRecordMode(mode, true);
    // TGx101 (user 2026-10-07 16:19 «снять с паузы никак нельзя, только жестом назад»): resumed from the preview (after a
    // phone call or the pause button) there's no finger on the button — it came back as «hold, slide left to cancel» and
    // could only be left with Back. A resumed recording is a locked (hands-free) one: send, pause and delete work.
    setReleased(true, true);
    lockView.setCollapseFactor(1f);
    org.thunderdog.challegram.Tgx101Diag.mark("record: resumed (locked)");
  }

  private MessagesController findMessagesController () {
    ViewController<?> c = UI.getCurrentStackItem(context);
    return c instanceof MessagesController ? (MessagesController) c : null;
  }

  private void stopRecordingImpl (int closeMode) {
    // (user 2026-11-10, a voice sent at 11:42 «что-то мигает и уходит под клавиатуру», the old trouble): the trace began
    // only once the voice was saved, ~90 ms on — the recording panel's closing was not in it. Frames from the release now
    if (currentRecording == RECORD_MODE_AUDIO) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice: finger up — " + (closeMode == CLOSE_MODE_SEND ? "send" : closeMode == CLOSE_MODE_CANCEL ? "cancel" : "preview"));
      org.thunderdog.challegram.Tgx101FrameTrace.start(context, "voice-release");
      tgx101WatchRelease(closeMode == CLOSE_MODE_SEND ? "send" : "close");
    }
    final boolean needResult = closeMode != CLOSE_MODE_CANCEL && hasValidOutputTarget();
    if (currentRecording == RECORD_MODE_AUDIO) {
      tgx101Birds.release(!needResult); // TGx101 «Волна и стая»: sent — away up; cancelled — down, red
    }
    switch (currentRecording) {
      case RECORD_MODE_AUDIO:
        voiceCloseMode = closeMode;
        if (needResult) {
          Recorder.instance().save(closeMode == CLOSE_MODE_PREVIEW || closeMode == CLOSE_MODE_PREVIEW_SCHEDULE);
        } else {
          Recorder.instance().cancel();
        }
        break;
      case RECORD_MODE_VIDEO:
        finishVideoRecording(closeMode);
        break;
    }
    this.currentRecording = RECORD_MODE_NONE;
    stopTimers();
  }


  // Audio record impl

  private void resetState () {
    checkActualRecording(RECORD_MODE_NONE);
  }

  /** a round's voice loudness → the bar's wave (no birds for rounds) */
  private void tgx101OnRoundAmplitude (float amplitude) {
    if (!isOpen() || !recordingVideo || recordMode != RECORD_MODE_VIDEO || !tgx101WaveLook) return;
    tgx101Wave.setLevel(amplitude / 150f);
  }

  @Override
  public void onAmplitude (float amplitude) {
    if (isOpen() && currentRecording != RECORD_MODE_NONE) {
      if (startTime != 0) {
        // (user 2026-11-17 «анимацию кнопки во время записи — одинаковой везде, с волной «морзе» и без; за стандарт — без»):
        // the two-layer drop always, whether the field line's wave is on or not
        // 2026-11-21: the haze with «Wave and flock», Telegram X's pale circle with the standard look
        recordBackground.tgx101SetHalo(tgx101WaveLook ? RecordButton.TGX101_HALO_DROP : RecordButton.TGX101_HALO_STANDARD);
        recordBackground.setVolume(amplitude, true);
        if (!recordingVideo && tgx101WaveLook) {
          tgx101Wave.setLevel(amplitude / 150f);
          tgx101Birds.setLevel(amplitude / 150f);
          tgx101Birds.setElapsed(totalDuration());
        }
      } else {
        startTimers(SystemClock.uptimeMillis());
      }
    }
  }

  @Override
  public void onFail () {
    if (isOpen()) {
      UI.showToast(R.string.Error, Toast.LENGTH_SHORT);
      stopRecording(CLOSE_MODE_CANCEL, false);
    }
  }

  private TGRecord voiceRecord;

  private void deleteVoiceRecord () {
    if (voiceRecord != null && !awaitingVoiceResult()) {
      voiceRecord = null;
    }
  }

  @Override
  public void onSave (final Tdlib.Generation generation, final int duration, final byte[] waveform) {
    UI.post(() -> {
      final TGRecord record = new TGRecord(tdlib, generation, duration, waveform);
      if (awaitingVoiceResult()) {
        if (voiceCloseMode == CLOSE_MODE_SEND) {
          sendAudioNote(new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(record.toInputFile(), record.getDuration(), record.getWaveform()), null, obtainSelfDestructType()), Td.newSendOptions());
        } else {
          audioPreviewView.processRecord(voiceRecord = record);
        }
      }
    });
  }

  private TdApi.MessageSelfDestructType obtainSelfDestructType () {
    return canSendSelfDestructMessages() && disposableSwitchButton != null && disposableSwitchButton.isActive() ?
      new TdApi.MessageSelfDestructTypeImmediately() : null;
  }

  private boolean canSendSelfDestructMessages () {
    return tdlib.selfChatId() != targetChatId && ChatId.isUserChat(targetChatId);
  }


  // Video record impl

  /** the camera the current round is being shot with */
  private boolean tgx101RoundFront = true;

  private void setupCamera (boolean isOwned) {
    ownedCamera.getManager().setPreferFrontFacingCamera(Settings.instance().tgx101RoundStartsFront() && isOwned);
    if (isOwned) tgx101RoundFront = Settings.instance().tgx101RoundStartsFront();
    if (isOwned) Settings.instance().tgx101SetRoundOneShotFront(null); // the menu's choice is for this round only
    ownedCamera.getManager().setMaxResolution(isOwned ? Settings.roundCameraMaxResolution(Settings.instance().getRoundVideoQuality()) : 0);
    ownedCamera.getLegacyManager().setNoPreviewBlur(false);
    ownedCamera.getLegacyManager().setUseRoundRender(isOwned);
    ownedCamera.getLegacyManager().getView().setIgnoreAspectRatio(isOwned);
    ownedCamera.getCameraLayout().setDisallowRatioChanges(isOwned);
    ownedCamera.setUseFastInitialization(isOwned);
  }

  private String roundKey;
  private long roundGenerationId;
  private String roundOutputPath;
  private TdApi.File roundFile;

  private void prepareVideoRecording () {
    if (!StringUtils.isEmpty(roundKey)) {
      throw new IllegalStateException();
    }
    if (ownedCamera == null) {
      throw new IllegalStateException();
    }
    roundKey = "round" + SystemClock.uptimeMillis() + "_" + System.currentTimeMillis() + "_" + Math.random();
    tdlib.client().send(new TdApi.PreliminaryUploadFile(new TdApi.InputFileGenerated(null, roundKey, 0), ChatId.isSecret(targetChatId) ? new TdApi.FileTypeSecret() : new TdApi.FileTypeVideoNote(), 1), object -> {
      if (object.getConstructor() == TdApi.File.CONSTRUCTOR) {
        org.thunderdog.challegram.service.Tgx101SendAwake.markQuietFile(tdlib.accountId(), ((TdApi.File) object).id); // TGx101: no «Sending» notification for round videos
        setRoundGenerationFile((TdApi.File) object);
      } else {
        UI.showError(object);
      }
    });

    setupCamera(true);
    ownedCamera.setInEarlyInitialization();
    ownedCamera.setOutputController(context.navigation().getCurrentStackItem());
    ownedCamera.onPrepareToShow();
    ownedCamera.takeCameraLayout(videoLayout, 1);
  }

  private void setRoundGeneration (long generationId, String outputPath) {
    this.roundGenerationId = generationId;
    this.roundOutputPath = outputPath;
    Log.v("roundOutputPath = %s", Log.generateException(), outputPath);
    checkActualRecording(CLOSE_MODE_CANCEL);
  }

  private void setRoundFile (TdApi.File file) {
    this.roundFile = file;
    checkActualRecording(CLOSE_MODE_CANCEL);
  }

  private boolean isRoundVideoFileReady () {
    return !StringUtils.isEmpty(roundKey) && !StringUtils.isEmpty(roundOutputPath) && roundFile != null;
  }

  private void destroyVideoRecording (boolean deleteFile) {
    if (StringUtils.isEmpty(roundKey)) {
      return;
    }

    if (deleteFile) {
      if (!StringUtils.isEmpty(roundOutputPath)) {
        tdlib.client().send(new TdApi.FinishFileGeneration(roundGenerationId, new TdApi.Error()), tdlib.silentHandler());
      }
      if (roundFile != null) {
        tdlib.client().send(new TdApi.CancelPreliminaryUploadFile(roundFile.id), tdlib.silentHandler());
      }
      resetRoundState();
    }
  }

  private void resetRoundState () {
    if (roundFile != null) {
      tdlib.files().unsubscribe(roundFile.id, this);
      roundFile = null;
    }
    Log.v("roundOutputPath -> null", Log.generateException());
    roundOutputPath = null;
    roundGenerationId = 0;
    roundKey = null;
    roundGenerationFinished = false;
  }

  @AnyThread
  public void setRoundGeneration (final String key, final long generationId, final String outputPath) {
    UI.post(() -> {
      if (StringUtils.equalsOrBothEmpty(key, roundKey)) {
        setRoundGeneration(generationId, outputPath);
      } else {
        tdlib.client().send(new TdApi.FinishFileGeneration(generationId, new TdApi.Error()), tdlib.silentHandler());
      }
    });
  }

  @AnyThread
  private void setRoundGenerationFile (final TdApi.File file) {
    UI.post(() -> {
      if (!StringUtils.isEmpty(roundKey) && StringUtils.equalsOrBothEmpty(file.local.path, roundOutputPath)) {
        setRoundFile(file);
      } else {
        tdlib.client().send(new TdApi.CancelPreliminaryUploadFile(file.id), tdlib.silentHandler());
      }
    });
  }

  private boolean recordingRoundVideo;
  private int savedRoundDurationSeconds;

  private void startVideoRecording () {
    if (this.recordingRoundVideo)
      throw new IllegalStateException();
    this.recordingRoundVideo = true;
    ownedCamera.getLegacyManager().requestRoundVideoCapture(roundKey, this, roundOutputPath);
  }

  private void finishVideoRecording (int closeMode) {
    // note: when animations disabled, happens after cleanupVideoRecording is called
    if (!this.recordingRoundVideo)
      throw new IllegalStateException();
    this.recordingRoundVideo = false;
    this.roundCloseMode = closeMode;
    final boolean needResult = closeMode != CLOSE_MODE_CANCEL;
    if (ownedCamera == null) {
      throw new RuntimeException(releasedTrace);
    }
    ownedCamera.getLegacyManager().finishOrCancelRoundVideoCapture(roundKey, needResult);
    if (cleanupVideoPending) {
      cleanupVideoPending = false;
      cleanupVideoRecording();
    }
  }

  @Override
  public void onVideoRecordingStarted (String key, long startTimeMs) {
    if (StringUtils.equalsOrBothEmpty(roundKey, key) && recordingRoundVideo) {
      startTimers(startTimeMs);
    }
  }

  @Override
  public void onVideoRecordProgress (String key, long readyBytesCount) {
    if (StringUtils.equalsOrBothEmpty(roundKey, key)) {
      roundBytesWritten = readyBytesCount;
    }
    if (StringUtils.equalsOrBothEmpty(roundKey, key) && prevVideoPath == null) {
      tdlib.client().send(new TdApi.SetFileGenerationProgress(roundGenerationId, 0, readyBytesCount), tdlib.silentHandler());
    }
  }

  private void sendVideoNote (TdApi.InputMessageVideoNote videoNote, TdApi.MessageSendOptions initialSendOptions, TdApi.File helperFile) {
    if (hasValidOutputTarget()) {
      boolean isSecretChat = ChatId.isSecret(targetChatId);
      targetController.pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        TdApi.InputMessageVideoNote newVideoNote = tdlib.filegen().createThumbnail(videoNote, isSecretChat, helperFile);
        long chatId = targetController.getChatId();
        MessagesController.ReplyInfo replyInfo = targetController.obtainReplyTo();
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = targetController.getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          targetController.getInputSuggestedPostInfo(replyInfo),
          targetController.obtainSilentMode()
        );
        if (newVideoNote.videoNote.thumbnail == null && helperFile != null) {
          tdlib.client().send(new TdApi.DownloadFile(helperFile.id, TdlibFilesManager.PRIORITY_FILE_GENERATION, 0, 0, true), result -> {
            tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, result.getConstructor() == TdApi.File.CONSTRUCTOR ? tdlib.filegen().createThumbnail(videoNote, isSecretChat, (TdApi.File) result) : newVideoNote, null);
          });
        } else {
          tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, newVideoNote, null);
        }
      });
    }
    roundCloseMode = CLOSE_MODE_CANCEL;
    cleanupVideoRecording();
  }

  private void sendAudioNote (TdApi.InputMessageVoiceNote voiceNote, TdApi.MessageSendOptions initialSendOptions) {
    org.thunderdog.challegram.Tgx101FrameTrace.start(context, "voice"); // (user 2026-10-30, a blink after sending a voice at 11:52) diagnostics builds: the first frames
    if (hasValidOutputTarget()) {
      targetController.pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        long chatId = targetController.getChatId();
        MessagesController.ReplyInfo replyInfo = targetController.obtainReplyTo();
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = targetController.getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          targetController.getInputSuggestedPostInfo(replyInfo),
          targetController.obtainSilentMode()
        );
        tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, voiceNote, null);
      });
    }

    voiceCloseMode = CLOSE_MODE_CANCEL;
    deleteVoiceRecord();
  }

  private void finishFileGeneration (long resultFileSize, @Nullable Runnable after) {
    if (prevVideoPath != null) {
      Background.instance().post(() -> {
        if (StringUtils.isEmpty(prevVideoPath) || StringUtils.isEmpty(roundOutputPath))
          throw new IllegalStateException();
        boolean merged = false;
        String destinationPath = roundOutputPath + ".merge";
        File outputFile = new File(roundOutputPath);
        if (outputFile.exists()) {
          try {
            VideoGen.appendTwoVideos(prevVideoPath, roundOutputPath, destinationPath, prevVideoHasTrim, prevVideoTrimStart, prevVideoTrimEnd);
            merged = true;
          } catch (Exception e) {
            Log.i("Unable to merge two video messages", e);
          }
        }
        File mergedFile = new File(destinationPath);
        if (merged) {
          U.moveFile(mergedFile, outputFile);
        } else {
          FileUtils.deleteFile(mergedFile);
          U.moveFile(new File(prevVideoPath), outputFile);
        }
        tdlib.client().send(new TdApi.FinishFileGeneration(roundGenerationId, null), tdlib.silentHandler(after));
      });
      return;
    }
    tdlib.client().send(new TdApi.SetFileGenerationProgress(roundGenerationId, resultFileSize, resultFileSize), tdlib.silentHandler());
    tdlib.client().send(new TdApi.FinishFileGeneration(roundGenerationId, null), tdlib.silentHandler(after));
  }

  private static final int VIDEO_NOTE_LENGTH = 360;
  private static final int MAX_VIDEO_NOTE_DURATION_SECONDS = 60;
  // Telegram's limit is 12582912 bytes; leave room for the frames still in the encoder and the file index
  private static final long MAX_VIDEO_NOTE_BYTES_TO_STOP = 12582912L - 700_000L;
  private long roundBytesWritten;

  @Override
  public void onVideoRecordingFinished (String key, long resultFileSize, long resultFileDuration, TimeUnit resultFileDurationUnit) {
    if (StringUtils.equalsOrBothEmpty(roundKey, key)) {
      boolean success = resultFileSize > 0;
      if (awaitingRoundResult()) {
        if (success) {
          this.savedRoundDurationSeconds += (int) resultFileDurationUnit.toSeconds(resultFileDuration);
          // TGx101: the measured time includes finishing the file; keep it within Telegram's 60 s limit for video notes
          this.savedRoundDurationSeconds = Math.min(MAX_VIDEO_NOTE_DURATION_SECONDS, this.savedRoundDurationSeconds);
          if (roundCloseMode == CLOSE_MODE_PREVIEW || roundCloseMode == CLOSE_MODE_PREVIEW_SCHEDULE) {
            awaitRoundVideo();
            finishFileGeneration(resultFileSize, null);
          } else {
            finishFileGeneration(resultFileSize, () ->
              sendVideoNote(new TdApi.InputMessageVideoNote(new TdApi.InputVideoNote(new TdApi.InputFileId(roundFile.id), null, savedRoundDurationSeconds, VIDEO_NOTE_LENGTH), obtainSelfDestructType()), Td.newSendOptions(), roundFile)
            );
          }
        } else {
          finishFileGeneration(-1, this::cancelAwaitRoundRecord);
        }
      } else if (!success) {
        stopRecording(CLOSE_MODE_CANCEL, false);
      }
    }
  }

  /*@Override
  public void onUpdateFileGenerationFailure (final int fileId) {
    TGDataManager.runOnUiThread(new Runnable() {
      @Override
      public void run () {
        if (roundFile.id == fileId) {
          cancelAwaitRoundRecord();
        }
      }
    });
  }*/

  private void cancelAwaitRoundRecord () {
    if (recordMode == RECORD_MODE_VIDEO_EDIT) {
      roundCloseMode = CLOSE_MODE_CANCEL;
      setRecordMode(RECORD_MODE_NONE, true);
      cleanupVideoRecording();
    }
  }

  // Generation progress

  @Override
  public void onUpdateFile (final TdApi.File file) {
    if (!StringUtils.isEmpty(file.local.path) && file.size != 0 && file.local.isDownloadingCompleted) {
      tdlib.ui().post(() -> {
        if (roundFile != null && roundFile.id == file.id) {
          roundFile = file;
          roundGenerationFinished = true;
          onRoundVideoReady();
        }
      });
    }
  }

  /*@Override
  public void onUpdateFileGenerationFinish (final TdApi.File file) {
    TGDataManager.runOnUiThread(new Runnable() {
      @Override
      public void run () {
        if (roundFile != null && roundFile.id == file.id) {
          roundFile = file;
          roundGenerationFinished = true;
          onRoundVideoReady();
        }
      }
    });
  }*/

  // Video Trim/Preview

  private boolean roundGenerationFinished;

  private void awaitRoundVideo () {
    tdlib.files().subscribe(roundFile.id, this);
  }

  private boolean roundFileReceived () {
    return roundGenerationFinished && TD.isFileLoaded(roundFile);
  }

  private String prevVideoPath;
  private double prevVideoTrimStart;
  private double prevVideoTrimEnd;
  private boolean prevVideoHasTrim;

  private void onRoundVideoReady () {
    if (!roundFileReceived()) {
      return;
    }

    tdlib.files().unsubscribe(roundFile.id, this);
    videoTimelineView.setVideoPath(roundFile.local.path);
    videoPreviewView.setVideo(roundFile.local.path);
    prevVideoPath = roundFile.local.path;

    if (scheduledEditClose) {
      scheduledEditClose = false;
      TdApi.MessageSendOptions options = scheduledSendOptions;
      scheduledSendOptions = null;
      closeVideoEditMode(options);
    }
  }

  private boolean scheduledEditClose;
  private TdApi.MessageSendOptions scheduledSendOptions;

  private void sendVideo (@NonNull TdApi.MessageSendOptions initialSendOptions) {
    if (recordMode == RECORD_MODE_VIDEO_EDIT) {
      closeVideoEditMode(initialSendOptions);
    }
  }

  private void closeVideoEditMode (@NonNull TdApi.MessageSendOptions initialSendOptions) {
    if (recordMode != RECORD_MODE_VIDEO_EDIT) {
      return;
    }

    if (!roundFileReceived()) {
      scheduledEditClose = true;
      scheduledSendOptions = initialSendOptions;
      return;
    }

    if (initialSendOptions != null && initialSendOptions.schedulingState == null && targetController != null && targetController.areScheduledOnly()) {
      targetController.pickDateOrProceed(initialSendOptions,
        (modifiedSendOptions, disableMarkdown) ->
          closeVideoEditMode(modifiedSendOptions)
      );
      return;
    }

    setRecordModeImpl(RECORD_MODE_NONE);

    if (initialSendOptions != null) {
      if (videoPreviewView.hasTrim()) {
        tdlib.send(new TdApi.CancelPreliminaryUploadFile(roundFile.id), tdlib.typedOkHandler());
        double startTimeSeconds = videoPreviewView.getStartTime();
        double endTimeSeconds = videoPreviewView.getEndTime();
        String conversion = VideoGenerationInfo.makeConversion(roundFile.id, false, 0,
          (long) (startTimeSeconds * 1_000_000), (long) (endTimeSeconds * 1_000_000),
          true, null,
          0
        );
        TdApi.InputFileGenerated trimmedFile = new TdApi.InputFileGenerated(roundFile.local.path, conversion, 0);
        sendVideoNote(new TdApi.InputMessageVideoNote(new TdApi.InputVideoNote(trimmedFile, null, (int) Math.min(MAX_VIDEO_NOTE_DURATION_SECONDS, Math.round(endTimeSeconds - startTimeSeconds)), VIDEO_NOTE_LENGTH), obtainSelfDestructType()), initialSendOptions, null);
      } else {
        sendVideoNote(new TdApi.InputMessageVideoNote(new TdApi.InputVideoNote(new TdApi.InputFileId(roundFile.id), null, savedRoundDurationSeconds, VIDEO_NOTE_LENGTH), obtainSelfDestructType()), initialSendOptions, roundFile);
      }
    } else {
      tdlib.client().send(new TdApi.DeleteFile(roundFile.id), tdlib.silentHandler());
      roundCloseMode = CLOSE_MODE_CANCEL;
    }
    videoPreviewView.setPlaying(false);
    editAnimator.setValue(false, true);
    sendButton.destroySlowModeCounterController();
  }

  // Audio Preview

  private void sendAudio (@NonNull TdApi.MessageSendOptions initialSendOptions) {
    if (recordMode == RECORD_MODE_AUDIO_EDIT) {
      closeAudioEditMode(initialSendOptions);
    }
  }

  private void closeAudioEditMode (TdApi.MessageSendOptions initialSendOptions) {
    if (recordMode != RECORD_MODE_AUDIO_EDIT) {
      return;
    }

    audioPreviewView.stopPlayback(); // TGx101
    final Tgx101VoiceEdit tgx101Edit = audioPreviewView.getEdit();
    setRecordModeImpl(RECORD_MODE_NONE);

    final var record = voiceRecord;
    if (initialSendOptions != null && record != null && tgx101Edit != null && tgx101Edit.isEdited()) {
      // TGx101: the trimmed / cut note goes as a new file made of the kept pieces; the recording itself is dropped
      final TdApi.MessageSelfDestructType selfDestructType = obtainSelfDestructType();
      Background.instance().post(() -> {
        final Tgx101VoiceEdit.Result result = tgx101Edit.export();
        UI.post(() -> {
          if (result != null) {
            sendAudioNote(new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(new TdApi.InputFileLocal(result.file.getAbsolutePath()), result.duration, result.waveform), null, selfDestructType), initialSendOptions);
            Recorder.instance().finish(true);
            tdlib.client().send(new TdApi.DeleteFile(record.getFileId()), tdlib.silentHandler());
          } else {
            // couldn't be cut: the note goes whole, as recorded
            sendAudioNote(new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(record.toInputFile(), record.getDuration(), record.getWaveform()), null, selfDestructType), initialSendOptions);
            Recorder.instance().finish(false);
          }
        });
      });
    } else if (initialSendOptions != null && record != null) {
      if (record.getWaveform() == null) {
        Background.instance().post(() -> {
          byte[] waveform = N.getWaveform(record.getPath());
          sendAudioNote(new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(record.toInputFile(), record.getDuration(), waveform), null, obtainSelfDestructType()), initialSendOptions);
        });
      } else {
        sendAudioNote(new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(record.toInputFile(), record.getDuration(), record.getWaveform()), null, obtainSelfDestructType()), initialSendOptions);
      }
      Recorder.instance().finish(false);
    } else {
      if (record != null) {
        tdlib.client().send(new TdApi.DeleteFile(record.getFileId()), tdlib.silentHandler());
      }
      voiceCloseMode = CLOSE_MODE_CANCEL;
      Recorder.instance().finish(true);
    }
    editAnimator.setValue(false, true);
    sendButton.destroySlowModeCounterController();
  }
}
