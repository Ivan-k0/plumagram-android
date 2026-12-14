package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.os.Build;
import android.view.ViewOutlineProvider;

import androidx.annotation.Nullable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.view.View;
import android.widget.LinearLayout;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-07, mockup Б, «2б — бледнеет»): while messages are selected the field gives its place to a bar
 * drawn as the field itself — Delete (red) · Reply · Copy · Forward, each an icon over a caption. What can't be done for
 * the current selection (Reply with more than one message) goes pale and stays in its place, so the buttons never move.
 */
public class Tgx101SelectBar extends LinearLayout {
  public interface Callback {
    void onTgx101SelectBarPressed (int id, View cell);
  }

  /** ~30% over the field's 45 dp (user 2026-12-07 «сделать больше… процентов на 30») */
  // (user 2026-12-11 «меню громоздкое и стоит вплотную к пузырю… давай 3 кнопки без подписей, но компактнее, ближе к
  // центру, но так, чтобы нельзя было по ним промахнуться. Переслать, копировать и удалить. Корзину можешь не красить»):
  // the field's own height in the field's place (the newest message keeps the field's air), three icons in a capsule on the
  // middle, each a wide target
  public static final float HEIGHT = 45f; // MessagesController.TGX101_FIELD_HEIGHT
  private static final float CELL = 76f, CAPSULE_PAD = 6f;

  // (user: «справа переслать»): delete on the left, copy in the middle, forward on the right
  public static final int[] IDS = {R.id.menu_btn_delete, R.id.menu_btn_copy, R.id.menu_btn_forward};
  private static final int[] ICONS = {R.drawable.baseline_delete_24, R.drawable.baseline_content_copy_24, R.drawable.baseline_forward_24};
  private static final int[] LABELS = {R.string.Tgx101SelDelete, R.string.Tgx101SelCopy, R.string.Tgx101SelForward};

  private boolean compact = true;
  private float insetFactor = 1f;

  /** floating look: the glass narrows to the buttons' capsule; the classic panel stays full width */
  public void setCompact (boolean compact) {
    if (this.compact == compact) return;
    this.compact = compact;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) invalidateOutline();
    invalidate();
  }

  private int inset () {
    if (!compact) return 0;
    int capsule = Screen.dp(CELL) * IDS.length + Screen.dp(CAPSULE_PAD) * 2;
    return (int) (Math.max(0, (getWidth() - capsule) / 2) * insetFactor);
  }

  private final Cell[] cells = new Cell[IDS.length];
  private @Nullable Drawable glass;
  private float revealTop, contentFactor = 1f;

  public Tgx101SelectBar (Context context, Callback callback) {
    super(context);
    setOrientation(HORIZONTAL);
    for (int i = 0; i < IDS.length; i++) {
      // (user 2026-12-14 «удалить корзинку покрасить в красный цвет»): Delete in the theme's negative colour, as in the menus
      final Cell cell = new Cell(context, IDS[i], ICONS[i], LABELS[i], IDS[i] == R.id.menu_btn_delete);
      cell.setContentDescription(cell.label);
      cell.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
      RippleSupport.setTransparentSelector(cell);
      cell.setOnClickListener(v -> {
        if (cell.enabled) callback.onTgx101SelectBarPressed(cell.id(), cell);
      });
      cells[i] = cell;
      addView(cell);
    }
    setWillNotDraw(false);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      setOutlineProvider(new ViewOutlineProvider() {
        @Override
        public void getOutline (View view, Outline outline) {
          int in = inset();
          if (glass != null) {
            glass.setBounds(in, (int) revealTop, view.getWidth() - in, view.getHeight());
            glass.getOutline(outline);
          } else {
            outline.setRect(in, (int) revealTop, view.getWidth() - in, view.getHeight());
          }
        }
      });
      setClipToOutline(true);
    }
  }

  // (user 2026-12-08 vivo «у кнопок разное расстояние. удалить стоит как отдельная кнопка»): equal cells put the short
  // «Delete» 148 px from «Reply» and «Copy» 92 px from «Forward» — now the gaps between the buttons themselves are equal
  // (the edges too): each cell is its content plus one gap
  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int width = MeasureSpec.getSize(widthMeasureSpec);
    int cellWidth = Math.min(Screen.dp(CELL), width / IDS.length);
    int pad = Math.max(0, (width - cellWidth * IDS.length) / 2);
    if (getPaddingLeft() != pad || getPaddingRight() != pad) setPadding(pad, getPaddingTop(), pad, getPaddingBottom());
    for (Cell cell : cells) {
      LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) cell.getLayoutParams();
      lp.width = cellWidth;
      lp.weight = 0f;
    }
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
  }

  /** The field's glass, drawn from {@code revealTop} down: the bar grows out of the field from its height to its own */
  public void setGlass (Drawable glass) {
    this.glass = glass;
    invalidate();
  }

  /** {@code top}: where the glass starts (0 — the full bar, more — still the field's height); {@code content}: the buttons */
  public void setReveal (float top, float content) {
    boolean changed = false;
    if (this.revealTop != top) {
      this.revealTop = top;
      changed = true;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) invalidateOutline();
    }
    if (this.contentFactor != content) {
      this.contentFactor = content;
      this.insetFactor = content; // the field's width narrows to the capsule as the buttons come
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) invalidateOutline();
      float dy = Screen.dp(6f) * (1f - content);
      for (Cell cell : cells) {
        cell.setTranslationY(dy);
        cell.setScaleX(1f);
        cell.setScaleY(1f);
        cell.contentAlpha = content;
        cell.invalidate();
      }
      changed = true;
    }
    if (changed) invalidate();
  }

  /**
   * (user 2026-12-08 «меню выбора прячется как-то не современно», variant Б): leaving, {@code t} 0 → 1 — the buttons go
   * down one after another (from the left), shrinking a little and fading; the glass settles to the field's height
   * meanwhile. {@code top} is where the glass starts, as in {@link #setReveal}.
   */
  public void setLeave (float top, float t) {
    if (this.revealTop != top) {
      this.revealTop = top;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) invalidateOutline();
    }
    this.contentFactor = -1f; // the next setReveal sets the buttons again
    this.insetFactor = 1f - me.vkryl.core.MathUtils.clamp((t - .2f) / .6f); // widens back to the field
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) invalidateOutline();
    for (int i = 0; i < cells.length; i++) {
      float k = me.vkryl.core.MathUtils.clamp((t - i * .06f) / .35f);
      float e = k < .5f ? 4f * k * k * k : 1f - (float) Math.pow(-2f * k + 2f, 3) / 2f;
      Cell cell = cells[i];
      cell.setTranslationY(Screen.dp(8f) * e);
      cell.setScaleX(1f - .15f * e);
      cell.setScaleY(1f - .15f * e);
      cell.contentAlpha = 1f - e;
      cell.invalidate();
    }
    invalidate();
  }

  @Override
  public boolean onTouchEvent (android.view.MotionEvent event) {
    return getVisibility() == View.VISIBLE && getAlpha() > 0f; // the bar's whole place is its own: nothing reaches the field under it
  }

  @Override
  protected void onDraw (Canvas c) {
    if (glass != null) {
      int in = inset();
      glass.setBounds(in, (int) revealTop, getWidth() - in, getHeight());
      glass.draw(c);
    }
  }

  public void setAvailable (int id, boolean available, boolean animated) {
    for (Cell cell : cells) {
      if (cell.id() != id || cell.enabled == available) continue;
      cell.enabled = available;
      // (user 2026-12-11 «жму на копировать, а у меня открывается поле ввода»): a greyed button stays clickable and does
      // nothing — unclickable, the tap went through to the hidden field under the bar
      float alpha = available ? 1f : .35f;
      if (animated) {
        cell.animate().alpha(alpha).setDuration(150).start();
      } else {
        cell.animate().cancel();
        cell.setAlpha(alpha);
      }
    }
  }

  /** (user 2026-12-07 «за место «Ответить», если выбрано медиа, появляется кнопочка «Сохранить»»): with several messages and
   *  media among them the Reply place quietly becomes Save */
  public void setReplySave (boolean save, boolean animated) {
    // three buttons now: no Reply place to turn into Save
  }

  private static class Cell extends View {
    final int mainId;
    final Drawable icon;
    final String label;
    final boolean negative;
    boolean enabled = true;
    float contentAlpha = 1f;

    int altId;
    Drawable altIcon;
    String altLabel;
    boolean alt;
    float altFactor;
    android.animation.ValueAnimator altAnimator;

    Cell (Context context, int id, int iconRes, int labelRes, boolean negative) {
      super(context);
      this.mainId = id;
      this.icon = Drawables.get(context.getResources(), iconRes);
      this.label = Lang.getString(labelRes);
      this.negative = negative;
      if (id == R.id.menu_btn_reply) {
        altId = R.id.menu_btn_tgx101SaveFiles;
        altIcon = Drawables.get(context.getResources(), R.drawable.baseline_file_download_24);
        altLabel = Lang.getString(R.string.Tgx101SelSave);
      }
    }

    int id () {
      return alt ? altId : mainId;
    }

    /** the icon or the caption, whichever is wider (the main caption: Save in Reply's place keeps Reply's room — counted
     *  in, it widened both gaps around Reply by 12 px) */
    float contentWidth () {
      return Math.max(Screen.dp(24f), Paints.getRegularTextPaint(12f, 0).measureText(label));
    }

    void setAlt (boolean alt, boolean animated) {
      if (altIcon == null || this.alt == alt) return;
      this.alt = alt;
      if (altAnimator != null) altAnimator.cancel();
      float to = alt ? 1f : 0f;
      if (!animated) {
        altFactor = to;
        invalidate();
        return;
      }
      altAnimator = android.animation.ValueAnimator.ofFloat(altFactor, to);
      altAnimator.setDuration(280);
      altAnimator.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
      altAnimator.addUpdateListener(a -> {
        altFactor = (float) a.getAnimatedValue();
        invalidate();
      });
      altAnimator.start();
    }

    @Override
    protected void onDraw (Canvas c) {
      if (contentAlpha <= 0f) return;
      if (altFactor <= 0f || altIcon == null) {
        drawContent(c, icon, label, 1f, 0f);
      } else if (altFactor >= 1f) {
        drawContent(c, altIcon, altLabel, 1f, 0f);
      } else {
        // (user 2026-12-07 «внизу не нужно поворотом… более плавная и менее заметная смена»): a quiet crossfade in place
        drawContent(c, icon, label, 1f - altFactor, 0f);
        drawContent(c, altIcon, altLabel, altFactor, 0f);
      }
    }

    private void drawContent (Canvas c, Drawable icon, String label, float alpha, float rotation) {
      int color = negative ? Theme.getColor(ColorId.iconNegative) : Theme.iconColor();
      float a = contentAlpha * alpha;
      if (a < 1f) color = me.vkryl.core.ColorUtils.alphaColor(a, color);
      c.save();
      c.translate(getMeasuredWidth() / 2f, getMeasuredHeight() / 2f);
      if (rotation != 0f) c.rotate(rotation);
      Drawables.drawCentered(c, icon, 0, 0, Paints.getPorterDuffPaint(color));
      c.restore();
    }
  }
}
