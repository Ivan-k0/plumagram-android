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
 * File created on 10/11/2017
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Destroyable;

public class VoiceVideoButtonView extends View implements FactorAnimator.Target, Settings.VideoModePreferenceListener, Destroyable, TooltipOverlayView.LocationProvider {
  private boolean hasTouchControls;

  private Drawable sendIcon;
  private boolean tgx101Plane;
  private final Drawable micIcon, videoIcon, searchIcon;

  public VoiceVideoButtonView (Context context) {
    super(context);
    sendIcon = Drawables.get(getResources(), R.drawable.tgx101_send_field_24); // TGx101: the field's nib, a size up
    tgx101Plane = Settings.instance().tgx101SendPlane();
    micIcon = Drawables.get(getResources(), R.drawable.deproko_baseline_msg_voice_24);
    videoIcon = Drawables.get(getResources(), R.drawable.deproko_baseline_msg_video_24);
    searchIcon = Drawables.get(getResources(), R.drawable.baseline_search_24);
    setInVideoMode(Settings.instance().preferVideoMode(), false);
  }

  @Override
  public void getTargetBounds (View targetView, Rect outRect) {
    outRect.top += Screen.dp(8f);
    outRect.bottom -= Screen.dp(8f);
  }

  public void setHasTouchControls (boolean hasTouchControls) {
    if (this.hasTouchControls != hasTouchControls) {
      this.hasTouchControls = hasTouchControls;
      if (hasTouchControls) {
        Settings.instance().addVideoPreferenceChangeListener(this);
      } else {
        Settings.instance().removeVideoPreferenceChangeListener(this);
      }
      invalidate();
    }
  }

  private static final int ANIMATOR_VIDEO_MODE = 0, ANIMATOR_SEARCH_MODE = 1;
  private Paint tgx101RingPaint;

  private final BoolAnimator inVideoMode = new BoolAnimator(ANIMATOR_VIDEO_MODE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l);
  private final BoolAnimator inSearchMode = new BoolAnimator(ANIMATOR_SEARCH_MODE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  @Override
  public void onPreferVideoModeChanged (boolean preferVideoMode) {
    setInVideoMode(preferVideoMode, hasTouchControls);
  }

  public void setInVideoMode (boolean inVideoMode, boolean animated) {
    // (user 2026-12-18 «смотри анимацию у эталона смены значка голосового и кружка»): the icon shrinks into a turning ring
    // and the other one opens out of it, ~340 ms as seen, whatever the system's animation speed
    // (user 2026-12-23): with the paper plane chosen — the old change, one pushes the other down
    if (Settings.instance().tgx101SendPlane()) {
      this.inVideoMode.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      this.inVideoMode.setDuration(120l);
      this.inVideoMode.setValue(inVideoMode, animated);
      return;
    }
    float durationScale = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? android.animation.ValueAnimator.getDurationScale() : 1f; // Android 8+ only
    this.inVideoMode.setInterpolator(AnimatorUtils.LINEAR_INTERPOLATOR);
    this.inVideoMode.setDuration(durationScale > 0f && durationScale < 1f ? Math.round(340 / durationScale) : 340);
    this.inVideoMode.setValue(inVideoMode, animated);
  }

  public void setInSearchMode (boolean inSearchMode, boolean animated) {
    this.inSearchMode.setValue(inSearchMode, animated);
  }

  private float sendFactor;

  public void setSendFactor (float factor) {
    if (this.sendFactor != factor) {
      this.sendFactor = factor;
      invalidate();
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    invalidate();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  @Override
  public void performDestroy () {
    Settings.instance().removeVideoPreferenceChangeListener(this);
  }

  private Paint paint;

  // TGx101 (user 2026-10-23 «микрофон в цвет стрелки отправки, как и курсор»): one colour for the mic, the send arrow
  // and the cursor — the send arrow's, following the theme (it was a fixed dusty blue)
  private Paint tgx101MicPaint;

  private boolean tgx101Square;

  /** TGx101 (approved mockup «Поле ввода — классика», variant Б): the mic white on a rounded square of the send colour */
  public void setTgx101Square (boolean square) {
    if (this.tgx101Square != square) {
      this.tgx101Square = square;
      invalidate();
    }
  }

  private Paint getTgx101MicPaint () {
    int color = tgx101Square ? 0xffffffff : Theme.chatSendButtonColor();
    if (tgx101MicPaint == null || tgx101MicPaint.getColor() != color) {
      tgx101MicPaint = Paints.createPorterDuffPaint(tgx101MicPaint, color);
    }
    return tgx101MicPaint;
  }

  private Paint getIconPaint () {
    int color = Theme.getColor(ColorId.circleButtonRegularIcon);
    if (paint == null || paint.getColor() != color)
      paint = Paints.createPorterDuffPaint(paint, color);
    return paint;
  }

  private static final float TGX101_MIC_SCALE = 1.12f;

  private float tgx101SendMorph;
  private boolean tgx101SendMorphUp;

  /** (user 2026-12-18 «чтобы все 3 иконки вырастали из друг друга»): 0 → 0.5 the icon goes into the ring the feather grows out of */
  public void tgx101SetSendMorph (float morph) {
    if (this.tgx101SendMorph != morph) {
      this.tgx101SendMorphUp = morph > this.tgx101SendMorph;
      this.tgx101SendMorph = morph;
      invalidate();
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    final float morph = tgx101SendMorph;
    if (morph >= .5f) return;
    if (morph > 0f) {
      float k = AnimatorUtils.ACCELERATE_INTERPOLATOR.getInterpolation(morph * 2f);
      final int cx = getPaddingLeft() + (getMeasuredWidth() - getPaddingLeft() - getPaddingRight()) / 2;
      final int cy = getMeasuredHeight() / 2;
      int saved = c.saveLayerAlpha(0, 0, getMeasuredWidth(), getMeasuredHeight(), (int) (255f * (1f - k)), Canvas.ALL_SAVE_FLAG);
      c.rotate(-100f * k, cx, cy);
      // the spring only when the mic comes back; going, it only shrinks
      float grow = tgx101SendMorphUp ? 1f - .65f * morph * 2f : .35f + .65f * org.thunderdog.challegram.widget.SendButton.TGX101_GROW.getInterpolation(1f - morph * 2f);
      c.scale(grow, grow, cx, cy);
      tgx101DrawIcon(c);
      c.restoreToCount(saved);
      return;
    }
    tgx101DrawIcon(c);
  }

  private void tgx101DrawIcon (Canvas c) {
    final int viewWidth = getMeasuredWidth();
    final int viewHeight = getMeasuredHeight();
    final int cx = getPaddingLeft() + (viewWidth - getPaddingLeft() - getPaddingRight()) / 2;
    final int cy = viewHeight / 2;
    final float videoFactor = inVideoMode.getFloatValue();
    final float searchFactor = inSearchMode.getFloatValue();

    if (tgx101Square && hasTouchControls) {
      org.thunderdog.challegram.widget.SendButton.tgx101DrawSquare(c, cx, cy, (1f - sendFactor) * (1f - searchFactor));
    }
    final Paint paint = hasTouchControls ? getTgx101MicPaint() : getIconPaint();
    final int savedAlpha = paint.getAlpha();
    final float generalFactor = (1f - sendFactor);
    if (generalFactor > 0f) {
      float alpha = generalFactor * (1f - searchFactor);
      if (alpha > 0f) {
        // TGx101 (user 2026-12-07 «иконку голосового можем тоже немножечко увеличить»): the field's microphone a bit larger
        final float scale = (Config.DEFAULT_ICON_SWITCH_SCALE + (1f - Config.DEFAULT_ICON_SWITCH_SCALE) * (1f - searchFactor)) * (hasTouchControls ? TGX101_MIC_SCALE : 1f);
        if (scale != 1f) {
          c.save();
          c.scale(scale, scale, cx, cy);
        }

        if (Settings.instance().tgx101SendPlane()) {
          final int way = cy + videoIcon.getMinimumHeight() / 2;
          paint.setAlpha((int) ((float) savedAlpha * (1f - videoFactor) * alpha));
          Drawables.drawCentered(c, micIcon, cx, (int) (cy + way * videoFactor), paint);
          paint.setAlpha((int) ((float) savedAlpha * videoFactor * alpha));
          Drawables.drawCentered(c, videoIcon, cx, (int) (cy - way * (1f - videoFactor)), paint);
        } else {
        // (user 2026-12-18, the reference): mic → a turning ring → camera, and back the same way
        final float out = videoFactor < .5f ? videoFactor * 2f : 0f;   // the mic going into the ring
        final float in = videoFactor > .5f ? (videoFactor - .5f) * 2f : 0f; // the camera coming out of it
        final float turn = -200f + 400f * videoFactor;
        if (videoFactor < .5f) {
          float k = AnimatorUtils.ACCELERATE_INTERPOLATOR.getInterpolation(out);
          c.save();
          c.rotate(turn * k * .5f, cx, cy);
          float grow = inVideoMode.getValue() ? 1f - .65f * out : .35f + .65f * org.thunderdog.challegram.widget.SendButton.TGX101_GROW.getInterpolation(1f - out);
          c.scale(grow, grow, cx, cy);
          paint.setAlpha((int) ((float) savedAlpha * (1f - k) * alpha));
          Drawables.drawCentered(c, micIcon, cx, cy, paint);
          c.restore();
        }
        if (videoFactor > .5f) {
          float k = AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(in);
          c.save();
          c.rotate(turn * (1f - k) * .5f, cx, cy);
          float grow = .35f + .65f * (inVideoMode.getValue() ? org.thunderdog.challegram.widget.SendButton.TGX101_GROW.getInterpolation(in) : in);
          c.scale(grow, grow, cx, cy);
          paint.setAlpha((int) ((float) savedAlpha * k * alpha));
          Drawables.drawCentered(c, videoIcon, cx, cy, paint);
          c.restore();
        }
        final float ring = 1f - Math.abs(videoFactor * 2f - 1f);
        if (ring > 0f) {
          if (tgx101RingPaint == null) {
            tgx101RingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            tgx101RingPaint.setStyle(Paint.Style.STROKE);
            tgx101RingPaint.setStrokeCap(Paint.Cap.ROUND);
          }
          tgx101RingPaint.setStrokeWidth(Screen.dp(2f));
          int color = hasTouchControls ? (tgx101Square ? 0xffffffff : Theme.chatSendButtonColor()) : Theme.getColor(ColorId.circleButtonRegularIcon);
          tgx101RingPaint.setColor(ColorUtils.alphaColor(org.thunderdog.challegram.widget.SendButton.tgx101RingAlpha(ring, inVideoMode.getValue() == videoFactor > .5f) * alpha, tgx101Square ? color : org.thunderdog.challegram.widget.SendButton.tgx101RingColor(color, ring)));
          float r = Screen.dp(4.5f + 3f * ring);
          android.graphics.RectF rect = Paints.getRectF();
          rect.set(cx - r, cy - r, cx + r, cy + r);
          c.drawArc(rect, turn * 1.5f - 90f, 300f, false, tgx101RingPaint);
        }
        }

        if (scale != 1f) {
          c.restore();
        }
      }
      alpha = generalFactor * searchFactor;
      if (alpha > 0f) {
        final float scale = Config.DEFAULT_ICON_SWITCH_SCALE + (1f - Config.DEFAULT_ICON_SWITCH_SCALE) * searchFactor;
        if (scale != 1f) {
          c.save();
          c.scale(scale, scale, cx, cy);
        }

        paint.setAlpha((int) ((float) savedAlpha * alpha));
        Drawables.drawCentered(c, searchIcon, cx, cy, paint);

        if (scale != 1f) {
          c.restore();
        }
      }
    }

    if (tgx101Plane != Settings.instance().tgx101SendPlane()) {
      tgx101Plane = !tgx101Plane;
      sendIcon = Drawables.get(getResources(), R.drawable.tgx101_send_field_24);
    }
    paint.setAlpha((int) ((float) savedAlpha * sendFactor));
    Drawables.drawCentered(c, sendIcon, cx, cy, paint);

    paint.setAlpha(savedAlpha);
  }

  private float trackDownX, trackDownY;

  private boolean inLongTap;

  private boolean draggingUp, draggingLeft;

  private boolean isDown;

  private void setIsDown (boolean isDown) {
    if (this.isDown != isDown) {
      this.isDown = isDown;
      if (isDown) {
        scheduleLongTap();
      } else {
        cancelLongTap();
      }
    }
  }

  private CancellableRunnable scheduledLongTap;

  private void scheduleLongTap () {
    cancelLongTap();
    scheduledLongTap = new CancellableRunnable() {
      @Override
      public void act () {
        if (scheduledLongTap == this) {
          setInLongTap(true, false);
          scheduledLongTap = null;
        }
      }
    };
    postDelayed(scheduledLongTap, 120l);
  }

  private void cancelLongTap () {
    if (scheduledLongTap != null) {
      scheduledLongTap.cancel();
      scheduledLongTap = null;
    }
  }

  private void setInLongTap (boolean inLongTap, boolean byCancel) {
    if (this.inLongTap != inLongTap) {
      boolean success;
      if (inLongTap && inVideoMode.getValue() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101RoundAskCamera()) {
        // TGx101 (user 2026-10-20, photo «Front Camera / Rear Camera»): which camera — asked each round; the choice
        // starts it hands-free
        tgx101AskCamera();
        cancelLongTap = true;
        setIsDown(false);
        return;
      }
      if (inLongTap) {
        success = UI.getContext(getContext()).getRecordAudioVideoController().startRecording(this, false);
      } else {
        if (!cancelLongTap) {
          UI.getContext(getContext()).getRecordAudioVideoController().finishRecording(byCancel);
        }
        success = true;
      }
      if (success) {
        this.inLongTap = inLongTap;
      } else if (inLongTap) {
        setIsDown(false);
      }
    }
  }

  private Tgx101RoundCameraPills tgx101Pills;

  private void tgx101ArrowHidden (boolean hidden) {
    org.thunderdog.challegram.navigation.ViewController<?> c = UI.getCurrentStackItem(getContext());
    if (c instanceof org.thunderdog.challegram.ui.MessagesController) {
      ((org.thunderdog.challegram.ui.MessagesController) c).tgx101SetCameraPick(hidden);
    }
  }

  private void tgx101AskCamera () {
    // TGx101 (user 2026-11-25, variant А): pills above the button — the finger slides to one and lets go
    if (tgx101Pills != null && !tgx101Pills.isFinished()) tgx101Pills.dismiss();
    tgx101ArrowHidden(true);
    tgx101Pills = Tgx101RoundCameraPills.show(this, new Tgx101RoundCameraPills.Callback() {
      @Override
      public void onPicked (boolean front) {
        tgx101Pills = null;
        tgx101ArrowHidden(false); // the recording keeps it hidden from here
        org.thunderdog.challegram.Tgx101Diag.mark("round: camera picked " + (front ? "front" : "rear"));
        UI.getContext(getContext()).getRecordAudioVideoController().tgx101StartRoundWithCamera(VoiceVideoButtonView.this, front);
      }

      @Override
      public void onDismissed () {
        tgx101Pills = null;
        tgx101ArrowHidden(false);
        org.thunderdog.challegram.Tgx101Diag.mark("round: camera pills closed");
      }
    });
  }

  private void performTap () {
    ViewUtils.onClick(this);
    Settings.instance().setPreferVideoMode(!inVideoMode.getValue());
  }

  private void checkDraggingCircle () {
    boolean isDragging = draggingUp && isDown;
    UI.getContext(getContext()).getRecordAudioVideoController().setApplyVerticalDrag(isDragging);
  }

  private boolean cancelLongTap;

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (!hasTouchControls) {
      return false;// e.getAction() != MotionEvent.ACTION_DOWN || (getAlpha() > 0f && getVisibility() == View.VISIBLE);
    }

    if (tgx101Pills != null && e.getAction() != MotionEvent.ACTION_DOWN && tgx101Pills.onAnchorTouch(e)) {
      return true;
    }

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        trackDownX = e.getX();
        trackDownY = e.getY();
        draggingLeft = draggingUp = false;
        cancelLongTap = false;

        setIsDown(true);
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (isDown) {
          float x = e.getX();
          float y = e.getY();
          if (inLongTap && !(cancelLongTap || (cancelLongTap = !UI.getContext(getContext()).getRecordAudioVideoController().isOpen()))) {
            float diffX = Math.max(0f, (trackDownX - x));
            float diffY = Math.max(0f, (trackDownY - y));
            boolean draggingUp = diffY >= Screen.getTouchSlop() && diffY >= diffX - Screen.getTouchSlop();
            boolean draggingLeft = diffX >= Screen.getTouchSlop() && !draggingUp;
            if (!draggingLeft && !draggingUp) {
              draggingLeft = this.draggingLeft;
              draggingUp = this.draggingUp;
            }
            if (draggingLeft || draggingUp) {
              if (!this.draggingLeft && !this.draggingUp) {
                trackDownX = x;
                trackDownY = y;
                diffX = diffY = 0;
              }
              this.draggingLeft = draggingLeft;
              this.draggingUp = draggingUp;
              checkDraggingCircle();
              if (!UI.getContext(getContext()).getRecordAudioVideoController().setTranslations(-diffX, -diffY)) {
                cancelLongTap = true;
              }
            }
          } else {
            trackDownX = x;
            trackDownY = y;
          }
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (isDown) {
          if (inLongTap) {
            setInLongTap(false, false);
          } else {
            performTap();
          }
          setIsDown(false);
        }
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (isDown) {
          setInLongTap(false, true);
          setIsDown(false);
        }
        break;
      }
    }

    return true;
  }
}
