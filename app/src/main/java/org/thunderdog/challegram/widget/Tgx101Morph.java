/*
 * This file is a part of PlumaGram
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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-31 «надо, чтобы одно меню входило в другое, а не сворачивалось одно и появлялось другое… на месте старого
 * появляется новое»): a menu whose choice opens a card turns into that card. The menu's corner stays where it is, its sheet grows
 * or shrinks to the card's size, the old rows give way to the new ones. One sheet is drawn all the way, there is nothing to blink.
 *
 * The menu offers itself around its choice ({@link #offer}, {@link #settle}); a card that opens in between takes it
 * ({@link #take}) and starts from it ({@link #start}). Nobody took it — the menu goes the usual way, in the same frame.
 */
public final class Tgx101Morph {
  private static @Nullable Tgx101Morph offered;

  private final PopupLayout menu;
  private final Rect from = new Rect(); // on the screen
  private final float fromRadius;
  private final int fromColor;
  private final @Nullable Bitmap rows;
  private @Nullable Runnable usualWay;
  private boolean taken, menuGone;

  private Tgx101Morph (PopupLayout menu, ViewGroup card, Rect pad, float radius, int color) {
    this.menu = menu;
    this.fromRadius = radius;
    this.fromColor = color;
    int[] at = new int[2];
    card.getLocationOnScreen(at);
    from.set(at[0] + pad.left, at[1] + pad.top, at[0] + card.getWidth() - pad.right, at[1] + card.getHeight() - pad.bottom);
    rows = picture(card, pad, false, radius);
  }

  /** the menu is about to do what was chosen in it */
  public static void offer (PopupLayout menu, ViewGroup card, Rect pad, float radius, int color) {
    offered = null;
    org.thunderdog.challegram.Tgx101Diag.mark("morph: offered " + card.getWidth() + "x" + card.getHeight() + " alpha " + card.getAlpha() + ", room " + pad);
    if (card.getWidth() <= pad.left + pad.right || card.getHeight() <= pad.top + pad.bottom || card.getAlpha() < 1f) return;
    Tgx101Morph morph = new Tgx101Morph(menu, card, pad, radius, color);
    if (morph.rows != null) offered = morph;
  }

  /** the menu wants to go: true — it waits for {@link #settle} */
  static boolean holds (PopupLayout menu, Runnable usualWay) {
    if (offered == null || offered.menu != menu) return false;
    offered.usualWay = usualWay;
    return true;
  }

  /** the choice is done: the card that opened has the menu, or the menu goes by itself */
  public static void settle () {
    final Tgx101Morph morph = offered;
    offered = null;
    if (morph == null) return;
    if (!morph.taken) {
      if (morph.usualWay != null) morph.usualWay.run();
    } else {
      UI.post(morph::dropMenu, 700); // the card never came on the screen
    }
  }

  /** for a card that is about to be shown; null — it opens by itself */
  public static @Nullable Tgx101Morph take () {
    if (offered == null || offered.taken) return null;
    offered.taken = true;
    org.thunderdog.challegram.Tgx101Diag.mark("morph: taken");
    return offered;
  }

  private void dropMenu () {
    if (menuGone) return;
    menuGone = true;
    menu.tgx101GoneIntoMorph();
  }

  /** what is on a card, without the card; a clear pixel around it, so the shader has nothing to smear over the edge */
  private static @Nullable Bitmap picture (ViewGroup card, Rect pad, boolean whole, float radius) {
    try {
      final int width = card.getWidth() - pad.left - pad.right, height = card.getHeight() - pad.top - pad.bottom;
      Bitmap bitmap = Bitmap.createBitmap(width + 2, height + 2, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(bitmap);
      c.clipRect(1, 1, width + 1, height + 1);
      android.graphics.Path round = new android.graphics.Path(); // the card is larger on its way: its corners would be seen inside it
      round.addRoundRect(new RectF(1, 1, width + 1, height + 1), radius, radius, android.graphics.Path.Direction.CW);
      c.clipPath(round);
      settleTexts(card);
      c.translate(1 - pad.left, 1 - pad.top);
      if (whole) card.draw(c); else for (int i = 0; i < card.getChildCount(); i++) {
        View child = card.getChildAt(i);
        if (child.getVisibility() != View.VISIBLE) continue;
        final int save = c.save();
        c.translate(child.getLeft() + child.getTranslationX(), child.getTop() + child.getTranslationY());
        child.draw(c);
        c.restoreToCount(save);
      }
      return bitmap;
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("morph: no picture of " + card.getClass().getSimpleName() + " — " + t);
      return null;
    }
  }

  /** a one-line text in the middle of its button finds its place only before the first frame: until then it's out of sight */
  private static void settleTexts (ViewGroup group) {
    for (int i = 0; i < group.getChildCount(); i++) {
      View child = group.getChildAt(i);
      if (child instanceof android.widget.TextView) ((android.widget.TextView) child).onPreDraw();
      else if (child instanceof ViewGroup) settleTexts((ViewGroup) child);
    }
  }

  private ViewGroup root;
  private ViewGroup card;
  private Rect in;
  private boolean inPlace;
  private boolean leftSide;
  private @Nullable Sheet sheet;
  private @Nullable ValueAnimator animator;
  private @Nullable Runnable onDone;

  /** the card stands in the menu's place: the same upper corner. Again after it changed its size */
  public boolean place () {
    if (root == null || !inPlace || root.getHeight() == 0 || card.getHeight() == 0) return false;
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    final int gap = Screen.dp(8f);
    final int width = card.getWidth() - in.left - in.right, height = card.getHeight() - in.top - in.bottom;
    final int corner = (leftSide ? from.left : from.right - width) - at[0];
    final int x = Math.max(gap, Math.min(root.getWidth() - gap - width, corner));
    final int y = Math.max(0, Math.min(root.getHeight() - Screen.dp(56f) - height, from.top - at[1]));
    card.setTranslationX(x - in.left - card.getLeft());
    card.setTranslationY(y - in.top - card.getTop());
    card.setPivotX(leftSide ? in.left : in.left + width); // it goes into the same corner
    card.setPivotY(in.top);
    return true;
  }

  /**
   * The card is measured and laid out in root, not seen yet
   * @param in the card's own room around what is seen of it (its shadow)
   * @param inPlace false — the card stands where it is laid out, the menu only grows into it
   * @param whole the card draws more than its children do (a tone over them); then its own edge is not in the picture
   * @param shade draws the card's shadow by hand; null — the system does by its elevation
   * @return false — it can't be done, the card comes its usual way
   */
  public boolean start (ViewGroup root, ViewGroup card, Rect in, boolean inPlace, boolean whole, float radius, int color, @Nullable Shade shade, Runnable onDone) {
    this.root = root;
    this.card = card;
    this.in = in;
    this.inPlace = inPlace;
    this.onDone = onDone;
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    this.leftSide = from.centerX() - at[0] < root.getWidth() / 2;
    card.setScaleX(1f);
    card.setScaleY(1f);
    card.setAlpha(1f);
    place();
    final Bitmap picture = card.getWidth() > 0 && card.getHeight() > 0 ? picture(card, in, whole, radius) : null;
    if (picture == null || rows == null) {
      dropMenu();
      card.setTranslationX(0f);
      card.setTranslationY(0f);
      this.root = null;
      return false;
    }
    final RectF a = new RectF(from.left - at[0], from.top - at[1], from.right - at[0], from.bottom - at[1]);
    final float x = card.getLeft() + card.getTranslationX() + in.left, y = card.getTop() + card.getTranslationY() + in.top;
    final RectF b = new RectF(x, y, x + card.getWidth() - in.left - in.right, y + card.getHeight() - in.top - in.bottom);
    sheet = new Sheet(root.getContext(), a, b, radius, color, picture, shade, shade == null && Build.VERSION.SDK_INT >= 21 ? card.getElevation() : 0f);
    root.addView(sheet, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    card.setVisibility(View.INVISIBLE);
    // the menu may be in another window of the system, the two are not shown in one frame: the sheet first stands over the menu
    // as it is, then the menu goes from under it, and only then the sheet moves
    final Sheet sheet = this.sheet;
    androidx.core.view.ViewCompat.postOnAnimation(sheet, () -> androidx.core.view.ViewCompat.postOnAnimation(sheet, () -> {
      dropMenu();
      if (this.sheet != sheet) return;
      animator = ValueAnimator.ofFloat(0f, 1f);
      animator.setInterpolator(new android.view.animation.LinearInterpolator());
      animator.setDuration(PopupLayout.TGX101_MENU_IN_MS);
      animator.addUpdateListener(v -> sheet.set((float) v.getAnimatedValue()));
      animator.addListener(new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (Animator animation) {
          finish();
        }
      });
      animator.start();
    }));
    return true;
  }

  /** it goes as the other menus do, into the corner it came from */
  public void close (Runnable gone) {
    finish();
    card.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(PopupLayout.TGX101_MENU_OUT_MS).setInterpolator(PopupLayout.TGX101_DIM_CURVE).withEndAction(gone).start();
  }

  /** the card itself from here on; also when it is closed half-way */
  public void finish () {
    if (sheet == null) return;
    final Sheet gone = sheet;
    sheet = null;
    if (animator != null) animator.cancel();
    dropMenu();
    card.setVisibility(View.VISIBLE);
    root.removeView(gone);
    if (onDone != null) onDone.run();
  }

  public interface Shade {
    void draw (Canvas c, RectF rect, float radius, float share);
  }

  private final class Sheet extends View implements RootFrameLayout.MarginModifier {
    @Override
    public void onApplyMarginInsets (View child, FrameLayout.LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
      // it covers all of the window
    }

    private final RectF a, b, now = new RectF();
    private final float toRadius, elevation;
    private final int toColor;
    private final @Nullable Shade shade;
    private final Paint ground = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint oldPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), newPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final BitmapShader oldShader, newShader;
    private final Matrix matrix = new Matrix();
    private final int newWidth;
    private float t, f, radius;

    Sheet (Context context, RectF a, RectF b, float toRadius, int toColor, Bitmap picture, @Nullable Shade shade, float elevation) {
      super(context);
      this.a = a;
      this.b = b;
      this.toRadius = toRadius;
      this.toColor = toColor;
      this.shade = shade;
      this.elevation = elevation;
      this.newWidth = picture.getWidth();
      oldPaint.setShader(oldShader = new BitmapShader(rows, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
      newPaint.setShader(newShader = new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
      rim.setStyle(Paint.Style.STROKE);
      rim.setStrokeWidth(Theme.tgx101WindowEdgeWidth());
      rim.setColor(Theme.tgx101WindowEdge(androidx.core.graphics.ColorUtils.calculateLuminance(toColor) < .5));
      if (elevation > 0f && Build.VERSION.SDK_INT >= 21) {
        setOutlineProvider(new android.view.ViewOutlineProvider() {
          @Override
          public void getOutline (View view, android.graphics.Outline outline) {
            outline.setRoundRect(Math.round(now.left), Math.round(now.top), Math.round(now.right), Math.round(now.bottom), radius);
          }
        });
      }
      set(0f);
    }

    private float between (float from, float to) {
      return from + (to - from) * f;
    }

    void set (float t) {
      this.t = t;
      f = PopupLayout.TGX101_IN_CURVE.getInterpolation(t);
      now.set(between(a.left, b.left), between(a.top, b.top), between(a.right, b.right), between(a.bottom, b.bottom));
      radius = between(fromRadius, toRadius);
      if (elevation > 0f && Build.VERSION.SDK_INT >= 21) {
        setElevation(elevation * f);
        invalidateOutline();
      }
      invalidate();
    }

    private float share (float start, float end) {
      return PopupLayout.TGX101_DIM_CURVE.getInterpolation(Math.max(0f, Math.min(1f, (t - start) / (end - start))));
    }

    /** the old rows keep to the corner that stands still, the new ones are as wide as the card: nothing is cut off at its side */
    private void content (Canvas c, Paint paint, BitmapShader shader, int width, boolean fit, float alpha) {
      if (alpha <= 0f) return;
      if (fit) {
        final float scale = now.width() / (width - 2f);
        matrix.setScale(scale, scale);
        matrix.postTranslate(now.left - scale, now.top - scale);
      } else {
        matrix.setTranslate(leftSide ? now.left - 1f : now.right + 1f - width, now.top - 1f);
      }
      shader.setLocalMatrix(matrix);
      paint.setAlpha(Math.round(255 * alpha));
      c.drawRoundRect(now, radius, radius, paint);
    }

    @Override
    protected void onDraw (Canvas c) {
      if (shade != null) shade.draw(c, now, radius, f);
      ground.setColor(ColorUtils.fromToArgb(fromColor, toColor, f));
      c.drawRoundRect(now, radius, radius, ground);
      content(c, oldPaint, oldShader, rows.getWidth(), false, 1f - share(0f, .3f));
      content(c, newPaint, newShader, newWidth, true, share(.12f, .5f));
      final float half = rim.getStrokeWidth() / 2f;
      now.inset(half, half);
      c.drawRoundRect(now, radius - half, radius - half, rim);
      now.inset(-half, -half);
    }
  }
}
