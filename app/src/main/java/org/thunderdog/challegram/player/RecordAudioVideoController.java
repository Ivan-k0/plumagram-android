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
  private Tgx101RoundControls tgx101Controls; // TGx101 (user 2026-11-26): zoom and light of round videos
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
    this.tgx101Controls.zoomBar.invalidate();
    this.tgx101Controls.lightButton.invalidate();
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
      // (journal 2026-12-11 18:08, «voice place»: the window got the keyboard's height at once, the field slid up from under it
      // over 200 ms — the bar went with it, but below this layer's new bottom it was cut off: no bar, the card one line high
      // for 3 frames). The chat's field is not cut there either
      this.rootLayout.setClipChildren(false);
      // (user 2026-12-11 «поле появляется вместе с клавиатурой резко», a recording at 60 fps: the bar was placed from the
      // button's onLayout, before the chat's field had its new place — for 3 frames it stood a keyboard's height lower, under
      // the keyboard, and the chat's own field showed through). Before every frame the field's place is checked again
      this.rootLayout.getViewTreeObserver().addOnPreDrawListener(() -> {
        tgx101CheckDraftPlace();
        tgx101PlaceGlass();
        if (!tgx101LayerNeeded() && rootLayout.getVisibility() == View.VISIBLE) rootLayout.setVisibility(View.INVISIBLE);
        if (inputOverlayView != null && Math.max(recordFactor, editFactor) > 0f && !tgx101Parked) {
          ViewController<?> c = UI.getCurrentStackItem(context);
          if (c instanceof MessagesController) {
            tgx101LiftOverReply((MessagesController) c);
            View field = ((MessagesController) c).getBottomWrap();
            if (field != null && androidx.core.view.ViewCompat.isAttachedToWindow(field)) {
              int fy = Views.getLocationInWindow(field)[1], ry = Views.getLocationInWindow(rootLayout)[1];
              int key = fy * 31 + ry * 17 + field.getHeight() * 7 + rootLayout.getHeight();
              if (key != tgx101PlacedKey) {
                tgx101PlacedKey = key;
                updatePositions();
              }
              if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
                // where the bar and the card stand frame by frame while the keyboard comes or goes
                String place = "field " + fy + "+" + field.getHeight() + " root " + ry + "+" + rootLayout.getHeight()
                  + " bar " + inputOverlayView.getTop() + "+" + inputOverlayView.getHeight() + " ty " + (int) inputOverlayView.getTranslationY()
                  + " a " + inputOverlayView.getAlpha() + " vis " + inputOverlayView.getVisibility()
                  + (tgx101Card != null ? " card " + tgx101Card.getTop() + "+" + tgx101Card.getHeight() + " ty " + (int) tgx101Card.getTranslationY() + " box " + tgx101Card.textBox().getHeight() : "");
                if (!place.equals(tgx101LastPlace)) {
                  tgx101LastPlace = place;
                  org.thunderdog.challegram.Tgx101Diag.mark("voice place: " + place);
                }
              }
            }
          }
        }
        return true;
      });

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

        @Override
        public boolean canUseBothCameras () {
          return tgx101CanDual();
        }

        @Override
        public boolean isUsingBothCameras () {
          return tgx101RoundDual;
        }

        @Override
        public void pickCamera (int camera) {
          tgx101PickCamera(camera);
        }

        @Override
        public void swapCameras () {
          tgx101SwapCameras();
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

      // TGx101 (user 2026-12-11, the reference's voice input): the dictated text above the bar
      this.tgx101Card = new Tgx101DictationCard(context, new Tgx101DictationCard.Callback() {
        @Override
        public void onSendAsText (String text) {
          tgx101SendAsText(text);
        }

        @Override
        public void onAttachChanged (View tick, boolean attach) {
          org.thunderdog.challegram.Tgx101Diag.mark("voice: with its text " + (attach ? "on" : "off"));
          if (tgx101AttachHint != null) tgx101AttachHint.hide(true);
          tgx101AttachHint = context.tooltipManager().builder(tick).controller(targetController).icon(attach ? R.drawable.baseline_check_24 : R.drawable.baseline_mic_24)
            .show(tdlib, Lang.getString(attach ? R.string.Tgx101VoiceWithTextOn : R.string.Tgx101VoiceWithTextOff)).tgx101QuietIcon(!attach).hideDelayed(2000, TimeUnit.MILLISECONDS);
        }

        @Override
        public void translate (String text, String to, me.vkryl.core.lambda.RunnableData<String> done) {
          if (tdlib == null) {
            done.runWithData(null);
            return;
          }
          org.thunderdog.challegram.data.TranslationsManager.translateWithChosenEngine(tdlib, new TdApi.FormattedText(text, new TdApi.TextEntity[0]), to, result ->
            UI.post(() -> done.runWithData(result instanceof TdApi.FormattedText ? ((TdApi.FormattedText) result).text : null)));
        }
      });
      FrameLayoutFix.LayoutParams cardParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
      cardParams.leftMargin = Screen.dp(8f);
      cardParams.rightMargin = Screen.dp(8f); // the text box itself keeps clear of the pause button
      this.tgx101Card.setLayoutParams(cardParams);
      this.tgx101Card.setVisibility(View.GONE);
      View.OnLayoutChangeListener placeCard = (v, l, t, r, b, ol, ot, or, ob) -> tgx101PlaceCard();
      this.inputOverlayView.addOnLayoutChangeListener(placeCard);
      this.tgx101Card.addOnLayoutChangeListener(placeCard);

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

      this.rootLayout.addView(tgx101Controls.lightButton);

      this.disposableSwitchButton = new RecordDisposableSwitchButton(context);
      this.disposableSwitchButton.init(null);
      this.disposableSwitchButton.setOnClickListener(v -> {
        disposableSwitchButton.toggleActive(true);
        tgx101CheckAttach();
      });
      this.rootLayout.addView(disposableSwitchButton);

      this.lockView = new RecordLockView(context);
      Views.setSimpleStateListAnimator(lockView);
      rootLayout.addView(tgx101Card); // over the birds and the wave, under the lock / pause
      View tgx101BirdsGhost = tgx101Birds.ghost(context); // the birds behind the card, seen through its glass
      tgx101BirdsGhost.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      rootLayout.addView(tgx101BirdsGhost);
      this.tgx101Trash = new Tgx101TrashView(context);
      this.tgx101Trash.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      rootLayout.addView(lockView);
      this.lockView.setOnClickListener(v -> {
        if (recordMode == RECORD_MODE_AUDIO_EDIT) {
          resumeRecordingImpl(RECORD_MODE_AUDIO);
        } else if (recordMode == RECORD_MODE_VIDEO_EDIT) {
          if (tgx101RoundIsFull()) return;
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
      this.videoLayout.setOnTouchListener((v, e) -> tgx101OnWindowTouch(v, e) || tgx101Controls.onCircleTouch(e));

      this.deleteButton = new ImageView(context) {
        @Override
        public boolean onTouchEvent (MotionEvent event) {
          return editFactor > 0f && Views.isValid(this) && super.onTouchEvent(event);
        }
      };
      this.deleteButton.setScaleType(ImageView.ScaleType.CENTER);
      this.deleteButton.setImageDrawable(tgx101Swap = new Tgx101SwapIcon());
      Views.setClickable(deleteButton);
      this.deleteButton.setOnClickListener(v -> {
        if (recordMode == RECORD_MODE_AUDIO && isReleased) {
          stopRecording(CLOSE_MODE_CANCEL, false); // the trash in front of the timer: thrown away while recording
        } else if (recordMode == RECORD_MODE_VIDEO_EDIT) {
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
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) this.audioPreviewView.tgx101OnPlay = this::tgx101MarkPreview;
      this.inputOverlayView.addView(audioPreviewView);
      this.rootLayout.addView(tgx101Trash); // over everything: the thrown things go into it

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

  /** the minute is over: there is nothing to go on with (resumed, the round stopped at once and its panel lost the bin) */
  private boolean tgx101RoundIsFull () {
    return recordMode == RECORD_MODE_VIDEO_EDIT && lastDuration >= MAX_ROUND_DURATION_MS - 500;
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

  private Tgx101SwapIcon tgx101Swap;
  private boolean tgx101SwapThrown; // thrown into the can: the trash goes as before, the can stands at the smiley
  private final int[] tgx101SwapAt = new int[2];
  private float tgx101SwapDx, tgx101SwapDy;

  private android.animation.ValueAnimator tgx101SwapAnim;
  private boolean tgx101SwapToTrash;

  private void tgx101TurnSwap (boolean toTrash) {
    if (tgx101SwapToTrash == toTrash && (tgx101SwapAnim != null || tgx101Swap.getMorph() == (toTrash ? 0f : 1f))) return;
    tgx101SwapToTrash = toTrash;
    if (!toTrash && !tgx101SwapThrown && tgx101Swap.getMorph() < .5f && targetController != null && !targetController.isDestroyed()) {
      targetController.tgx101TurnEmojiBack(); // the bar goes at once: the field's smiley turns out of the trash
    }
    if (tgx101SwapAnim != null) tgx101SwapAnim.cancel();
    float from = tgx101Swap.getMorph(), to = toTrash ? 0f : 1f;
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(from, to);
    a.setDuration((long) (440 * Math.abs(to - from)));
    a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
    a.addUpdateListener(v -> tgx101Swap.setMorph((float) v.getAnimatedValue()));
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101SwapAnim == animation) tgx101SwapAnim = null;
      }
    });
    tgx101SwapAnim = a;
    a.start();
  }

  /** the trash stands exactly where the field's smiley is */
  private void tgx101AlignSwap () {
    MessagesController chat = targetController;
    int[] emoji = chat != null && !chat.isDestroyed() ? chat.tgx101EmojiCenter() : null;
    if (emoji == null || deleteButton.getWidth() == 0) return;
    deleteButton.getLocationInWindow(tgx101SwapAt);
    float center = tgx101SwapAt[0] - deleteButton.getTranslationX() + deleteButton.getWidth() * deleteButton.getScaleX() / 2f;
    tgx101SwapDx = emoji[0] - center;
    float middle = tgx101SwapAt[1] - deleteButton.getTranslationY() + deleteButton.getHeight() * deleteButton.getScaleY() / 2f;
    tgx101SwapDy = emoji[1] - middle; // (2026-12-11 video: the can stood ~10 dp higher than the bar's trash — it jumped)
  }

  // (user 2026-12-22 «при записи голосового смайл не скрылся, редкое явление», the forum too): the bar only covered the
  // field, and its glass lets a tenth or more through while there is no blur behind it. The smiley and the text (or hint)
  // of the field now fade out as the bar fades in, and come back as it goes
  private @Nullable MessagesController tgx101UnderChat;
  private @Nullable View tgx101UnderSmiley, tgx101UnderText;
  private boolean tgx101SmileyHidden, tgx101PillThrown;

  private void tgx101HideUnder () {
    if (tgx101Parked) return; // the voice waits in its chat, unseen: that chat's field stays as it is
    final float bar = MathUtils.clamp(inputOverlayView.getAlpha());
    final MessagesController chat = targetController;
    if (chat != tgx101UnderChat) {
      tgx101ShowUnder();
      if (chat == null || chat.isDestroyed() || bar <= 0f) return;
      final View root = chat.getValue();
      tgx101UnderChat = chat;
      tgx101UnderSmiley = root.findViewById(R.id.msg_emoji);
      tgx101UnderText = root.findViewById(R.id.msg_input);
    }
    if (tgx101UnderText != null) {
      tgx101UnderText.animate().cancel();
      if (tgx101BarGone && tgx101UnderText.getAlpha() < 1f) {
        // thrown away: the bar's picture still fades there — the hint stood on the timer's digits
        tgx101UnderText.animate().alpha(1f).setStartDelay(tgx101PillThrown ? (long) (Tgx101TrashView.DURATION * .48f) : 250L).setDuration(120).start();
      } else {
        tgx101UnderText.setAlpha(tgx101SendClose() > 0f ? 1f - bar : MathUtils.clamp(1f - 2f * bar)); // the preview's wave is nearly out by then
      }
    }
    if (tgx101UnderSmiley != null) {
      if (bar > 0f && !tgx101SmileyHidden && !tgx101SwapThrown) {
        tgx101UnderSmiley.animate().cancel(); // coming back after an earlier throw, it would show up during this recording
        tgx101SmileyHidden = true;
      }
      if (tgx101SmileyHidden) {
        final float close = tgx101SendClose();
        tgx101UnderSmiley.setAlpha(close > 0f ? tgx101Part(close, .7f, 1f) : 1f - bar);
        if (bar <= 0f) tgx101SmileyHidden = false;
      }
    }
    if (bar <= 0f && recordMode == RECORD_MODE_NONE) tgx101ShowUnder();
  }

  private void tgx101ShowUnder () {
    if (tgx101UnderText != null && !tgx101BarGone) {
      tgx101UnderText.animate().cancel();
      tgx101UnderText.setAlpha(1f);
    }
    if (tgx101UnderSmiley != null && tgx101SmileyHidden) tgx101UnderSmiley.setAlpha(1f);
    tgx101SmileyHidden = false;
    tgx101UnderChat = null;
    tgx101UnderSmiley = tgx101UnderText = null;
  }

  /** a new recording: the trash starts as the smiley (a throw left it a trash — the field's smiley then turned once more) */
  private void tgx101ResetSwap () {
    if (tgx101SwapAnim != null) {
      tgx101SwapAnim.cancel();
      tgx101SwapAnim = null;
    }
    tgx101SwapToTrash = false;
    if (tgx101Swap != null) tgx101Swap.setMorph(1f);
  }

  private void updateMiddle () {
    float actualX = Math.max(-tgx101SlidePx(), getActualTranslateX());
    float closeFactor = MathUtils.clamp(-actualX / (float) tgx101SlidePx());

    // TGx101 (user's screenshot 2026-10-05): a call stopped the recording into the preview without «release» —
    // «Slide left to cancel» stayed on top of the waveform; it goes with the preview too
    float slideAlpha = (1f - releaseFactor) * (1f - closeFactor) * (1f - this.editFactor);
    final float leave = tgx101Part(tgx101SendClose(), 0f, TGX101_LEFT_AT);
    slideAlpha *= 1f - leave;
    slideHintView.setAlpha(slideAlpha);
    cornerView.setAlpha(slideAlpha);

    float editFactor = this.editFactor * (1f - recordFactor);

    cancelView.setAlpha(recordFactor <= 0f ? 0f /* sent from the pause: it showed through on the field */ : (1f - leave) * releaseFactor * (1f - MathUtils.clamp(editFactor * 3f))); // gone before the wave stands in its place (user 2026-12-22)

    float dy = inputOverlayView.getMeasuredHeight() / 2;
    float addDy = editFactor * dy;
    cancelView.setTranslationY(-dy * (1f - releaseFactor) + addDy);
    slideHintView.setTranslationY(dy * releaseFactor);
    cornerView.setTranslationY(dy * releaseFactor);

    float editDy = -dy + addDy;
    sendButton.setAlpha(this.editFactor);
    if (tgx101SwapThrown || recordMode == RECORD_MODE_VIDEO_EDIT) {
      tgx101Swap.setMorph(0f);
      deleteButton.setRotation(0f);
      deleteButton.setTranslationX(0f);
      deleteButton.setAlpha(tgx101SwapThrown && !recordingVideo ? 0f : editFactor); // the can stands in its place
      deleteButton.setTranslationY(editDy);
    } else {
      // the smiley of the field turns into the trash where it stands, and back when the preview goes — a turn of its own
      // (the preview opens in 180 ms: the turn was over in a frame or two, user's video 2026-12-11 19:13)
      // (user 2026-12-11 «корзина должна быть всегда видна перед цифрами»): it turns in as the recording starts and stays
      // in front of the timer, through the pause, until the voice is sent or thrown away
      // (user 2026-12-11 later: «во время записи корзинки быть не должно… появляется, когда на паузе стоит») — the blinking
      // dot stands there while recording; the can only on the pause
      float shown = editFactor;
      tgx101TurnSwap(editAnimator.getValue());
      deleteButton.setAlpha(Math.min(1f, shown * 4f));
      // (user 2026-12-11 22:30 screenshot «корзина не по центру поля ввода»: it kept the smiley's height, ~4 dp above the
      // bar's middle where the scissors and send stand): it turns where the smiley is and settles to the bar's middle
      // (user 2026-12-21 «корзина не на своём месте», it lay on the wave's start): with the sender's avatar on the left the
      // smiley stands further right, and the trash stayed there. It goes to its own place, sideways as well; and the way
      // was put back to the full one on every frame, so the trash jumped at the end instead of settling
      if (shown > 0f && shown < 1f) tgx101AlignSwap();
      deleteButton.setTranslationX(tgx101SwapDx * (1f - shown));
      deleteButton.setTranslationY(tgx101SwapDy * (1f - shown));
      final float scale = targetController != null && !targetController.isDestroyed() ? 1f + (targetController.tgx101EmojiScale() - 1f) * (1f - shown) : 1f; // the smiley's size where it is the smiley
      deleteButton.setScaleX(scale);
      deleteButton.setScaleY(scale);
    }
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
    float hintX = actualX; // the hint's way left with the finger
    if (true /* all T changes in the release (user 2026-10-08) */ && slideHintView.getMeasuredWidth() > 0 && recordBackground != null) {
      // the hint's right end stays 28 dp left of the red button, but never past the capsule's middle
      int[] hint = new int[2], btn = new int[2];
      slideHintView.getLocationOnScreen(hint);
      recordBackground.getLocationOnScreen(btn);
      float hintRight = hint[0] - slideHintView.getTranslationX() + slideHintView.getMeasuredWidth();
      float btnLeft = btn[0] - tgx101AppliedShift + recordBackground.getMeasuredWidth() * .5f - Screen.dp(40f); // where the button stands at rest
      hintShift = Math.min(0f, btnLeft - Screen.dp(16f) - hintRight /* 16:06 «слова со стрелкой слегка вправо» */);
      hintShift = Math.max(hintShift, -slideHintView.getLeft() + Screen.dp(96f) - (slideHintView.getMeasuredWidth() / 2f));
      if (durationView != null && durationView.getMeasuredWidth() > 0) {
        // (2026-12-11, the timer after the trash where the reference has its digits): «‹» never stands on the timer's dot
        int[] dur = new int[2];
        durationView.getLocationOnScreen(dur);
        float timerRight = dur[0] - durationView.getTranslationX() + durationView.tgx101ContentRight();
        float hintLeft = hint[0] - slideHintView.getTranslationX();
        hintShift = Math.max(hintShift, timerRight + Screen.dp(34f) + cornerView.getMeasuredWidth() - hintLeft); // the reference's air (user 2026-12-11 «чтобы не было так близко к цифрам»)
        if (tgx101WaveLook || durationView.tgx101DotFirst()) {
          // (user 2026-12-22 «цифры налазят на текст»): the timer stays put, and the hint, riding with the finger all the
          // way, ran onto the digits. As in the reference, it goes slower and is gone by the time it reaches them
          float room = Math.max(0f, hintLeft + hintShift - cornerView.getMeasuredWidth() - timerRight - Screen.dp(6f));
          hintX = actualX * Math.min(1f, room / Math.max(1f, tgx101SlidePx()));
        }
      }
    }
    hintX += Screen.dp(RecordDurationView.TGX101_LEAVE_DP) * tgx101Part(tgx101SendClose(), 0f, TGX101_LEFT_AT);
    float cornerX = -slideHintView.getMeasuredWidth() / 2 + hintX + hintShift - cornerView.getMeasuredWidth();
    slideHintView.setTranslationX(hintX + hintShift);
    cornerView.setTranslationX(cornerX);
    updateMiddle();
    cornerX += cornerView.getLeft();

    // TGx101: air between the red dot and «‹». The finger's way left doesn't push the timer (2026-11-21: the way is 110 dp
    // now — the timer stays put)
    // (user 2026-12-07 «секунды не идут… через раз»): counted while the hint was not laid out yet the timer went past the
    // left edge and stayed there while the finger held still — it never goes off the bar now, and a re-layout counts again
    float durationX = Math.min(0, cornerX - (tgx101WaveLook ? hintX : 0f) - durationView.getMeasuredWidth() - Screen.dp(8f));
    durationView.setTranslationX(durationView.tgx101DotFirst() ? 0f : Math.max(durationX, -durationView.getLeft())); // a voice's dot stays on the smiley's place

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
    tgx101Controls.layoutUnder(videoLayout.getLeft(), y + videoLayout.getMeasuredHeight(), bottom);
  }

  private void updateLockY () {
    float cy = voiceVideoButtonView.getTop() + voiceVideoButtonView.getTranslationY() + voiceVideoButtonView.getMeasuredHeight() / 2;
    float y = cy - lockView.getMeasuredHeight() - Screen.dp(11f) - Screen.dp(41f) + Screen.dp(RecordLockView.BUTTON_EXPANDED) * releaseFactor + Screen.dp(24f) * (1f - MathUtils.clamp(recordFactor));
    y -= Screen.dp(12) * editFactor + tgx101ReplyLift * releaseFactor;

    lockView.setTranslationY(y);
    y -= Screen.dp(5) + Screen.dp(50) * (recordingVideo ? lockView.getAlpha() : 1f);
    y += Screen.dp(24f) * (1f - MathUtils.clamp(recordFactor)) * (1f - releaseFactor);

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
      tgx101UpdateCard();
      if (isReleased && animated) org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK); // TGx101: locked hands-free
      releaseAnimator.setValue(isReleased, animated);
      if (isInRecording(recordMode)) tgx101SyncStackLock();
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
      // (user 2026-12-11 video): a chat still coming in has no field in place — the bar was put at the screen's top
      if (view == null || !androidx.core.view.ViewCompat.isAttachedToWindow(view) || view.getHeight() == 0) {
        tgx101PlacedKey = 0;
        return;
      }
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
      int durationLeft = (floating ? Screen.dp(20f) : 0); // where it stood with the 10 dp bar
      if (durationView != null) durationView.tgx101SetDotFirst(!recordingVideo);
      if (!recordingVideo) {
        // a voice: the blinking dot stands where the field's smiley is (the reference), the digits after it
        int[] emoji = c instanceof MessagesController && !c.isDestroyed() ? ((MessagesController) c).tgx101EmojiCenter() : null;
        int rootX = Views.getLocationInWindow(rootLayout)[0];
        durationLeft = Math.max(0, (emoji != null ? emoji[0] - rootX : side + Screen.dp(30f)) - RecordDurationView.tgx101DotCx());
      }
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
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && android.os.SystemClock.uptimeMillis() - tgx101StaleLoggedAt > 1000) {
          tgx101StaleLoggedAt = android.os.SystemClock.uptimeMillis();
          org.thunderdog.challegram.Tgx101Diag.mark("record bar: laid out again, want " + want + ", button " + voiceVideoButtonView.getHeight() + ", timer " + (durationView != null ? durationView.getHeight() : -1) + ", bar " + inputOverlayView.getHeight() + ", open " + isOpen());
        }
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

  private long tgx101StaleLoggedAt;
  private int overallTranslation;
  private int tgx101PlacedKey;
  private String tgx101LastPlace;
  private boolean tgx101RelayoutPosted;
  private boolean tgx101OverlayFloating;
  private MessagesController tgx101BarChat;

  private void tgx101UpdateOverlayBackground () {
    if (inputOverlayView == null) return;
    if (tgx101Card != null) {
      final MessagesController chat = tgx101BarChat;
      tgx101Card.setFieldLook(tgx101OverlayFloating && chat != null && !chat.isDestroyed() ? chat::tgx101FieldBackground : null);
    }
    if (tgx101OverlayFloating && tgx101BarChat != null && !tgx101BarChat.isDestroyed()) {
      // (user 2026-12-07 «цитата выезжает из поля не равномерно… во время записи поле ввода тоже должно быть прозрачным»):
      // the bar is drawn as the field itself — the same glass, density and corners, square on top under a quote
      inputOverlayView.setBackground(tgx101BarChat.tgx101RecordBarBackground(inputOverlayView));
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) inputOverlayView.setClipToOutline(true);
    } else if (tgx101OverlayFloating) {
      android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
      d.setCornerRadius(Screen.dp(18f));
      d.setColor(Theme.tgx101WindowColor());
      d.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
      inputOverlayView.setBackground(d);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) inputOverlayView.setClipToOutline(true);
    } else {
      inputOverlayView.setBackgroundColor(Theme.tgx101WindowColor()); // as the buttons over it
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
      tgx101PlaceCard();
    }
  }

  private void resetViews () {
    tgx101BarGone = false;
    if (lockView != null) lockView.setVisibility(View.VISIBLE);
    tgx101ResetSwap();
    tgx101SwapThrown = false;
    tgx101Restored = false;
    lastDuration = 0;
    tgx101WaveLook = Settings.instance().tgx101VoiceAnim() != Settings.TGX101_VOICE_ANIM_STANDARD; // MagiX → «Voice recording animation»
    tgx101ResetShift();
    tgx101Birds.reset();
    tgx101Wave.reset();
    setTranslations(0f, 0f);
    tgx101Controls.reset();
    tgx101Controls.updateCameras(false);
    progressView.reset();
    durationView.reset();
    lockView.setCollapseFactor(0f);
    disposableSwitchButton.setActive(false, false);
    disposableSwitchButton.setVisibility(canSendSelfDestructMessages() ? View.VISIBLE : View.GONE);
    tgx101CheckAttach();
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

  /** For the journal (user 2026-12-21 «нажимаю плей — текст вылазит на цифры»): every text that may lie on the preview's
   *  time as ▶ is pressed — only places and densities, never the text itself */
  private void tgx101MarkPreview () {
    StringBuilder b = new StringBuilder("voice preview play: ");
    View[] views = {audioPreviewView, deleteButton, durationView, slideHintView, cancelView, cornerView, tgx101Card, tgx101UnderText, tgx101UnderSmiley};
    String[] names = {"wave", "trash", "timer", "hint", "cancel", "arrow", "card", "field text", "smiley"};
    for (int i = 0; i < views.length; i++) {
      View v = views[i];
      if (v == null) continue;
      int[] at = Views.getLocationInWindow(v);
      b.append(names[i]).append(' ').append(v.isShown() ? "a " + v.getAlpha() : "hidden").append(" at ").append(at[0]).append(',').append(at[1]).append(' ').append(v.getWidth()).append('x').append(v.getHeight()).append(" | ");
    }
    org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
  }

  /** For the journal (forum report «смайлик под записью»): the bar's alpha and whether it is up */
  public String tgx101BarState () {
    if (inputOverlayView == null) return "bar none";
    return "bar a " + inputOverlayView.getAlpha() + " vis " + inputOverlayView.getVisibility() + " gone " + tgx101BarGone + " record " + recordFactor + " floating " + tgx101OverlayFloating;
  }

  public boolean isOpen () {
    return !tgx101Parked && (recordMode != RECORD_MODE_NONE || Math.max(recordFactor, editFactor) > 0f);
  }

  // TGx101 (user 2026-12-11 «голосовое на паузе разве как черновик нельзя оставить? … в эталоне работает черновик, всё
  // сохраняется»): a paused voice (its preview, the text, the recorder ready to go on) no longer holds the chat — Back,
  // the back swipe, a chat opened from a notification all go. Leaving, it is put aside for its chat; coming back to that
  // chat, it is there again as it was

  private boolean tgx101Parked;
  private long tgx101ParkedChatId;
  private @Nullable TdApi.MessageTopic tgx101ParkedTopic;

  /** true: the open recording is a paused voice that may stay behind as the chat's draft */
  public boolean tgx101CanLeave () {
    return !tgx101Parked && recordMode == RECORD_MODE_AUDIO_EDIT && editFactor >= 1f && voiceRecord != null && targetChatId != 0;
  }

  /**
   * (user 2026-12-25 «во время записи голосового… не могу фото открыть… всё должно открываться», the official app filmed):
   * the chat behind is held only while a finger is on the button, by a round video (it covers the screen) and by the
   * raise-to-speak recording. A voice that goes on by itself and its preview leave the chat alive: photos, menus, voices,
   * swipes to reply work, opening over the bar and the card
   */
  public boolean tgx101HoldsChat () {
    if (!isOpen()) return false;
    if (isVideoMode(recordMode) || (inRaiseMode && recordMode != RECORD_MODE_AUDIO_EDIT)) return true;
    return recordMode == RECORD_MODE_AUDIO ? !isReleased : recordMode == RECORD_MODE_NONE && recordingVideo;
  }

  /** a voice is being recorded now: a video opened over it plays without sound */
  public boolean tgx101VoiceGoesOn () {
    return recordMode == RECORD_MODE_AUDIO;
  }

  /** another screen opens over the chat: the voice stops into its preview and stays with its chat as a draft (as the official app) */
  public void tgx101PauseToLeave () {
    if (recordMode == RECORD_MODE_AUDIO && !tgx101HoldsChat()) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice: another screen opens — paused");
      finishRecording(true);
    }
  }

  private void tgx101SyncStackLock () {
    context.navigation().getStack().setIsLocked(isInRecording(recordMode) && tgx101HoldsChat());
  }

  /** the recording keeps the user here (a live one, a round, a preview still opening) */
  public boolean tgx101Blocks () {
    return isOpen() && !tgx101CanLeave();
  }

  /**
   * (user 2026-12-11 video, the reference's list: «Черновик: Голосовое сообщение»): the paused voice left in a chat is the
   * chat's draft for TDLib too — the list shows it as the reference does. Gone again when the voice comes back in its chat
   * or ends; only a voice draft is taken away, never a typed one
   */
  private void tgx101VoiceDraft (long chatId, @Nullable TdApi.MessageTopic topic, @Nullable TGRecord record) {
    if (chatId == 0) return;
    if (record != null) {
      TdApi.DraftMessage draft = new TdApi.DraftMessage(null, (int) (System.currentTimeMillis() / 1000L),
        new TdApi.DraftMessageContentVoiceNote(record.getPath(), record.getDuration(), record.getWaveform(), null), 0, null);
      tdlib.send(new TdApi.SetChatDraftMessage(chatId, topic, draft), tdlib.typedOkHandler());
      org.thunderdog.challegram.Tgx101Diag.mark("voice draft: listed as the chat's draft, " + record.getDuration() + " s");
    } else {
      TdApi.Chat chat = tdlib.chat(chatId);
      if (chat != null && chat.draftMessage != null && chat.draftMessage.content instanceof TdApi.DraftMessageContentVoiceNote) {
        tdlib.send(new TdApi.SetChatDraftMessage(chatId, topic, null), tdlib.typedOkHandler());
        org.thunderdog.challegram.Tgx101Diag.mark("voice draft: taken off the chat list");
      }
    }
  }

  private long tgx101DraftCheckedChat;
  private boolean tgx101OffChat;

  private void tgx101Park () {
    if (!tgx101CanLeave()) return;
    tgx101Parked = true;
    tgx101ParkedChatId = targetChatId;
    tgx101ParkedTopic = targetMessageTopicId;
    if (targetController != null) targetController.tgx101SetVoiceBar(false);
    tgx101VoiceDraft(targetChatId, targetMessageTopicId, voiceRecord);
    if (audioPreviewView != null) audioPreviewView.stopPlayback();
    if (tgx101Card != null) tgx101Card.clearFocus();
    org.thunderdog.challegram.Tgx101Diag.mark("voice draft: put aside for chat " + targetChatId + ", gone with the chat " + rootLayout.getTranslationX());
    rootLayout.animate().cancel();
    // the chat is gone already (it went with the chat's screen): hidden at once — a fade showed it over the list
    rootLayout.setAlpha(0f);
    rootLayout.setVisibility(View.INVISIBLE);
    rootLayout.setTranslationX(0f);
  }

  private void tgx101Unpark (MessagesController c) {
    tgx101Parked = false;
    targetController = c;
    c.tgx101SetVoiceBar(true);
    tgx101HideUnder(); // the chat may have been made anew
    tgx101VoiceDraft(targetChatId, targetMessageTopicId, null);
    // (user 2026-12-11 video: the second time back the bar stood at the screen's top, the card gone): the chat was still
    // coming in — its field not in place yet — and the bar was placed by it; the same place later was not taken again
    tgx101PlacedKey = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("voice draft: back in chat " + targetChatId);
    tgx101FadeInCard();
    rootLayout.animate().cancel();
    rootLayout.setVisibility(View.VISIBLE);
    updatePositions();
    tgx101PlaceCard();
    tgx101OffChat = false;
    tgx101FollowChat();
    if (tgx101OffChat) {
      // the chat is not in yet: unseen, it comes with the chat's screen
    } else if (context.navigation().isAnimating() || rootLayout.getTranslationX() != 0f) {
      rootLayout.setAlpha(1f); // it comes in with the chat's screen
    } else {
      rootLayout.setAlpha(0f);
      rootLayout.animate().alpha(1f).setDuration(180).start();
    }
  }

  /** a paused voice kept for its chat while another one is recorded elsewhere: its file (finished), trims, text */
  private static class Tgx101Draft {
    long chatId;
    @Nullable TdApi.MessageTopic topic;
    TGRecord record;
    @Nullable Tgx101VoiceEdit edit;
    @Nullable org.thunderdog.challegram.dictation.Tgx101LiveDictation dictation;
    @Nullable String typed;
  }

  private final java.util.ArrayList<Tgx101Draft> tgx101Drafts = new java.util.ArrayList<>();
  private boolean tgx101Restored; // the preview is a kept draft: its recorder is done, it can't go on

  private void tgx101FreezeParked () {
    Tgx101Draft d = new Tgx101Draft();
    d.chatId = tgx101ParkedChatId;
    d.topic = tgx101ParkedTopic;
    d.record = voiceRecord;
    d.edit = audioPreviewView.tgx101DetachEdit();
    d.dictation = tgx101Dictation;
    d.typed = tgx101Dictation != null && tgx101Dictation.isEdited() && tgx101Card != null ? tgx101Card.typedText() : null;
    if (!tgx101Restored) Recorder.instance().finish(false); // the file is complete now: it waits as it is
    tgx101Drafts.add(d);
    org.thunderdog.challegram.Tgx101Diag.mark("voice draft: kept for chat " + d.chatId + ", " + d.record.getDuration() + " s, drafts " + tgx101Drafts.size());
    tgx101Dictation = null;
    Recorder.tgx101Tap = null;
    voiceRecord = null;
    tgx101Parked = false;
    tgx101Restored = false;
    audioPreviewView.tgx101OnEditChanged = null;
    if (tgx101Card != null) {
      tgx101Card.setDictation(null);
      tgx101Card.setKept(null);
    }
    setRecordModeImpl(RECORD_MODE_NONE);
    editAnimator.setValue(false, false);
    rootLayout.animate().cancel();
    rootLayout.setAlpha(1f);
    rootLayout.setVisibility(View.VISIBLE);
  }

  private void tgx101RestoreDraft (MessagesController m, Tgx101Draft d) {
    tgx101Drafts.remove(d);
    tgx101VoiceDraft(d.chatId, d.topic, null);
    tgx101PlacedKey = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("voice draft: shown again in chat " + d.chatId);
    targetController = m;
    targetChatId = d.chatId;
    targetMessageTopicId = d.topic;
    resetViews();
    recordingVideo = false;
    voiceCloseMode = CLOSE_MODE_PREVIEW;
    tgx101Restored = true;
    tgx101Dictation = d.dictation;
    if (tgx101Card != null) {
      tgx101Card.setDictation(d.dictation);
      if (d.typed != null) tgx101Card.tgx101SetTyped(d.typed);
      else tgx101Card.update();
      tgx101Card.setEditable(true);
    }
    voiceRecord = d.record;
    audioPreviewView.tgx101AdoptEdit(d.edit);
    isReleased = true;
    releaseAnimator.setValue(true, false);
    lockView.setCollapseFactor(1f);
    if (sendButton != null) sendButton.getSlowModeCounterController(tdlib).setCurrentChat(targetChatId);
    rootLayout.animate().cancel();
    rootLayout.setAlpha(1f);
    rootLayout.setVisibility(View.VISIBLE);
    setRecordMode(RECORD_MODE_AUDIO_EDIT, false);
    editAnimator.setValue(true, true);
    audioPreviewView.processRecord(d.record);
    audioPreviewView.tgx101OnEditChanged = this::tgx101SyncKept;
    lockView.setVisibility(View.INVISIBLE); // nothing to go on with: its recording is closed
    updatePositions();
    tgx101FadeInCard();
  }

  /** (user 2026-12-11 video, the reference: back in the chat the bar is there at once, the card's text comes up softly) */
  private void tgx101FadeInCard () {
    if (tgx101Card == null || tgx101Card.getVisibility() != View.VISIBLE) return;
    tgx101Card.animate().cancel();
    tgx101Card.setAlpha(0f);
    tgx101Card.animate().alpha(1f).setStartDelay(60).setDuration(240)
      .setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f)).start();
  }

  private final int[] tgx101GlassAt = new int[2], tgx101BirdsAt = new int[2];
  private final android.graphics.RectF tgx101Glass = new android.graphics.RectF();

  /** where the card's glass (its text box) stands over the birds */
  private void tgx101PlaceGlass () {
    if (tgx101Birds == null) return;
    View box = tgx101Card != null && tgx101Card.getVisibility() == View.VISIBLE && tgx101Card.getAlpha() > 0f ? tgx101Card.textBox() : null;
    if (box == null || box.getHeight() == 0 || !box.isShown()) {
      tgx101Birds.setGlass(null, 0);
      return;
    }
    box.getLocationInWindow(tgx101GlassAt);
    tgx101Birds.getLocationInWindow(tgx101BirdsAt);
    float l = tgx101GlassAt[0] - tgx101BirdsAt[0], t = tgx101GlassAt[1] - tgx101BirdsAt[1];
    tgx101Glass.set(l, t, l + box.getWidth() * box.getScaleX(), t + box.getHeight() * box.getScaleY());
    tgx101Birds.setGlass(tgx101Glass, Math.min(Screen.dp(19f), box.getHeight() / 2f));
  }

  /** before every frame: the chat on screen decides whether the draft is shown */
  /**
   * (user 2026-12-11 «смотри как пропадает голосовое и становится на место… нет анимаций и пропадает поздно… и появляется
   * тоже рывком», filmed: a back swipe with a paused voice — the chat went, its bar and card stayed over the chat list and
   * went in a fade after it): the paused voice is the chat's — it goes with the chat's screen, in and out
   */
  private void tgx101FollowChat () {
    if (tgx101Parked) return; // the clip of its slide is taken off when it comes back
    float x = 0f;
    android.graphics.Rect seen = null;
    if (recordMode == RECORD_MODE_AUDIO_EDIT && targetController != null && !targetController.isDestroyed()) {
      View v = targetController.getWrapUnchecked();
      View parent = rootLayout.getParent() instanceof View ? (View) rootLayout.getParent() : null;
      if (v != null && androidx.core.view.ViewCompat.isAttachedToWindow(v) && parent != null) {
        int parentX = Views.getLocationInWindow(parent)[0];
        x = Views.getLocationInWindow(v)[0] - parentX;
        // the profile sliding over the chat covers the voice's bar as it covers the chat: only what is beside it is seen
        ViewController<?> over = context.navigation().tgx101SlidingOver(targetController);
        View cover = over != null ? over.getWrapUnchecked() : null;
        if (cover != null && androidx.core.view.ViewCompat.isAttachedToWindow(cover)) {
          int edge = Views.getLocationInWindow(cover)[0] - parentX - Math.round(x), width = rootLayout.getWidth();
          if (org.thunderdog.challegram.core.Lang.rtl()) {
            seen = new android.graphics.Rect(Math.max(0, Math.min(width, edge + cover.getWidth())), 0, width, rootLayout.getHeight());
          } else {
            seen = new android.graphics.Rect(0, 0, Math.max(0, Math.min(width, edge)), rootLayout.getHeight());
          }
        }
        if (tgx101OffChat) { // the chat's screen is in: the bar comes with it
          tgx101OffChat = false;
          rootLayout.setAlpha(1f);
        }
      } else {
        // (user 2026-12-11 23:3x «поле ввода мигает на весь экран при возврате назад», and 23:4x «при возврате внизу мигает
        // поле ввода»): no chat's screen in place — taken off going back, not put up yet coming in. The bar stood over the
        // chat list for some frames. Unseen until its chat is there
        tgx101OffChat = true;
        rootLayout.setAlpha(0f);
        return;
      }
    }
    if (rootLayout.getTranslationX() != x) rootLayout.setTranslationX(x);
    androidx.core.view.ViewCompat.setClipBounds(rootLayout, seen);
  }

  /** a voice draft whose recording is no more (the app was closed): the chat's list line would promise what isn't there */
  private void tgx101DropStaleVoiceDraft (@Nullable ViewController<?> c) {
    if (!(c instanceof MessagesController) || c.isDestroyed() || !c.isFocused() || recordMode != RECORD_MODE_NONE || tgx101Parked) return;
    long chatId = ((MessagesController) c).getChatId();
    if (chatId == 0 || chatId == tgx101DraftCheckedChat) return;
    tgx101DraftCheckedChat = chatId;
    for (Tgx101Draft d : tgx101Drafts) {
      if (d.chatId == chatId) return;
    }
    tgx101VoiceDraft(chatId, null, null);
  }

  private void tgx101CheckDraftPlace () {
    tgx101FollowChat();
    if (recordMode == RECORD_MODE_NONE && !tgx101Drafts.isEmpty() && !isOpen() && !context.navigation().isAnimating()) {
      ViewController<?> c = UI.getCurrentStackItem(context);
      if (c instanceof MessagesController && !c.isDestroyed() && c.isFocused()) {
        MessagesController m = (MessagesController) c;
        for (Tgx101Draft d : tgx101Drafts) {
          if (m.compareChat(d.chatId, d.topic)) {
            tgx101RestoreDraft(m, d);
            break;
          }
        }
      }
      tgx101DropStaleVoiceDraft(c);
      return;
    }
    if (recordMode != RECORD_MODE_AUDIO_EDIT) {
      if (tgx101Parked) { // ended somehow while away (deleted, sent)
        tgx101Parked = false;
        tgx101VoiceDraft(tgx101ParkedChatId, tgx101ParkedTopic, null);
        rootLayout.animate().cancel();
        rootLayout.setAlpha(1f);
        rootLayout.setVisibility(View.VISIBLE);
      }
      return;
    }
    // while screens change, the chat coming in or leaving still has its voice: the bar goes and comes with the chat's screen
    ViewController<?> c = UI.getCurrentStackItem(context);
    for (int side = 0; side < 2; side++) {
      ViewController<?> moving = context.navigation().tgx101TransitionSide(side == 1);
      if (moving instanceof MessagesController && !moving.isDestroyed()
        && (tgx101Parked ? ((MessagesController) moving).compareChat(tgx101ParkedChatId, tgx101ParkedTopic) : moving == targetController)) c = moving;
    }
    if (!tgx101Parked) {
      if (c != targetController && tgx101CanLeave()) tgx101Park();
    } else if (c instanceof MessagesController && !c.isDestroyed()) {
      MessagesController m = (MessagesController) c;
      if (m.compareChat(tgx101ParkedChatId, tgx101ParkedTopic)) tgx101Unpark(m); // also while the chat slides in: it rides along
    }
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
    if (targetController != null && !targetController.isDestroyed()) targetController.tgx101SetVoiceBar(isOpen());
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
    tgx101SyncStackLock();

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
      updateDuration();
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

  /**
   * (user's group 2026-12-26, a journal from a Lenovo S820, Android 4.2, PowerVR SGX 544MP): this layer lies over the whole
   * app, and with nothing recorded it cost 33–63 ms of every 62 ms frame on every screen, though nothing of it is seen.
   * Out of a recording it isn't drawn. INVISIBLE, not GONE: its parts keep their places, a recording opens as before.
   * Shown where a recording begins (tgx101ShowLayer), hidden before a frame once all of it is over
   */
  private boolean tgx101LayerNeeded () {
    return recordMode != RECORD_MODE_NONE || tgx101Parked || Math.max(recordFactor, editFactor) > 0f
      || recordAnimator.isAnimating() || editAnimator.isAnimating()
      || ownedCamera != null || recordingRoundVideo || awaitingRoundResult()
      || tgx101Trash.isPlaying() || tgx101Birds.hasBirds()
      || tgx101Card.getVisibility() == View.VISIBLE;
  }

  private void tgx101ShowLayer () {
    if (rootLayout != null && !tgx101Parked) rootLayout.setVisibility(View.VISIBLE);
  }

  private void setRecordModeImpl (int mode) {
    this.recordMode = mode;
    if (mode != RECORD_MODE_NONE) tgx101ShowLayer();
    if (mode != RECORD_MODE_NONE && tgx101BarGone) {
      tgx101BarGone = false;
      updateMainAlphas();
    }
    tgx101UpdateCard();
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
    tgx101SendClosing = !isRecording && mode == RECORD_MODE_NONE && (wasRecording || tgx101SendClosing) && !recordingVideo;
    final boolean inParts = tgx101SendClosing && !tgx101BarGone && !tgx101SwapThrown && durationView.tgx101DotFirst();
    recordAnimator.setDuration(isRecording ? EXPAND_DURATION : inParts ? TGX101_SEND_CLOSE_DURATION : COLLAPSE_DURATION);
    if (isRecording) {
      updatePositions();
      updateTranslations();
      tgx101MarkBarPlace(); // (user 2026-12-10 video: after the field shrank from 4 lines the bar stood ~120 px low, under the keyboard's strip)
      recordAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    } else {
      recordAnimator.setInterpolator(inParts ? AnimatorUtils.LINEAR_INTERPOLATOR : AnimatorUtils.ACCELERATE_INTERPOLATOR);
    }
    this.recordAnimator.setValue(isRecording, animated);
    if (isRecording) {
      voiceVideoButtonView.setInVideoMode(mode == RECORD_MODE_VIDEO, recordFactor > 0f);
    }

    videoTimelineView.setVisibility(mode == RECORD_MODE_VIDEO_EDIT ? View.VISIBLE : View.GONE);
    audioPreviewView.setVisibility(mode == RECORD_MODE_AUDIO_EDIT ? View.VISIBLE : View.GONE);
    if (mode == RECORD_MODE_AUDIO_EDIT) {
      audioPreviewView.animate().cancel();
      audioPreviewView.setScaleX(1f); // after a throw into the trash
      audioPreviewView.setScaleY(1f);
    }

    if (wasRecording != isRecording) {
      if (isRecording && tgx101Trash != null) tgx101Trash.stop(); // the last voice's can, still turning into the smiley, stood over the new recording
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
  public boolean tgx101StartRoundWithCamera (View view, int camera) {
    final boolean both = camera == org.thunderdog.challegram.component.chat.Tgx101RoundCameraPills.BOTH;
    // both: the one rounds usually start with fills the circle
    if (!both) Settings.instance().tgx101SetRoundOneShotFront(camera == org.thunderdog.challegram.component.chat.Tgx101RoundCameraPills.FRONT);
    tgx101NextDual = both;
    boolean started = startRecording(view, false);
    if (started) {
      setReleased(true, true);
      // (user 2026-11-26 «почему пауза как капля?»): hands-free from the start, the capsule is the short round button
      // at once — it stayed stretched as while sliding up to the lock, its bottom under the send button
      lockView.setCollapseFactor(1f);
    } else {
      Settings.instance().tgx101SetRoundOneShotFront(null);
      tgx101NextDual = false;
    }
    return started;
  }

  public boolean startRecording (View view, boolean inRaiseMode) {
    tgx101ConfirmPending = false; // TGx101: a question left from a recording that never reached its preview
    if (this.recordMode == RECORD_MODE_AUDIO_EDIT && tgx101Parked) {
      // (user 2026-12-11 «в эталоне черновик остаётся в чате. Я иду в другой чат, записываю голосовое, и оно там
      // отправляется»): the voice waiting in another chat is kept there as its draft, this one is recorded as usual
      tgx101FreezeParked();
    }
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

    if (recordAnimator != null && tgx101SendClosing && recordAnimator.isAnimating()) {
      recordAnimator.setValue(false, false); // the last voice's bar is still leaving: the next one doesn't wait for it
    }
    if (recordAnimator != null && recordAnimator.isAnimating()) {
      return false;
    }

    if (UI.getContext(context).isActivityBusyWithSomething()) {
      return false;
    }

    UI.getContext(context).closeAllMedia(true);

    tgx101ShowLayer(); // before the camera: its picture lives in this layer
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
      Lang.getString(video ? R.string.Tgx101ConfirmRoundTitle : R.string.Tgx101ConfirmVoiceTitle),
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

  // (user 2026-12-22 «цифры налазят на текст, смайлик не исчезает, и красная точка там мигает»; the reference filmed at a
  // voice's sending): everything faded at once, the digits lay on «Message» and the dot on the smiley. In the reference the
  // digits and the hint first go right and out, then the field's text comes, and the dot shrinks before the smiley shows
  private static final long TGX101_SEND_CLOSE_DURATION = 260L;
  private static final float TGX101_LEFT_AT = .42f; // of the closing: the digits are out, the field begins to show
  private boolean tgx101SendClosing;

  /** 0…1 of a sent voice's bar going away, 0 when it isn't */
  private float tgx101SendClose () {
    return tgx101SendClosing && !tgx101BarGone && !tgx101SwapThrown && !recordingVideo && editFactor == 0f && durationView != null && durationView.tgx101DotFirst() ? 1f - MathUtils.clamp(recordFactor) : 0f;
  }

  private static float tgx101Part (float value, float from, float to) {
    return MathUtils.clamp((value - from) / (to - from));
  }

  private void updateDuration () {
    float range = MathUtils.clamp(recordFactor);
    final float close = tgx101SendClose();
    durationView.tgx101SetLeave(tgx101Part(close, 0f, TGX101_LEFT_AT), 1f - tgx101Part(close, TGX101_LEFT_AT, .78f));
    if (close > 0f && close < 1f) range = 1f; // it goes by its parts
    float editDyTotal = inputOverlayView.getMeasuredHeight() / 2;
    float editDy = editFactor * (1f - recordFactor) * editDyTotal;
    // the timer gives the place to the turning smiley at once
    durationView.setAlpha(tgx101BarGone && durationView.tgx101DotFirst() ? 0f : tgx101SwapThrown ? range : range * (1f - MathUtils.clamp(editFactor * 3f)));
    durationView.setTranslationY(overallTranslation + editDy);
  }

  private void updateMainAlphas () {
    float editFactor = editAnimator.getValue() ? 1f : (recordAnimator.getValue() ? 1f : this.editFactor);

    float range = MathUtils.clamp(recordFactor);
    float editRange = Math.max(range, editFactor);
    voiceVideoButtonView.setAlpha(range);
    final float close = tgx101SendClose();
    inputOverlayView.setAlpha(tgx101BarGone ? 0f : close > 0f ? 1f - tgx101Part(close, TGX101_LEFT_AT, 1f) : editRange);
    tgx101HideUnder();
    lockView.setAlpha(tgx101RoundIsFull() ? editRange * (1f - editAnimator.getFloatValue()) : editRange);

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
      if (tgx101SendClose() > 0f) updateTranslations(); // the hint goes right with the digits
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
    if (recordMode != RECORD_MODE_VIDEO_EDIT) tgx101Controls.reset(); // a pause keeps the zoom and the light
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
          tgx101DropDictation();
          tgx101Dictation = org.thunderdog.challegram.dictation.Tgx101LiveDictation.start(d -> {
            if (tgx101Card != null && tgx101Card.dictation() == d) tgx101Card.update();
          });
          Recorder.tgx101Tap = tgx101Dictation;
          if (tgx101Card != null) tgx101Card.setDictation(tgx101Dictation);
          tgx101UpdateCard();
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
        if (tgx101Dictation != null) {
          tgx101Dictation.resume(tgx101Dictation.isEdited() && tgx101Card != null ? tgx101Card.typedText() : null);
          Recorder.tgx101Tap = tgx101Dictation;
          if (tgx101Card != null) {
            tgx101Card.setEditable(false);
            tgx101Card.setKept(null); // recording again: the whole of it
          }
          if (audioPreviewView != null) audioPreviewView.tgx101OnEditChanged = null;
        }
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
      tgx101NextDual = tgx101RoundDual;
      org.thunderdog.challegram.Tgx101Diag.mark("round: resumed with " + (tgx101RoundFront ? "front" : "rear") + (tgx101RoundDual ? " and the other one" : ""));
      prepareVideoRecording();
    }
    setRecordMode(mode, true);
    // TGx101 (user 2026-10-07 16:19 «снять с паузы никак нельзя, только жестом назад»): resumed from the preview (after a
    // phone call or the pause button) there's no finger on the button — it came back as «hold, slide left to cancel» and
    // could only be left with Back. A resumed recording is a locked (hands-free) one: send, pause and delete work.
    setReleased(true, true);
    lockView.setCollapseFactor(1f);
    tgx101Birds.unhover();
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
      if (needResult && closeMode != CLOSE_MODE_SEND && !tgx101SentAsText) {
        tgx101Birds.hover(); // paused into the preview: they stay and soar until it's sent or thrown away
      } else {
        tgx101Birds.release(!needResult && !tgx101SentAsText); // TGx101 «Волна и стая»: sent (as a voice or as text) — away up; cancelled — down, red
      }
    }
    switch (currentRecording) {
      case RECORD_MODE_AUDIO:
        voiceCloseMode = closeMode;
        if (!needResult) {
          tgx101PlayTrash();
          tgx101CardExit = CARD_EXIT_TRASH;
          tgx101DropDictation();
        } else if (closeMode == CLOSE_MODE_SEND) {
          tgx101HandOverDictation(null);
        } else if (tgx101Dictation != null) {
          Recorder.tgx101Tap = null;
          tgx101Dictation.pause(); // paused into the preview: what's said is final, the text can be changed
          if (tgx101Card != null) tgx101Card.setEditable(true);
          if (audioPreviewView != null) audioPreviewView.tgx101OnEditChanged = RecordAudioVideoController.this::tgx101SyncKept;
        }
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

  private @Nullable org.thunderdog.challegram.navigation.TooltipOverlayView.TooltipInfo tgx101AttachHint;

  /** a voice heard once goes without a caption, and so does one of a secret chat */
  private boolean tgx101CanAttachText () {
    return !ChatId.isSecret(targetChatId) && obtainSelfDestructType() == null;
  }

  private void tgx101CheckAttach () {
    if (tgx101Card != null) tgx101Card.setAttachAllowed(tgx101CanAttachText());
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

  // TGx101 (user 2027-01-02, «двойной кружок», as the official app has it): the third button at the start, a button of its own
  // while recording; the camera button then changes the two over, the window is tapped for the same or dragged to a corner

  private boolean tgx101RoundDual, tgx101NextDual;

  private boolean tgx101CanDual () {
    return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && org.thunderdog.challegram.ui.camera.legacy.Tgx101DualCamera.isSupported(context);
  }

  private void tgx101SetDualLook (boolean dual, boolean animated) {
    tgx101RoundDual = dual;
    if (tgx101WindowAnimator != null) tgx101WindowAnimator.cancel();
    if (tgx101Controls != null) tgx101Controls.updateCameras(animated);
  }

  /** one of {@link Tgx101CameraSwitch}'s */
  private void tgx101PickCamera (int camera) {
    final boolean dual = camera == Tgx101CameraSwitch.BOTH;
    final boolean front = dual ? tgx101RoundFront : camera == Tgx101CameraSwitch.FRONT;
    if (recordMode == RECORD_MODE_VIDEO_EDIT) { // paused: the round goes on so
      tgx101RoundFront = front;
      tgx101SetDualLook(dual, true);
      return;
    }
    if (ownedCamera == null || recordMode != RECORD_MODE_VIDEO) return;
    if (!dual && !tgx101RoundDual) {
      ownedCamera.switchCamera();
      return;
    }
    if (!ownedCamera.getLegacyManager().tgx101ChooseCameras(dual, front)) return; // the last change isn't over
    org.thunderdog.challegram.Tgx101Diag.mark("dual round: " + (dual ? "on" : front ? "off, front" : "off, rear"));
    tgx101RoundFront = front;
    tgx101SetDualLook(dual, true);
    tgx101Controls.onCameraSwitched();
  }

  private void tgx101SwapCameras () {
    if (recordMode == RECORD_MODE_VIDEO_EDIT) { // paused: the round goes on with the other one in the large picture
      tgx101RoundFront = !tgx101RoundFront;
      tgx101Controls.playSwap();
      return;
    }
    if (ownedCamera == null || recordMode != RECORD_MODE_VIDEO || !ownedCamera.getLegacyManager().tgx101SwapDual()) return;
    tgx101RoundFront = !tgx101RoundFront;
    tgx101Controls.onCameraSwitched();
    tgx101Controls.playSwap();
  }

  private void tgx101OnDualFailed () {
    if (!tgx101RoundDual) return;
    tgx101SetDualLook(false, true);
    tgx101Controls.onCameraSwitched();
    UI.showToast(R.string.Tgx101RoundBothFailed, Toast.LENGTH_SHORT);
  }

  // the small window under the finger

  private static final float TGX101_CORNER = .46f;
  private boolean tgx101WindowHeld, tgx101WindowMoved;
  private float tgx101WindowDownX, tgx101WindowDownY, tgx101WindowFromX, tgx101WindowFromY;
  private android.animation.ValueAnimator tgx101WindowAnimator;

  private boolean tgx101OnWindowTouch (View v, MotionEvent e) {
    final Tgx101DualLayout window = tgx101RoundDual && recordMode == RECORD_MODE_VIDEO && ownedCamera != null ? ownedCamera.getLegacyManager().tgx101DualLayout() : null;
    if (window == null) {
      tgx101WindowHeld = false;
      return false;
    }
    final float radius = Math.max(1f, v.getWidth() / 2f);
    final float x = (e.getX() - v.getWidth() / 2f) / radius, y = (v.getHeight() / 2f - e.getY()) / radius;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101WindowHeld = window.isAt(x, y, Screen.dp(8f) / radius);
        if (!tgx101WindowHeld) return false;
        if (tgx101WindowAnimator != null) tgx101WindowAnimator.cancel();
        tgx101WindowMoved = false;
        tgx101WindowDownX = x;
        tgx101WindowDownY = y;
        tgx101WindowFromX = window.x();
        tgx101WindowFromY = window.y();
        v.getParent().requestDisallowInterceptTouchEvent(true);
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!tgx101WindowHeld) return false;
        if (!tgx101WindowMoved && Math.hypot(x - tgx101WindowDownX, y - tgx101WindowDownY) * radius > Screen.getTouchSlop()) tgx101WindowMoved = true;
        if (tgx101WindowMoved) window.move(tgx101WindowFromX + x - tgx101WindowDownX, tgx101WindowFromY + y - tgx101WindowDownY);
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (!tgx101WindowHeld) return false;
        tgx101WindowHeld = false;
        if (tgx101WindowMoved) {
          tgx101WindowToCorner(window);
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
          tgx101SwapCameras();
        }
        return true;
    }
    return tgx101WindowHeld;
  }

  private void tgx101WindowToCorner (Tgx101DualLayout window) {
    final float fromX = window.x(), fromY = window.y();
    final float toX = fromX >= 0f ? TGX101_CORNER : -TGX101_CORNER, toY = fromY >= 0f ? TGX101_CORNER : -TGX101_CORNER;
    final android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
    a.setDuration(240L);
    a.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    a.addUpdateListener(v -> {
      final float f = (float) v.getAnimatedValue();
      window.move(fromX + (toX - fromX) * f, fromY + (toY - fromY) * f);
    });
    tgx101WindowAnimator = a;
    a.start();
  }

  private void setupCamera (boolean isOwned) {
    ownedCamera.getManager().setPreferFrontFacingCamera(Settings.instance().tgx101RoundStartsFront() && isOwned);
    if (isOwned) tgx101RoundFront = Settings.instance().tgx101RoundStartsFront();
    if (isOwned) Settings.instance().tgx101SetRoundOneShotFront(null); // the menu's choice is for this round only
    ownedCamera.getManager().setMaxResolution(isOwned ? Settings.roundCameraMaxResolution(Settings.instance().getRoundVideoQuality()) : 0);
    ownedCamera.getLegacyManager().setNoPreviewBlur(false);
    tgx101SetDualLook(isOwned && tgx101NextDual && tgx101CanDual(), false);
    tgx101NextDual = false;
    ownedCamera.getLegacyManager().tgx101SetDual(tgx101RoundDual, isOwned ? this::tgx101OnDualFailed : null);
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

  // TGx101 (user 2026-12-11, the reference's voice input): the text dictated while recording

  private Tgx101DictationCard tgx101Card;
  private org.thunderdog.challegram.dictation.Tgx101LiveDictation tgx101Dictation;
  // what the next voice sent takes along
  private org.thunderdog.challegram.dictation.Tgx101LiveDictation tgx101SendDictation;
  private String tgx101SendTyped;
  private java.util.List<int[]> tgx101SendKept;
  private boolean tgx101CardShown;

  private static final int CARD_EXIT_FADE = 0, CARD_EXIT_TRASH = 1, CARD_EXIT_TEXT = 2;
  private int tgx101CardExit;
  private float tgx101CardOffset;
  private android.animation.ValueAnimator tgx101CardAnim;

  /**
   * (user 2026-12-11 «сильно резко поднимается… удаление пускай без пыли, но плавно, в корзинку»): the card rises out of
   * the bar fading in (as the reference's), and leaves by how the recording ended — shrinking into the trash on the
   * left, flying up as a text sent, or sinking into the bar with the voice.
   */
  private void tgx101UpdateCard () {
    if (tgx101Card == null) return;
    boolean show = tgx101Dictation != null && ((recordMode == RECORD_MODE_AUDIO && isReleased) || recordMode == RECORD_MODE_AUDIO_EDIT);
    if (show == tgx101CardShown) return;
    tgx101CardShown = show;
    if (tgx101CardAnim != null) tgx101CardAnim.cancel();
    final View card = tgx101Card;
    final int exit = tgx101CardExit;
    tgx101CardExit = CARD_EXIT_FADE;
    tgx101CardAnim = android.animation.ValueAnimator.ofFloat(0f, 1f);
    if (show) {
      card.setVisibility(View.VISIBLE);
      card.setPivotX(card.getWidth() / 2f);
      card.setPivotY(card.getHeight() > 0 ? card.getHeight() : Screen.dp(120f));
      // the card itself stands still; its text box grows out of the bar (Tgx101DictationCard.playIntro)
      card.animate().cancel(); // a fade into the can may still run
      card.setAlpha(1f);
      card.setScaleX(1f);
      card.setScaleY(1f);
      tgx101CardOffset = 0;
      tgx101PlaceCard();
      tgx101CardAnim.setDuration(1);
      tgx101Card.playIntro(Screen.dp(4f) + (inputOverlayView != null ? inputOverlayView.getHeight() * .7f : Screen.dp(34f)));
    } else {
      final float startAlpha = card.getAlpha(), startScale = card.getScaleX(), startOffset = tgx101CardOffset;
      if (exit == CARD_EXIT_TRASH) {
        // into the can (Tgx101TrashView) while its lid is open
        card.setPivotX(tgx101TrashX - card.getLeft());
        card.setPivotY(tgx101TrashY - (card.getTop() + card.getTranslationY()));
        tgx101CardAnim.setStartDelay((long) (Tgx101TrashView.DURATION * Tgx101TrashView.IN_FROM));
        tgx101CardAnim.setDuration((long) (Tgx101TrashView.DURATION * (Tgx101TrashView.IN_TO - Tgx101TrashView.IN_FROM)));
        tgx101CardAnim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f));
        // (user 2026-12-11 23:3x, filmed with the keyboard open: the card stood bright a quarter of a second while the
        // keyboard went, and faded only by the can): its fading starts at the tap, on its own, and is over in 200 ms
        card.animate().cancel();
        card.animate().alpha(0f).setStartDelay(0).setDuration(200)
          .setInterpolator(new android.view.animation.DecelerateInterpolator(1.2f)).start();
      } else if (exit == CARD_EXIT_TEXT) {
        tgx101CardAnim.setDuration(240);
        tgx101CardAnim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.2f));
      } else {
        card.setPivotY(card.getHeight());
        tgx101CardAnim.setDuration(200);
        tgx101CardAnim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.2f));
      }
      tgx101CardAnim.addUpdateListener(a -> {
        float f = (float) a.getAnimatedValue();
        float fade = f;
        if (exit == CARD_EXIT_TRASH) {
          // the alpha is the separate fade's (above, from the tap); here only the flight into the can
          float sc = startScale * (1f - .97f * f);
          card.setScaleX(sc);
          card.setScaleY(sc);
          tgx101CardOffset = startOffset;
          tgx101PlaceCard();
          return;
        }
        card.setAlpha(startAlpha * (1f - fade));
        if (exit == CARD_EXIT_TRASH) {
          float sc = startScale * (1f - .97f * f);
          card.setScaleX(sc);
          card.setScaleY(sc);
          tgx101CardOffset = startOffset;
        } else if (exit == CARD_EXIT_TEXT) {
          tgx101CardOffset = startOffset - f * Screen.dp(56f);
        } else {
          card.setScaleY(startScale * (1f - .08f * f));
          tgx101CardOffset = startOffset + f * Screen.dp(24f);
        }
        tgx101PlaceCard();
      });
      tgx101CardAnim.addListener(new android.animation.AnimatorListenerAdapter() {
        boolean cancelled;
        @Override
        public void onAnimationCancel (android.animation.Animator animation) {
          cancelled = true;
        }
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          if (cancelled || tgx101CardShown) return;
          card.setVisibility(View.GONE);
          card.setScaleX(1f);
          card.setScaleY(1f);
          tgx101CardOffset = 0;
          tgx101Card.setDictation(null);
        }
      });
      // (user 2026-12-11 «с открытой клавиатурой… текст подпрыгивает снизу»): the keyboard goes only if it was the card's
      // (user 2026-12-11 23:4x «когда клавиатура открыта и я удаляю… зачем прятать клавиатуру? пусть остаётся»): thrown away,
      // the keyboard stays — the chat's own field takes it over
      if (tgx101Card.findFocus() != null && exit == CARD_EXIT_TRASH && targetController != null && !targetController.isDestroyed()
        && targetController.tgx101FocusInput()) {
        org.thunderdog.challegram.Tgx101Diag.mark("voice delete: the keyboard stays, the chat's field has it");
      } else if (tgx101Card.findFocus() != null) {
        android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(tgx101Card.getWindowToken(), 0);
        tgx101Card.findFocus().clearFocus();
      }
    }
    tgx101CardAnim.start();
  }

  /** right above the bar, wherever the bar stands (keyboard, a quote above, the floating bar) */
  // a reply chosen while the voice goes on: its bar comes in over the field, the card and the pause button rise with it
  private int tgx101ReplyLift;

  private void tgx101LiftOverReply (MessagesController c) {
    int lift = recordingVideo ? 0 : c.tgx101ReplyBarShown();
    if (tgx101ReplyLift != lift) {
      tgx101ReplyLift = lift;
      updateLockY();
      tgx101PlaceCard();
    }
  }

  private void tgx101PlaceCard () {
    if (tgx101Card == null || inputOverlayView == null || tgx101Card.getHeight() == 0) return;
    float barTop = inputOverlayView.getTop() + inputOverlayView.getTranslationY();
    tgx101Card.setTranslationY(barTop - tgx101Card.getBottom() - Screen.dp(4f) + tgx101CardOffset - tgx101ReplyLift);

  }

  /** the card's text follows the trim of the voice in its preview */
  private void tgx101SyncKept () {
    if (tgx101Card == null || audioPreviewView == null) return;
    Tgx101VoiceEdit e = audioPreviewView.getEdit();
    if (e == null || !e.isEdited()) {
      tgx101Card.setKept(null);
      return;
    }
    java.util.ArrayList<int[]> kept = new java.util.ArrayList<>();
    for (int[] r : e.keptRanges()) kept.add(new int[] {r[0] / (Tgx101VoiceEdit.RATE / 1000), r[1] / (Tgx101VoiceEdit.RATE / 1000)});
    tgx101Card.setKept(kept);
  }

  private Tgx101TrashView tgx101Trash;
  private boolean tgx101BarGone; // thrown away: the bar itself is a fading picture in the can's view
  private float tgx101TrashX, tgx101TrashY;

  /**
   * (user 2026-12-11 «корзинка открывается, туда всё пропадает, и сверху крышка закрывается» — classic, wave and the
   * card alike): the can pops up where the bar's left end is, and the voice's waveform (in its preview) shrinks into it
   */
  /** nothing but the recording's red dot goes into the can: no preview pill, no dictation card */
  private boolean tgx101TrashDot () {
    boolean pill = audioPreviewView != null && audioPreviewView.getVisibility() == View.VISIBLE && audioPreviewView.getAlpha() > 0f;
    boolean card = tgx101Card != null && tgx101Card.getVisibility() == View.VISIBLE && tgx101Card.getAlpha() > 0f;
    return !pill && !card;
  }

  private void tgx101PlayTrash () {
    tgx101SwapThrown = true;
    if (tgx101Trash == null || inputOverlayView == null || tgx101SentAsText) return;
    tgx101TrashX = Screen.dp(46f); // where the preview's delete button stands
    tgx101TrashY = inputOverlayView.getTop() + inputOverlayView.getTranslationY() + inputOverlayView.getHeight() / 2f;
    // the bar's trash: where the can starts (it then follows the smiley's place as the field settles), hidden at once
    float startDx = 0f, startDy = 0f;
    int[] trashAt = deleteButton.getAlpha() > 0f && deleteButton.getWidth() > 0 ? Views.getLocationInWindow(deleteButton).clone() : null; // a copy: the tool hands out one shared array
    deleteButton.setAlpha(0f);
    MessagesController chat = targetController != null ? targetController : tgx101BarChat;
    if (chat != null && !chat.isDestroyed()) {
      // the chat's own bar comes back under it at once: the can takes the emoji button's place
      int[] at = chat.tgx101StepEmojiAside(tgx101TrashDot() ? Tgx101TrashView.DURATION_DOT : Tgx101TrashView.DURATION);
      if (at != null) {
        tgx101SmileyHidden = false; // the can brings it back
        int[] me = Views.getLocationInWindow(tgx101Trash);
        tgx101TrashX = at[0] - me[0];
        tgx101TrashY = at[1] - me[1];
        if (trashAt != null) {
          startDx = trashAt[0] + deleteButton.getWidth() / 2f - at[0];
          startDy = trashAt[1] + deleteButton.getHeight() / 2f - at[1];
        }
      }
    }
    // the voice's pill (in its preview) is thrown in: a snapshot, as the bar itself goes at once
    android.graphics.Bitmap shot = null;
    android.graphics.RectF from = null;
    android.graphics.RectF pill = audioPreviewView != null && audioPreviewView.getVisibility() == View.VISIBLE && audioPreviewView.getAlpha() > 0f ? audioPreviewView.tgx101PillRect() : null;
    org.thunderdog.challegram.Tgx101Diag.mark("trash: pill " + pill + ", mode " + recordMode);
    if (pill != null && pill.width() > 0 && pill.height() > 0) {
      try {
        // the wave's bar alone: the scissors beside it stay out
        shot = android.graphics.Bitmap.createBitmap((int) Math.ceil(pill.width()), (int) Math.ceil(pill.height()), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas sc = new android.graphics.Canvas(shot);
        sc.translate(-pill.left, -pill.top);
        audioPreviewView.draw(sc);
        int[] a = Views.getLocationInWindow(audioPreviewView).clone(), b = Views.getLocationInWindow(tgx101Trash);
        from = new android.graphics.RectF(pill);
        from.offset(a[0] - b[0], 0);
        // (user 2026-12-11 «удаление откуда-то сверху вниз… пусть просто исчезает, не надо чтобы сверху летела»; the clip
        // showed the pill start at the chat's header — its window place was read after the bar had moved): the pill lies in
        // the bar, on the can's own line — it only closes in sideways
        from.offsetTo(from.left, tgx101TrashY - from.height() / 2f);
      } catch (Throwable t) {
        shot = null;
        from = null;
      }
    }
    // (user 2026-12-11 «вариант 3… самый лёгкий»): the bar fades and shrinks a little where it stands, the field under it
    // shows at once — a picture of it (without what goes into the can), the bar itself is gone
    android.graphics.Bitmap barShot = null;
    android.graphics.RectF barAt = null;
    if (inputOverlayView.getWidth() > 0 && inputOverlayView.getHeight() > 0 && inputOverlayView.getAlpha() > 0f) {
      float pillAlpha = audioPreviewView != null ? audioPreviewView.getAlpha() : 0f;
      try {
        if (audioPreviewView != null) audioPreviewView.setAlpha(0f);
        barShot = android.graphics.Bitmap.createBitmap(inputOverlayView.getWidth(), inputOverlayView.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas bc = new android.graphics.Canvas(barShot);
        bc.saveLayerAlpha(0, 0, inputOverlayView.getWidth(), inputOverlayView.getHeight(), (int) (255 * inputOverlayView.getAlpha()), android.graphics.Canvas.ALL_SAVE_FLAG); // the flags form: Android 4 has no other
        if (tgx101OverlayFloating) { // a picture isn't cut by the view's outline: the wave's square corners stuck out of the capsule
          android.graphics.Path capsule = new android.graphics.Path();
          float r = Math.min(Screen.dp(18f), barShot.getHeight() / 2f);
          capsule.addRoundRect(new android.graphics.RectF(0, 0, barShot.getWidth(), barShot.getHeight()), r, r, android.graphics.Path.Direction.CW);
          bc.clipPath(capsule);
        }
        inputOverlayView.draw(bc);
        if (durationView != null && durationView.tgx101DotFirst() && durationView.getAlpha() > 0f && durationView.getVisibility() == View.VISIBLE) {
          // (2026-12-22, frames of a cancelled voice) the digits are a view of their own under this picture: its first frame
          // covered them, then they showed through it again. They go with the picture; the dot is drawn by the can
          final float x = durationView.getLeft() + durationView.getTranslationX() - inputOverlayView.getLeft() - inputOverlayView.getTranslationX();
          final float y = durationView.getTop() + durationView.getTranslationY() - inputOverlayView.getTop() - inputOverlayView.getTranslationY();
          bc.translate(x, y);
          bc.clipRect(durationView.tgx101DigitsLeft(), 0, durationView.getWidth(), durationView.getHeight());
          durationView.draw(bc);
        }
        bc.restore();
        // (user 2026-12-12 «после удаления вверху, в строке состояния, что-то мигает белым»): a copy — the tool hands out one
        // shared array, so a and b were the same and the bar's picture was drawn at the screen's top-left corner
        int[] a = Views.getLocationInWindow(inputOverlayView).clone(), b = Views.getLocationInWindow(tgx101Trash);
        barAt = new android.graphics.RectF(a[0] - b[0], a[1] - b[1], a[0] - b[0] + inputOverlayView.getWidth(), a[1] - b[1] + inputOverlayView.getHeight());
      } catch (Throwable t) {
        barShot = null;
        barAt = null;
      } finally {
        if (audioPreviewView != null) audioPreviewView.setAlpha(pillAlpha);
      }
    }
    if (barShot != null) {
      tgx101BarGone = true;
      tgx101PillThrown = shot != null; // the wave runs into the can over the hint's place: the hint waits for it
      inputOverlayView.setAlpha(0f);
      if (durationView != null) updateDuration(); // its digits are in the picture
      tgx101HideUnder();
    }
    tgx101Trash.setBar(barShot, barAt);
    final MessagesController anchorChat = chat;
    // (user 2026-12-21 «корзинка превращается в смайлик, а смайлик уезжает вниз, не по центру»): the can goes from the bar's
    // trash to the smiley's place instead of jumping there. (A start measured far off, 2026-12-11 19:50 clip, was the shared
    // array of the location tool; such a one is still not taken)
    final boolean near = Math.abs(startDx) <= Screen.dp(96f) && Math.abs(startDy) <= Screen.dp(24f);
    tgx101Trash.setStart(near ? startDx : 0f, near ? startDy : 0f);
    tgx101Trash.setSmileyScale(chat != null && !chat.isDestroyed() ? chat.tgx101EmojiScale() : 1f, trashAt != null);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      final float barMiddle = inputOverlayView.getTop() + inputOverlayView.getTranslationY() + inputOverlayView.getHeight() / 2f;
      org.thunderdog.challegram.Tgx101Diag.mark("trash: starts " + startDx + "," + startDy + " px off the smiley at " + tgx101TrashX + "," + tgx101TrashY + ", bar's middle " + barMiddle);
      UI.post(() -> {
        int[] e = anchorChat != null && !anchorChat.isDestroyed() ? anchorChat.tgx101EmojiCenter() : null;
        if (e != null) org.thunderdog.challegram.Tgx101Diag.mark("trash: ended at " + tgx101Trash.lastPlace() + ", the smiley at " + e[0] + "," + e[1] + ", " + anchorChat.tgx101EmojiState());
      }, Tgx101TrashView.DURATION + 150);
    }
    final boolean dot = shot == null && tgx101TrashDot();
    tgx101Trash.play(tgx101TrashX, tgx101TrashY, shot, from, out -> {
      if (anchorChat == null || anchorChat.isDestroyed()) return false;
      int[] e = anchorChat.tgx101EmojiCenter();
      if (e == null) return false;
      int[] me = Views.getLocationInWindow(tgx101Trash);
      out[0] = e[0] - me[0];
      out[1] = e[1] - me[1];
      return true;
    }, dot);
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
  }

  private void tgx101DropDictation () {
    org.thunderdog.challegram.dictation.Tgx101LiveDictation d = tgx101Dictation;
    tgx101Dictation = null;
    Recorder.tgx101Tap = null;
    if (d != null) d.cancel();
    tgx101UpdateCard();
    tgx101CardExit = CARD_EXIT_FADE;
  }

  /** the voice is being sent: its dictation goes along (see sendAudioNote) */
  private void tgx101HandOverDictation (@Nullable java.util.List<int[]> keptMs) {
    org.thunderdog.challegram.dictation.Tgx101LiveDictation d = tgx101Dictation;
    tgx101Dictation = null;
    Recorder.tgx101Tap = null;
    if (tgx101SendDictation != null) tgx101SendDictation.cancel();
    tgx101SendDictation = d;
    tgx101SendTyped = null;
    tgx101SendKept = keptMs;
    tgx101SendAttached = d != null && tgx101Card != null && tgx101CanAttachText() ? tgx101Card.textToAttach() : null;
    if (d != null) {
      d.pause();
      if (d.isEdited() && tgx101Card != null) tgx101SendTyped = tgx101Card.typedText();
    }
    tgx101UpdateCard();
  }

  /** «Send» on the card: the text goes instead of the voice, the recording is thrown away */
  private void tgx101SendAsText (String text) {
    if (!hasValidOutputTarget() || text.isEmpty()) return;
    targetController.pickDateOrProceed(Td.newSendOptions(), (modifiedSendOptions, disableMarkdown) -> {
      long chatId = targetController.getChatId();
      MessagesController.ReplyInfo replyInfo = targetController.obtainReplyTo();
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = targetController.getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(modifiedSendOptions, targetController.getInputSuggestedPostInfo(replyInfo), targetController.obtainSilentMode());
      tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, new TdApi.InputMessageText(new TdApi.FormattedText(text, new TdApi.TextEntity[0]), null, false), null);
      org.thunderdog.challegram.Tgx101Diag.mark("dictation: sent as text, " + text.length() + " chars");
    });
    tgx101CardExit = CARD_EXIT_TEXT;
    tgx101DropDictation();
    // (user 2026-12-11 «голосовое удаляется в корзину вместе с птичками, а текст уходит — здесь нужна другая логика»):
    // the voice isn't thrown away, it became the text — no trash, and the birds fly off as with a sent voice
    tgx101SentAsText = true;
    try {
      if (recordMode == RECORD_MODE_AUDIO_EDIT) {
        closeAudioEditMode(null);
      } else {
        stopRecording(CLOSE_MODE_CANCEL, false);
      }
    } finally {
      tgx101SentAsText = false;
    }
  }

  private boolean tgx101SentAsText;
  private @Nullable String tgx101SendAttached; // see Tgx101DictationCard.textToAttach

  private void sendAudioNote (TdApi.InputMessageVoiceNote voiceNote, TdApi.MessageSendOptions initialSendOptions) {
    org.thunderdog.challegram.Tgx101FrameTrace.start(context, "voice"); // (user 2026-10-30, a blink after sending a voice at 11:52) diagnostics builds: the first frames
    final org.thunderdog.challegram.dictation.Tgx101LiveDictation dictation = tgx101SendDictation;
    final String typed = tgx101SendTyped;
    final java.util.List<int[]> kept = tgx101SendKept;
    final String attached = tgx101SendAttached;
    tgx101SendAttached = null;
    tgx101SendDictation = null;
    tgx101SendTyped = null;
    tgx101SendKept = null;
    if (dictation != null && !hasValidOutputTarget()) dictation.cancel();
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
        if (dictation != null && attached != null) {
          // the last words first: the caption goes with the voice
          dictation.whenFinished(() -> {
            final String text = attached.isEmpty() ? dictation.textFor(kept) : attached;
            dictation.cancel();
            final boolean fits = text.codePointCount(0, text.length()) <= tdlib.maxCaptionLength();
            if (fits && !text.isEmpty()) voiceNote.caption = new TdApi.FormattedText(text, new TdApi.TextEntity[0]);
            tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, voiceNote, fits ? null : message -> tdlib.tgx101AfterSent(message, () -> {
              for (TdApi.InputMessageContent part : TD.explodeText(new TdApi.InputMessageText(new TdApi.FormattedText(text, new TdApi.TextEntity[0]), null, false), tdlib.maxMessageTextLength())) {
                tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, part);
              }
            }));
            org.thunderdog.challegram.Tgx101Diag.mark("voice: sent with its text, " + text.length() + " chars" + (fits ? "" : ", too long for a caption: right after it"));
          });
          return;
        }
        if (dictation != null) {
          // (user 2026-12-11 «текст подпрыгивает снизу»): the text is there before the bubble is drawn, not a moment after
          String now = typed != null ? typed : dictation.textFor(kept);
          if (!now.isEmpty()) org.thunderdog.challegram.data.Tgx101Transcription.expectDictated(tdlib, chatId, voiceNote.voiceNote.duration, now);
        }
        tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, voiceNote, dictation == null ? null : message -> {
          // the voice's text is under it at once (the session's last words come within a moment)
          if (message == null) {
            dictation.cancel();
            return;
          }
          dictation.whenFinished(() -> {
            String text = typed != null ? typed : dictation.textFor(kept);
            dictation.cancel();
            if (!text.isEmpty()) org.thunderdog.challegram.data.Tgx101Transcription.putDictated(tdlib, message.chatId, message.id, text);
          });
        });
      });
    } else if (dictation != null) {
      dictation.cancel();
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
    tgx101Birds.release(initialSendOptions == null && !tgx101SentAsText); // the soaring birds: sent — away up, deleted — down
    if (initialSendOptions != null) {
      // the text goes with the voice: a trimmed / cut one keeps the words said in what's left (unless the text was changed)
      java.util.ArrayList<int[]> keptMs = null;
      if (tgx101Edit != null && tgx101Edit.isEdited()) {
        keptMs = new java.util.ArrayList<>();
        for (int[] r : tgx101Edit.keptRanges()) keptMs.add(new int[] {r[0] / (Tgx101VoiceEdit.RATE / 1000), r[1] / (Tgx101VoiceEdit.RATE / 1000)});
      }
      tgx101HandOverDictation(keptMs);
    } else {
      tgx101PlayTrash();
      tgx101CardExit = CARD_EXIT_TRASH;
      tgx101DropDictation();
    }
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
