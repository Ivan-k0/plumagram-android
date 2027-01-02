/*
 * This file is a part of PlumaGram, a fork of Telegram X
 * Distributed under the GNU General Public License v3.0
 */
package org.thunderdog.challegram.player;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2027-01-02, mockup «Кружок: камеры под зумом», 1): which camera shoots the round — rear on the left, front on
 * the right, both in the middle. An accent drop flows to the one in use; with both it takes in the whole bar, and the button
 * in its middle changes the two over. Drawn by the zoom bar, which also owns the touch: a tap is for here, a hold or a drag zooms.
 */
final class Tgx101CameraSwitch {
  static final int REAR = 0, BOTH = 1, FRONT = 2;
  static final int HEIGHT = 48;
  private static final float SLOT = 56f, PAD = 4f;
  private static final long FLOW_MS = 340;

  final RectF rect = new RectF();
  private final View view;
  private final Drawable rearIcon, bothIcon, frontIcon, swapIcon;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF drop = new RectF();

  private boolean canBoth;
  private int camera = FRONT;
  // the drop's sides, measured from the bar's middle in its halves (−1…1), and how much the two are one
  private float left, right, joined;
  private float fromLeft, fromRight, fromJoined;
  private float flow = 1f, turn;
  private ValueAnimator flowAnimator, turnAnimator;

  Tgx101CameraSwitch (View view) {
    this.view = view;
    this.rearIcon = Drawables.get(view.getResources(), R.drawable.tgx101_o_landscape_24);
    this.bothIcon = Drawables.get(view.getResources(), R.drawable.tgx101_o_both_cameras_24);
    this.frontIcon = Drawables.get(view.getResources(), R.drawable.tgx101_o_face_24);
    this.swapIcon = Drawables.get(view.getResources(), R.drawable.baseline_swap_horiz_18);
    settle();
  }

  private int slots () {
    return canBoth ? 3 : 2;
  }

  private float slotLeft (int camera) {
    if (camera == BOTH) return -1f;
    return camera == REAR ? -1f : 1f - 2f / slots();
  }

  private float slotRight (int camera) {
    if (camera == BOTH) return 1f;
    return camera == REAR ? -1f + 2f / slots() : 1f;
  }

  private void settle () {
    flow = 1f;
    left = slotLeft(camera);
    right = slotRight(camera);
    joined = camera == BOTH ? 1f : 0f;
  }

  int camera () {
    return camera;
  }

  void set (int camera, boolean canBoth, boolean animated) {
    boolean sameSlots = this.canBoth == canBoth;
    if (sameSlots && this.camera == camera && (animated || flow == 1f)) return;
    this.canBoth = canBoth;
    this.camera = camera;
    if (flowAnimator != null) flowAnimator.cancel();
    float scale = U.getAnimationScale(view.getContext());
    if (!animated || !sameSlots || scale <= 0f) {
      settle();
      view.invalidate();
      return;
    }
    fromLeft = left;
    fromRight = right;
    fromJoined = joined;
    flow = 0f;
    flowAnimator = ValueAnimator.ofFloat(0f, 1f);
    flowAnimator.setDuration((long) (FLOW_MS / scale));
    flowAnimator.setInterpolator(null);
    flowAnimator.addUpdateListener(a -> {
      flow = (float) a.getAnimatedValue();
      float toLeft = slotLeft(this.camera), toRight = slotRight(this.camera);
      // the side in front runs ahead, the one behind is pulled after it
      boolean toTheRight = toLeft + toRight > fromLeft + fromRight;
      left = fromLeft + (toLeft - fromLeft) * (toTheRight ? late(flow) : early(flow));
      right = fromRight + (toRight - fromRight) * (toTheRight ? early(flow) : late(flow));
      joined = fromJoined + ((this.camera == BOTH ? 1f : 0f) - fromJoined) * ease(flow);
      view.invalidate();
    });
    flowAnimator.start();
  }

  /** the two changed places */
  void playSwap () {
    if (turnAnimator != null) turnAnimator.cancel();
    float scale = U.getAnimationScale(view.getContext());
    if (scale <= 0f) return;
    turnAnimator = ValueAnimator.ofFloat(0f, 180f); // the sign looks the same upside down
    turnAnimator.setDuration((long) (Tgx101DualLayout.SWAP_MS / scale));
    turnAnimator.addUpdateListener(a -> {
      turn = (float) a.getAnimatedValue();
      view.invalidate();
    });
    turnAnimator.start();
  }

  private static float ease (float t) {
    return t * t * (3f - 2f * t);
  }

  private static float early (float t) {
    float r = 1f - Math.min(1f, t / .7f);
    return 1f - r * r * r;
  }

  private static float late (float t) {
    return ease(Math.max(0f, (t - .2f) / .8f));
  }

  void layout (float cx, float top) {
    float half = Screen.dp(SLOT) * slots() / 2f + Screen.dp(PAD);
    rect.set(cx - half, top, cx + half, top + Screen.dp(HEIGHT));
  }

  /** what a tap at this x picks; {@link #BOTH} again, when both are on, changes them over */
  int at (float x) {
    int slot = (int) ((x - rect.left) / (rect.width() / slots()));
    if (slot <= 0) return REAR;
    return slot >= slots() - 1 ? FRONT : BOTH;
  }

  void slotBounds (int camera, RectF out) {
    float w = rect.width() / slots();
    int i = camera == REAR ? 0 : camera == BOTH ? 1 : slots() - 1;
    out.set(rect.left + w * i, rect.top, rect.left + w * (i + 1), rect.bottom);
  }

  boolean canBoth () {
    return canBoth;
  }

  /** {@code alpha}: of what is on the plate; the plate itself stays solid, or the chat would show through it */
  void draw (Canvas c, float alpha) {
    if (alpha <= 0f) return;
    ZoomPlate.draw(c, rect, paint, 1f);

    final int accent = Theme.getColor(ColorId.circleButtonRegular), onAccent = Theme.getColor(ColorId.circleButtonRegularIcon);
    final float pad = Screen.dp(PAD), cx = rect.centerX(), cy = rect.centerY();
    final float half = rect.width() / 2f - pad;
    // thinner while it stretches, as a drop is
    final float thin = flow < 1f ? Screen.dp(3f) * (float) Math.sin(Math.PI * flow) : 0f;
    drop.set(cx + half * left, rect.top + pad + thin, cx + half * right, rect.bottom - pad - thin);
    final float radius = Math.min(drop.height() / 2f, Screen.dp(ZoomPlate.RADIUS - PAD) + thin);
    paint.setColor(ColorUtils.alphaColor(alpha, accent));
    c.drawRoundRect(drop, radius, radius, paint);

    final float slot = half * 2f / slots();
    final float side = canBoth ? slot - Screen.dp(6f) * joined : slot / 2f;
    icon(c, rearIcon, cx - side, cy, 1f, alpha, onAccent);
    icon(c, frontIcon, cx + side, cy, 1f, alpha, onAccent);
    if (canBoth) {
      if (joined < 1f) icon(c, bothIcon, cx, cy, 1f - .4f * joined, alpha * (1f - joined), onAccent);
      if (joined > 0f) {
        final int save = c.save();
        c.scale(joined, joined, cx, cy);
        paint.setColor(ColorUtils.alphaColor(alpha * joined, onAccent));
        c.drawCircle(cx, cy, Screen.dp(14f), paint);
        c.rotate(turn, cx, cy);
        Drawables.draw(c, swapIcon, cx - swapIcon.getMinimumWidth() / 2f, cy - swapIcon.getMinimumHeight() / 2f, Paints.getPorterDuffPaint(ColorUtils.alphaColor(alpha * joined, accent)));
        c.restoreToCount(save);
      }
    }
  }

  private void icon (Canvas c, Drawable icon, float x, float y, float scale, float alpha, int onAccent) {
    // lit as far as the drop is under it
    float reach = Screen.dp(10f);
    float lit = Math.max(0f, Math.min(1f, Math.min(x + reach - drop.left, drop.right - x + reach) / (reach * 2f)));
    int color = ColorUtils.alphaColor(alpha, ColorUtils.fromToArgb(Theme.iconColor(), onAccent, lit));
    final int save = c.save();
    c.scale(scale, scale, x, y);
    Drawables.draw(c, icon, x - icon.getMinimumWidth() / 2f, y - icon.getMinimumHeight() / 2f, Paints.getPorterDuffPaint(color));
    c.restoreToCount(save);
  }

  /** the ground of both bars under the round: the input field's corners, the menus' line */
  static final class ZoomPlate {
    static final float RADIUS = 18f;

    static void draw (Canvas c, RectF rect, Paint paint, float alpha) {
      final float radius = Math.min(rect.height() / 2f, Screen.dp(RADIUS));
      paint.setColor(ColorUtils.alphaColor(alpha, 0x33000000));
      c.drawRoundRect(Tgx101RoundControls.tgx101Rect(rect.left, rect.top + Screen.dp(2f), rect.right, rect.bottom + Screen.dp(2f)), radius, radius, paint);
      paint.setColor(ColorUtils.alphaColor(alpha, RecordLockView.tgx101Surface()));
      c.drawRoundRect(rect, radius, radius, paint);
      final float edge = Theme.tgx101WindowEdgeWidth() / 2f;
      c.drawRoundRect(Tgx101RoundControls.tgx101Rect(rect.left + edge, rect.top + edge, rect.right - edge, rect.bottom - edge), radius - edge, radius - edge, Paints.strokeSmallPaint(ColorUtils.alphaColor(alpha, Theme.tgx101WindowEdge(Theme.isDark()))));
    }
  }
}
