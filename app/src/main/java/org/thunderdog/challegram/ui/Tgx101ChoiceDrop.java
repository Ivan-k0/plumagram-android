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
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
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
 * card right at its row, and by holding the row — what the setting does. The card has the windows' own tone, an edge and a shadow.
 * (user 2026-12-31, approved mockup «А. Карточка»): rounder, a tinted icon by its title, the action as a button, the screen
 * dimmed softly behind; the bookmarks of a chat are such a card too, near the middle of the screen.
 */
public final class Tgx101ChoiceDrop implements PopupLayout.AnimatedPopupProvider {
  private static final float RADIUS = 26f;

  private final ViewController<?> c;
  private final Context context;
  private final @Nullable View row; // null: near the middle of the screen
  private final PopupLayout popup;
  private final FrameLayout root;
  private final Holder card;
  private final LinearLayout column;
  private final int fingerX;
  private boolean closing;
  private boolean overFinger;
  private final android.graphics.drawable.ColorDrawable dim;
  private int middleTop = -1;
  private @Nullable org.thunderdog.challegram.widget.Tgx101Morph morph; // the ⋮ menu it was chosen in: the menu goes to the middle of the screen and turns into the card (user 2026-12-31 «ближе к центру»)

  private Tgx101ChoiceDrop (ViewController<?> c, @Nullable View row) {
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
    dim = new android.graphics.drawable.ColorDrawable(PopupLayout.tgx101Dim());
    dim.setAlpha(0);
    root.setBackground(dim);
    popup.tgx101Background = dim;
    Rect bars = c.context().getRootView().getSystemInsetsWithoutIme();
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && Settings.instance().useEdgeToEdge() && bars != null && bars.bottom > 0) popup.tgx101CoverNavigation(); // the dim to the very edge
    column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setPadding(0, Screen.dp(10f), 0, Screen.dp(10f));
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
  static void explain (ViewController<?> c, View row, int icon, CharSequence title, @Nullable CharSequence text, @Nullable View picture, @Nullable CharSequence action, @Nullable Runnable onAction) {
    Tgx101ChoiceDrop drop = new Tgx101ChoiceDrop(c, row);
    drop.column.setPadding(0, Screen.dp(PAD), 0, Screen.dp(PAD));
    drop.head(icon, title, null);
    if (!TextUtils.isEmpty(text)) {
      TextView view = drop.text(14f, Theme.textDecentColor());
      view.setText(text);
      view.setPadding(Screen.dp(PAD), Screen.dp(14f), Screen.dp(PAD), 0);
      drop.column.addView(view);
    }
    if (picture != null) {
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      pp.topMargin = Screen.dp(8f);
      drop.column.addView(picture, pp);
    }
    if (action != null && onAction != null) drop.button(R.drawable.baseline_link_24, action, onAction);
    drop.overFinger = true; // (user 2026-12-28): the finger is still on the row and covers what is under it
    drop.show(null, null);
  }

  private static final float PAD = 18f;

  /** what fills a card in the middle of the screen */
  interface Filler {
    void fill (LinearLayout rows, TextView count, Runnable close);
  }

  /** a list in the middle of the screen, under its icon and name */
  static void list (ViewController<?> c, int icon, CharSequence title, Filler filler) {
    Tgx101ChoiceDrop drop = new Tgx101ChoiceDrop(c, null);
    drop.morph = org.thunderdog.challegram.widget.Tgx101Morph.take();
    drop.column.setPadding(0, drop.morph != null ? 0 : Screen.dp(PAD), 0, Screen.dp(drop.morph != null ? 6f : 10f));
    TextView count = drop.text(14f, Theme.textDecentColor());
    if (drop.morph != null) count.setText("00"); // its room, till it is filled
    if (drop.morph != null) drop.column.addView(drop.morph.head(drop.context, Theme.textAccentColor(), Theme.getColor(ColorId.icon), count), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    else drop.head(icon, title, count);
    LinearLayout rows = new LinearLayout(drop.context);
    rows.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    if (drop.morph == null) rp.topMargin = Screen.dp(8f);
    drop.column.addView(rows, rp);
    filler.fill(rows, count, () -> drop.popup.hideWindow(true));
    if (drop.morph != null) drop.dim.setColor(0); // the menu had none, no card after it has
    drop.show(null, null);
  }

  private static GradientDrawable tint (float radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(ColorUtils.alphaColor(Theme.isDark() ? .17f : .11f, Theme.getColor(ColorId.textNeutral)));
    d.setCornerRadius(Screen.dp(radius));
    return d;
  }

  private void head (int icon, CharSequence title, @Nullable View end) {
    LinearLayout line = new LinearLayout(context);
    line.setOrientation(LinearLayout.HORIZONTAL);
    line.setGravity(Gravity.CENTER_VERTICAL);
    line.setPadding(Screen.dp(PAD), 0, Screen.dp(PAD), 0);
    ImageView chip = new ImageView(context);
    chip.setImageResource(Tgx101MessageMenu.outlined(icon));
    chip.setColorFilter(Theme.getColor(ColorId.textNeutral));
    chip.setScaleType(ImageView.ScaleType.CENTER);
    me.vkryl.android.ViewUtils.setBackground(chip, tint(14f));
    TextView name = text(17f, Theme.textAccentColor());
    name.setTypeface(Fonts.getRobotoBold());
    name.setText(title);
    name.setGravity(Lang.gravity());
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    np.leftMargin = np.rightMargin = Screen.dp(12f);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Screen.dp(42f), Screen.dp(42f));
    final boolean rtl = Lang.rtl();
    if (rtl && end != null) line.addView(end);
    if (!rtl) line.addView(chip, cp);
    if (end == null) {
      if (rtl) np.leftMargin = 0; else np.rightMargin = 0;
    }
    line.addView(name, np);
    if (rtl) line.addView(chip, cp);
    if (!rtl && end != null) line.addView(end);
    column.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private void button (int icon, CharSequence name, Runnable onPick) {
    final int accent = Theme.getColor(ColorId.textNeutral);
    LinearLayout line = new LinearLayout(context);
    line.setOrientation(LinearLayout.HORIZONTAL);
    line.setGravity(Gravity.CENTER);
    line.setPadding(Screen.dp(12f), Screen.dp(6f), Screen.dp(12f), Screen.dp(6f));
    line.setMinimumHeight(Settings.tgx101MenuRow(46f));
    ImageView sign = new ImageView(context);
    sign.setImageResource(Tgx101MessageMenu.outlined(icon));
    sign.setColorFilter(accent);
    line.addView(sign, new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f)));
    TextView label = text(15f, accent);
    label.setTypeface(Fonts.getRobotoBold());
    label.setText(name);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.leftMargin = Screen.dp(10f);
    line.addView(label, lp);
    final int pressed = ColorUtils.alphaColor(.14f, accent);
    GradientDrawable over = new GradientDrawable();
    over.setColor(pressed);
    over.setCornerRadius(Screen.dp(16f));
    android.graphics.drawable.StateListDrawable touch = new android.graphics.drawable.StateListDrawable();
    touch.addState(new int[] {android.R.attr.state_pressed}, over);
    touch.addState(new int[0], new android.graphics.drawable.ColorDrawable(0));
    touch.setEnterFadeDuration(120);
    touch.setExitFadeDuration(200);
    me.vkryl.android.ViewUtils.setBackground(line, new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {tint(16f), touch}));
    line.setClickable(true);
    line.setOnClickListener(v -> {
      if (closing) return;
      popup.hideWindow(true);
      onPick.run();
    });
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    bp.setMargins(Screen.dp(PAD), Screen.dp(16f), Screen.dp(PAD), 0);
    column.addView(line, bp);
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
    int most = Math.min(Math.round(Screen.dp(340f) * scale), Math.min(Screen.currentWidth(), Screen.currentHeight()) - Screen.dp(44f));
    if (morph != null) return morph.width();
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
    org.thunderdog.challegram.Tgx101Diag.mark("settings: " + (names != null ? names.length + " choices" : row != null ? "a hint" : "a list") + (row != null ? " at the row" : " in the middle"));
    popup.showAnimatedPopupView(root, this);
  }

  /** under the row; over it when there is no room below, and what a held row says — over it wherever it fits; the finger in the middle of the width */
  private void place () {
    if (closing || root.getHeight() == 0 || card.getHeight() == 0) return;
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    final int left = at[0], top = at[1];
    if (row == null) {
      placeInMiddle();
      return;
    }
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

  private void placeInMiddle () {
    final int shade = Holder.shade(), gap = Screen.dp(12f);
    Rect bars = c.context().getRootView().getSystemInsetsWithoutIme();
    final int minY = Math.max(HeaderView.getTopOffset(), bars != null ? bars.top : 0) + gap;
    final int maxY = root.getHeight() - (bars != null ? bars.bottom : 0) - gap;
    if (card.setMost(maxY - minY + shade * 2)) return;
    final int height = card.getHeight() - shade * 2;
    if (middleTop == -1) middleTop = minY + Math.max(0, Math.round((maxY - minY - height) * .45f)); // a row taken away: the rest stays where it is
    card.setTranslationX((root.getWidth() - card.getWidth()) / 2f);
    card.setTranslationY(Math.max(minY, Math.min(middleTop, maxY - height)) - shade);
    card.setPivotX(card.getWidth() / 2f);
    card.setPivotY(card.getHeight() / 2f);
  }

  private float shown; // the dim, 0…1
  private android.animation.ValueAnimator animator;

  /** the dim and the card on one clock, the one of every menu */
  private void animateTo (float to, Runnable after) {
    if (animator != null) animator.cancel();
    final boolean in = to == 1f;
    final float from = shown, fromAlpha = card.getAlpha(), fromScale = card.getScaleX();
    animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
    animator.setInterpolator(new android.view.animation.LinearInterpolator());
    animator.setDuration(in ? PopupLayout.TGX101_MENU_IN_MS : PopupLayout.TGX101_MENU_OUT_MS);
    animator.addUpdateListener(a -> {
      final float t = (float) a.getAnimatedValue();
      shown = from + (to - from) * PopupLayout.TGX101_DIM_CURVE.getInterpolation(t);
      dim.setAlpha(Math.round(255 * shown));
      final float scale = fromScale + ((in ? 1f : .94f) - fromScale) * (in ? PopupLayout.TGX101_IN_CURVE : PopupLayout.TGX101_OUT_CURVE).getInterpolation(t);
      card.setScaleX(scale);
      card.setScaleY(scale);
      card.setAlpha(fromAlpha + (to - fromAlpha) * (in ? Math.min(1f, t * 5f) : PopupLayout.TGX101_DIM_CURVE.getInterpolation(t)));
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      private boolean cancelled;

      @Override
      public void onAnimationCancel (android.animation.Animator animation) {
        cancelled = true;
      }

      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (!cancelled) after.run();
      }
    });
    animator.start();
  }

  @Override
  public void prepareShowAnimation () {
    card.setAlpha(0f);
    card.setScaleX(.86f);
    card.setScaleY(.86f);
  }

  @Override
  public void launchShowAnimation (PopupLayout popup) {
    place();
    final int shade = Holder.shade();
    if (morph != null && morph.start(root, card, new Rect(shade, shade, shade, shade), false, false, Screen.dp(RADIUS), Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark()), Holder::shade, popup::onCustomShowComplete)) {
      shown = 1f;
      return;
    }
    if (morph != null) place(); // it came without the menu: its place again
    animateTo(1f, popup::onCustomShowComplete);
  }

  @Override
  public boolean launchHideAnimation (PopupLayout popup, FactorAnimator originalAnimator) {
    closing = true;
    if (morph != null) morph.finish();
    animateTo(0f, popup::onCustomHideAnimationComplete);
    return true;
  }

  /** the card itself: the tone, the light rim (user 2026-12-31 «с нашим фирменным ободочком») and the round corners */
  static GradientDrawable ground () {
    GradientDrawable d = new GradientDrawable();
    d.setColor(Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark()));
    d.setCornerRadius(Screen.dp(RADIUS));
    d.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    return d;
  }

  /** the card with its shadow drawn by hand: the same on every Android */
  private static final class Holder extends FrameLayout {
    private final GradientDrawable ground = ground();
    private int most;

    private static final int SHADES = 14;

    static int shade () {
      return Screen.dp(20f);
    }

    private static final Paint SHADOW = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF RING = new RectF(), SHADED = new RectF();

    static void shade (Canvas canvas, RectF at, float radius, float share) {
      SHADOW.setColor(ColorUtils.alphaColor((Theme.isDark() ? .045f : .014f) * share, 0xff000000));
      for (int i = SHADES; i >= 1; i--) { // closer together at the card, no steps to be seen
        final float g = shade() * (i * i) / (float) (SHADES * SHADES);
        RING.set(at.left - g, at.top - g * .4f, at.right + g, at.bottom + g);
        canvas.drawRoundRect(RING, radius + g, radius + g, SHADOW);
      }
    }

    Holder (Context context) {
      super(context);
      setWillNotDraw(false);
      final int s = shade();
      setPadding(s, s, s, s);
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
      SHADED.set(s, s, getWidth() - s, getHeight() - s);
      shade(canvas, SHADED, Screen.dp(RADIUS), 1f);
      ground.setBounds(s, s, getWidth() - s, getHeight() - s);
      ground.draw(canvas);
    }
  }
}
