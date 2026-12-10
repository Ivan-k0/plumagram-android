package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-09, screenshots of a game bot: «где у нас кнопка арена в поле?»): the bot's menu button — a blue pill
 * at the field's left edge with the text the bot gave it; it opens the bot's web app. While a message is typed it folds to
 * its icon.
 */
public class Tgx101BotMenuPill extends View {
  private static final float HEIGHT = 30f, PAD = 10f, ICON = 18f, GAP = 5f, MAX_TEXT = 130f;

  private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final Drawable icon;
  private String text = "", shown = "";
  private float textWidth;
  private float fold; // 0 — the whole pill, 1 — the icon only
  private boolean dot; // the bot's mini app is folded into the bird

  public void setDot (boolean dot) {
    if (this.dot != dot) {
      this.dot = dot;
      invalidate();
    }
  }

  public Tgx101BotMenuPill (Context context) {
    super(context);
    icon = Drawables.get(getResources(), R.drawable.baseline_crop_square_24);
    textPaint.setTypeface(Fonts.getRobotoMedium());
    textPaint.setTextSize(Screen.dp(14f));
  }

  public void setText (String text) {
    this.text = text != null ? text : "";
    shown = TextUtils.ellipsize(this.text, textPaint, Screen.dp(MAX_TEXT), TextUtils.TruncateAt.END).toString();
    textWidth = textPaint.measureText(shown);
    setContentDescription(this.text);
    invalidate();
  }

  public String getText () {
    return text;
  }

  private boolean folded;
  private android.animation.ValueAnimator foldAnimator;
  private Runnable onFoldChanged;

  public void setOnFoldChanged (Runnable r) {
    onFoldChanged = r;
  }

  /** (user 2026-12-09 «когда клавиатура открыта, значок уже должен уменьшиться»): folds with the keyboard up too */
  public void setFolded (boolean folded, boolean animated) {
    if (this.folded == folded && (foldAnimator != null || fold == (folded ? 1f : 0f))) return;
    this.folded = folded;
    if (foldAnimator != null) foldAnimator.cancel();
    foldAnimator = null;
    float target = folded ? 1f : 0f;
    if (!animated || getVisibility() != VISIBLE) {
      setFold(target);
      if (onFoldChanged != null) onFoldChanged.run();
      return;
    }
    foldAnimator = android.animation.ValueAnimator.ofFloat(fold, target);
    foldAnimator.setDuration(220);
    foldAnimator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .2f, 1f));
    foldAnimator.addUpdateListener(a -> {
      setFold((float) a.getAnimatedValue());
      if (onFoldChanged != null) onFoldChanged.run();
    });
    foldAnimator.start();
  }

  public void setFold (float fold) {
    if (this.fold != fold) {
      this.fold = fold;
      invalidate();
    }
  }

  /** the pill's width now (it grows from the view's left edge) */
  public int pillWidth () {
    float full = Screen.dp(PAD) * 2 + Screen.dp(ICON) + (shown.isEmpty() ? 0 : Screen.dp(GAP) + textWidth);
    float iconOnly = Screen.dp(HEIGHT);
    return Math.round(full + (iconOnly - full) * fold);
  }

  @Override
  public boolean onTouchEvent (android.view.MotionEvent e) {
    // the view is wider than the pill (it grows and folds inside): a touch past the pill goes to the field
    if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && e.getX() > pillWidth()) return false;
    return super.onTouchEvent(e);
  }

  @Override
  protected void onDraw (Canvas c) {
    int w = pillWidth();
    float h = Screen.dp(HEIGHT);
    float top = (getHeight() - h) / 2f;
    rect.set(0, top, w, top + h);
    fill.setColor(Theme.getColor(ColorId.circleButtonRegular));
    c.drawRoundRect(rect, h / 2f, h / 2f, fill);
    int iconColor = Theme.getColor(ColorId.circleButtonRegularIcon);
    int size = Screen.dp(ICON);
    float fullLeft = Screen.dp(PAD), foldLeft = (h - size) / 2f;
    int il = Math.round(fullLeft + (foldLeft - fullLeft) * fold);
    int it = Math.round(top + (h - size) / 2f);
    icon.setBounds(il, it, il + size, it + size);
    icon.setColorFilter(new PorterDuffColorFilter(iconColor, PorterDuff.Mode.SRC_IN));
    icon.draw(c);
    if (dot) {
      // (mockup «Птичка» А, step 4): the game is folded — a tap brings it back where it was
      float r = Screen.dp(4.5f);
      float dx = w - r * .6f, dy = top + r * .6f;
      fill.setColor(Theme.getColor(ColorId.filling));
      c.drawCircle(dx, dy, r + Screen.dp(1.5f), fill);
      fill.setColor(0xff4fbe56);
      c.drawCircle(dx, dy, r, fill);
    }
    if (!shown.isEmpty() && fold < 1f) {
      c.save();
      c.clipRect(rect.left, rect.top, rect.right - Screen.dp(PAD) * (1f - fold), rect.bottom);
      textPaint.setColor(iconColor);
      textPaint.setAlpha(Math.round(255 * (1f - fold)));
      float baseline = getHeight() / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;
      c.drawText(shown, il + size + Screen.dp(GAP), baseline, textPaint);
      c.restore();
    }
  }
}
