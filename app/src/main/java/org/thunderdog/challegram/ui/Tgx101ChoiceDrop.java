package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.PopupLayout;

import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.RunnableInt;

/**
 * TGx101 (user 2026-12-28 «выпадающее меню снизу — нет», «под пальцем и не сливаются с фоном»): the choices of a setting in a small
 * card right at its row, and by holding the row — what the setting does. The screen behind isn't dimmed: the card has the
 * windows' own tone, an edge and a shadow.
 */
public final class Tgx101ChoiceDrop implements PopupLayout.AnimatedPopupProvider {
  private static final long OPEN_MS = 170, CLOSE_MS = 130;
  private static final float RADIUS = 16f;

  private final ViewController<?> c;
  private final Context context;
  private final View row;
  private final PopupLayout popup;
  private final FrameLayout root;
  private final Holder card;
  private final LinearLayout column;
  private final int fingerX;
  private boolean closing;
  private boolean overFinger;

  private Tgx101ChoiceDrop (ViewController<?> c, View row) {
    this.c = c;
    this.context = c.context();
    this.row = row;
    this.fingerX = c.context().tgx101FingerDownX();
    popup = new PopupLayout(context);
    popup.init(true);
    popup.setNeedRootInsets();
    popup.setOverlayStatusBar(true);
    popup.tgx101CloseOnTurn = true;
    root = new FrameLayout(context);
    root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.setOnClickListener(v -> popup.hideWindow(true));
    column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setPadding(0, Screen.dp(8f), 0, Screen.dp(8f));
    ScrollView scroll = new ScrollView(context);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    card = new Holder(context);
    card.setClickable(true); // a tap between the rows stays in it
    card.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  /**
   * @param hint a line over the choices, may be null
   * @param faces a font for each name, may be null
   * @param selected the current one, -1 — none
   */
  static void choose (ViewController<?> c, View row, @Nullable CharSequence hint, CharSequence[] names, @Nullable Typeface[] faces, int selected, RunnableInt onPick) {
    Tgx101ChoiceDrop drop = new Tgx101ChoiceDrop(c, row);
    if (!TextUtils.isEmpty(hint)) drop.words(hint, true);
    for (int i = 0; i < names.length; i++) {
      final int index = i;
      drop.option(names[i], faces != null ? faces[i] : null, i == selected, () -> onPick.runWithInt(index));
    }
    drop.show(names, faces);
  }

  /** what the held setting does, with a small picture of it where there is one */
  static void explain (ViewController<?> c, View row, CharSequence title, @Nullable CharSequence text, @Nullable View picture, @Nullable CharSequence action, @Nullable Runnable onAction) {
    Tgx101ChoiceDrop drop = new Tgx101ChoiceDrop(c, row);
    TextView name = drop.text(16f, Theme.textAccentColor());
    name.setTypeface(Fonts.getRobotoMedium());
    name.setText(title);
    name.setPadding(Screen.dp(18f), Screen.dp(6f), Screen.dp(18f), Screen.dp(2f));
    drop.column.addView(name);
    if (!TextUtils.isEmpty(text)) drop.words(text, false);
    if (picture != null) drop.column.addView(picture);
    if (action != null && onAction != null) drop.option(action, null, false, onAction);
    drop.overFinger = true; // (user 2026-12-28): the finger is still on the row and covers what is under it
    drop.show(null, null);
  }

  private TextView text (float size, int color) {
    TextView view = new TextView(context);
    view.setTypeface(Fonts.getRobotoRegular());
    view.setTextColor(color);
    view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    Settings.tgx101MenuText(view, size);
    return view;
  }

  private void words (CharSequence words, boolean overChoices) {
    TextView view = text(14f, Theme.textDecentColor());
    view.setText(words);
    view.setPadding(Screen.dp(18f), Screen.dp(overChoices ? 6f : 2f), Screen.dp(18f), Screen.dp(8f));
    column.addView(view);
  }

  private void option (CharSequence name, @Nullable Typeface face, boolean on, Runnable onPick) {
    LinearLayout line = new LinearLayout(context);
    line.setOrientation(LinearLayout.HORIZONTAL);
    line.setGravity(Gravity.CENTER_VERTICAL);
    line.setMinimumHeight(Settings.tgx101MenuRow(48f));
    line.setPadding(Screen.dp(18f), Screen.dp(6f), Screen.dp(14f), Screen.dp(6f));
    Views.setClickable(line);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(line);
    final int accent = Theme.getColor(ColorId.textNeutral);
    TextView label = text(16f, on ? accent : Theme.textAccentColor());
    if (face != null) label.setTypeface(face);
    label.setText(name);
    line.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    ImageView check = new ImageView(context);
    check.setImageResource(R.drawable.baseline_check_24);
    check.setColorFilter(accent);
    check.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f));
    cp.leftMargin = Screen.dp(12f);
    line.addView(check, cp);
    line.setSelected(on); // read aloud
    line.setOnClickListener(v -> {
      if (closing) return;
      popup.hideWindow(true);
      onPick.run();
    });
    column.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  /** wide enough for the longest choice, not for the whole screen */
  private int width (@Nullable CharSequence[] names, @Nullable Typeface[] faces) {
    final float scale = Math.max(1f, Settings.tgx101UiScale());
    int most = Math.min(Math.round(Screen.dp(320f) * scale), Screen.currentWidth() - Screen.dp(24f));
    if (names == null) return most;
    float widest = 0;
    TextView probe = text(16f, 0);
    for (int i = 0; i < names.length; i++) {
      if (faces != null && faces[i] != null) probe.setTypeface(faces[i]);
      widest = Math.max(widest, probe.getPaint().measureText(names[i].toString()));
    }
    return Math.min(most, Math.max(Math.round(Screen.dp(240f) * scale), Math.round(widest) + Screen.dp(18f + 14f + 22f + 12f + 4f)));
  }

  private void show (@Nullable CharSequence[] names, @Nullable Typeface[] faces) {
    final int shade = Holder.shade();
    final int width = width(names, faces);
    root.addView(card, new FrameLayout.LayoutParams(width + shade * 2, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
    root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> place());
    card.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> place());
    org.thunderdog.challegram.Tgx101Diag.mark("settings: " + (names != null ? names.length + " choices" : "a hint") + " at the row");
    popup.showAnimatedPopupView(root, this);
  }

  /** under the row; over it when there is no room below, and what a held row says — over it wherever it fits; the finger in the middle of the width */
  private void place () {
    if (closing || root.getHeight() == 0 || card.getHeight() == 0) return;
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    final int left = at[0], top = at[1];
    row.getLocationOnScreen(at);
    final int rowTop = at[1] - top, rowBottom = rowTop + row.getHeight();
    final int shade = Holder.shade(), gap = Screen.dp(8f);
    Rect bars = c.context().getRootView().getSystemInsetsWithoutIme();
    final int minY = Math.max(HeaderView.getTopOffset(), bars != null ? bars.top : 0) + gap;
    final int maxY = root.getHeight() - (bars != null ? bars.bottom : 0) - gap;
    final int minX = (bars != null ? bars.left : 0) + Screen.dp(12f), maxX = root.getWidth() - (bars != null ? bars.right : 0) - Screen.dp(12f);
    if (card.setMost(maxY - minY + shade * 2)) return; // measured again, comes back here
    final int height = card.getHeight() - shade * 2, width = card.getWidth() - shade * 2;
    int y = rowBottom - gap; // over the row's edge: it belongs to this row
    boolean above = false;
    if (y + height > maxY || (overFinger && rowTop + gap - height >= minY)) {
      above = rowTop + gap - height >= minY;
      y = above ? rowTop + gap - height : maxY - height;
    }
    y = Math.max(minY, y);
    final int finger = fingerX > 0 ? fingerX - left : root.getWidth() / 2;
    final int x = Math.max(minX, Math.min(maxX - width, finger - width / 2));
    card.setTranslationX(x - shade);
    card.setTranslationY(y - shade);
    card.setPivotX(Math.max(0, Math.min(width, finger - x)) + shade);
    card.setPivotY(above ? height + shade : shade);
  }

  @Override
  public void prepareShowAnimation () {
    card.setAlpha(0f);
    card.setScaleX(.9f);
    card.setScaleY(.9f);
  }

  @Override
  public void launchShowAnimation (PopupLayout popup) {
    place();
    card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(OPEN_MS).setInterpolator(new DecelerateInterpolator()).withEndAction(popup::onCustomShowComplete).start();
  }

  @Override
  public boolean launchHideAnimation (PopupLayout popup, FactorAnimator originalAnimator) {
    closing = true;
    card.animate().cancel();
    card.animate().alpha(0f).scaleX(.96f).scaleY(.96f).setDuration(CLOSE_MS).withEndAction(popup::onCustomHideAnimationComplete).start();
    return true;
  }

  /** the card with its shadow drawn by hand: the same on every Android */
  private static final class Holder extends FrameLayout {
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final GradientDrawable ground = new GradientDrawable();
    private int most;

    static int shade () {
      return Screen.dp(12f);
    }

    Holder (Context context) {
      super(context);
      setWillNotDraw(false);
      final int s = shade();
      setPadding(s, s, s, s);
      shadow.setColor(ColorUtils.alphaColor(Theme.isDark() ? .11f : .035f, 0xff000000));
      ground.setColor(Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark()));
      ground.setCornerRadius(Screen.dp(RADIUS));
      ground.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    }

    /** a long list scrolls inside; true — it has to be measured again */
    boolean setMost (int height) {
      if (most == height) return false;
      final boolean tall = getHeight() > height || (most != 0 && getHeight() >= most);
      most = height;
      if (tall) post(this::requestLayout);
      return tall;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, most > 0 ? MeasureSpec.makeMeasureSpec(Math.min(most, MeasureSpec.getSize(heightMeasureSpec)), MeasureSpec.AT_MOST) : heightMeasureSpec);
    }

    @Override
    protected void onDraw (Canvas canvas) {
      final int s = shade();
      final float radius = Screen.dp(RADIUS);
      for (int i = 5; i >= 1; i--) {
        final float g = s * i / 6f;
        rect.set(s - g, s - g * .4f, getWidth() - s + g, getHeight() - s + g);
        canvas.drawRoundRect(rect, radius + g, radius + g, shadow);
      }
      ground.setBounds(s, s, getWidth() - s, getHeight() - s);
      ground.draw(canvas);
    }
  }
}
