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
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-31 «надо, чтобы одно меню входило в другое, а не сворачивалось одно и появлялось другое… на месте старого
 * появляется новое», then «давай как Family»): a menu whose choice opens a card turns into that card. It is one sheet in one place:
 * its width stays, its height moves, the old rows give way to the new ones, and «‹» by the card's title turns it back.
 *
 * The menu offers itself around its choice ({@link #offer}, {@link #settle}); a card that opens in between takes it
 * ({@link #take}) and starts from it ({@link #start}). Nobody took it — the menu goes the usual way, in the same frame.
 */
public final class Tgx101Morph {
  private static @Nullable Tgx101Morph offered;

  /** real time, whatever speed the phone's animations are set to: at 0.5× it was 160 ms, a jerk */
  private static final long MS = 290, FAR_MS = 360;
  /** a frame that comes late moves the sheet by this at most: it goes on a little longer, it doesn't leap */
  private static final long MOST_STEP_MS = 20;

  private final PopupLayout menu;
  private final ViewGroup menuCard;
  private final Rect menuPad;
  private final CharSequence title;
  private final Rect from = new Rect(); // on the screen
  private final float fromRadius;
  private final int fromColor;
  private final @Nullable Bitmap rows;
  private @Nullable Runnable usualWay;
  private boolean taken, menuGone;
  private final boolean held; // a menu that opened at the finger, not under a button of the header
  private final @Nullable Stay stay;

  /** a menu whose window has more than the card — the dim, the reactions: it hides and shows itself */
  public interface Stay {
    void hide ();
    /** the card has set off back to the menu */
    void coming ();
    void back ();
    void gone ();
  }

  private Tgx101Morph (PopupLayout menu, ViewGroup card, Rect pad, float radius, int color, CharSequence title, boolean held, @Nullable Stay stay) {
    this.held = held;
    this.stay = stay;
    this.menu = menu;
    this.menuCard = card;
    this.menuPad = pad;
    this.fromRadius = radius;
    this.fromColor = color;
    this.title = title;
    findMenu();
    rows = picture(card, pad, false, radius);
  }

  private void findMenu () {
    int[] at = new int[2];
    menuCard.getLocationOnScreen(at);
    from.set(at[0] + menuPad.left, at[1] + menuPad.top, at[0] + menuCard.getWidth() - menuPad.right, at[1] + menuCard.getHeight() - menuPad.bottom);
  }

  /** the menu is about to do what was chosen in it; {@code title} — the chosen row's words */
  public static void offer (PopupLayout menu, ViewGroup card, Rect pad, float radius, int color, CharSequence title) {
    offer(menu, card, pad, radius, color, title, false, null);
  }

  /** the same for a menu at the finger (user 2026-12-31 «ты подобную анимацию, как в трёх точках, используешь везде?» — «всё сразу»):
   *  the card comes in the menu's middle, where the finger is */
  public static void offerHeld (PopupLayout menu, ViewGroup card, float radius, int color, CharSequence title, @Nullable Stay stay) {
    if (card.getScaleX() < 1f) { // still growing out of the finger
      offered = null;
      return;
    }
    offer(menu, card, new Rect(), radius, color, title, true, stay);
  }

  /** the words of a row, or the name of an icon */
  public static CharSequence titleOf (View row) {
    if (row instanceof TextView && ((TextView) row).getText().length() > 0) return ((TextView) row).getText().toString();
    return row.getContentDescription() != null ? row.getContentDescription().toString() : "";
  }

  private static void offer (PopupLayout menu, ViewGroup card, Rect pad, float radius, int color, CharSequence title, boolean held, @Nullable Stay stay) {
    offered = null;
    org.thunderdog.challegram.Tgx101Diag.mark("morph: offered " + card.getWidth() + "x" + card.getHeight() + " alpha " + card.getAlpha() + ", room " + pad);
    if (card.getWidth() <= pad.left + pad.right || card.getHeight() <= pad.top + pad.bottom || card.getAlpha() < 1f) return;
    Tgx101Morph morph = new Tgx101Morph(menu, card, pad, radius, color, title, held, stay);
    if (morph.rows != null) offered = morph;
  }

  /** the menu wants to go: true — it waits for {@link #settle} */
  public static boolean holds (PopupLayout menu, Runnable usualWay) {
    if (offered == null || offered.menu != menu) return false;
    offered.usualWay = usualWay;
    return true;
  }

  /** the choice is done: the card that opened has the menu, or the menu goes by itself */
  public static boolean settle () {
    final Tgx101Morph morph = offered;
    offered = null;
    if (morph == null) return false;
    if (!morph.taken) {
      if (morph.usualWay != null) morph.usualWay.run();
      return false;
    }
    morph.waitForCard();
    return true;
  }

  private void waitForCard () {
    UI.post(() -> {
      if (root == null) dropMenu(); // the card never came on the screen
    }, 700);
  }

  /** for a card that is about to be shown; null — it opens by itself */
  public static @Nullable Tgx101Morph take () {
    if (offered == null || offered.taken) return null;
    final Tgx101Morph morph = offered;
    morph.taken = true;
    PopupLayout.tgx101ForgetSource(morph.menu); // the card isn't a step over the menu and takes no dim from it: it is the menu
    org.thunderdog.challegram.Tgx101Diag.mark("morph: taken");
    return morph;
  }

  /** the card is as wide as the menu was */
  public int width () {
    if (held) return Math.min(Math.max(from.width(), Screen.dp(272f)), Screen.currentWidth() - Screen.dp(24f)); // a question needs more than a few short words
    return Math.min(from.width(), Screen.currentWidth() - Screen.dp(16f));
  }

  public float radius () {
    return fromRadius;
  }

  public CharSequence title () {
    return title;
  }

  private boolean canGoBack;

  /** the card's first row, «‹ Back»: it turns back into the menu. (user 2027-01-01 «вверху должно быть разве не „назад“?»): it
   *  said the chosen words, and «‹ Delete» over «Delete for everyone» read as one more way to delete */
  public View head (Context context, int textColor, int iconColor, @Nullable View end) {
    canGoBack = true;
    final boolean rtl = Lang.rtl();
    final float scale = Math.max(1f, Settings.tgx101UiScale());
    LinearLayout line = new LinearLayout(context);
    line.setOrientation(LinearLayout.HORIZONTAL);
    line.setGravity(Gravity.CENTER_VERTICAL);
    line.setMinimumHeight(Settings.tgx101MenuRow(48f));
    final int before = Screen.dp(15f), after = Screen.dp(14f), arrowSize = Math.round(Screen.dp(24f) * scale), gap = Screen.dp(15f); // in line with the rows under it
    line.setPadding(rtl ? after : before, Screen.dp(2f), rtl ? before : after, 0);
    ImageView arrow = new ImageView(context);
    arrow.setImageResource(rtl ? R.drawable.round_keyboard_arrow_right_24 : R.drawable.round_keyboard_arrow_left_24);
    arrow.setColorFilter(iconColor);
    TextView words = new TextView(context);
    final String back = Lang.getString(R.string.Tgx101MenuBack);
    words.setText(back);
    words.setTextColor(textColor);
    words.setTypeface(Settings.instance().tgx101UiBold() ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular()); // a row as the others
    words.setSingleLine(true);
    words.setEllipsize(TextUtils.TruncateAt.END);
    words.setGravity(Lang.gravity());
    // the whole name, a little smaller if it has to be
    float size = 16f * scale;
    float room = width() - before - after - arrowSize - gap;
    if (end != null) {
      end.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      room -= end.getMeasuredWidth() + Screen.dp(20f);
    }
    words.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
    while (size > 13f && words.getPaint().measureText(back) > room) words.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size -= .5f);
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(arrowSize, arrowSize);
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    if (rtl) wp.rightMargin = gap; else wp.leftMargin = gap;
    if (end != null) {
      LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      if (rtl) ep.rightMargin = Screen.dp(12f); else ep.leftMargin = Screen.dp(12f);
      line.addView(end, ep);
    }
    line.addView(words, rtl ? line.getChildCount() : 0, wp);
    line.addView(arrow, rtl ? line.getChildCount() : 0, ap);
    line.setContentDescription(back + ", " + title);
    line.setId(R.id.btn_tgx101ChatMoreBack);
    org.thunderdog.challegram.tool.Views.setClickable(line);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(line);
    line.setOnClickListener(v -> back());
    return line;
  }

  private void dropMenu () {
    if (menuGone) return;
    menuGone = true;
    if (stay != null) stay.gone(); else menu.tgx101GoneIntoMorph();
  }

  /** the menu dims the screen by itself: the card needs no dim and no blur */
  public boolean overDim () {
    return stay != null;
  }

  private void hideMenu () {
    if (menuGone) return;
    if (stay != null) stay.hide(); else menu.setAlpha(0f);
  }

  /** the card's window is gone: the menu under it goes too, unless the card has just turned back into it */
  void cardGone () {
    if (!cameBack) dropMenu();
  }

  /** what is on a card, without the card; a clear pixel around it, so the shader has nothing to smear over the edge */
  private static @Nullable Bitmap picture (ViewGroup card, Rect pad, boolean whole, float radius) {
    try {
      final int width = card.getWidth() - pad.left - pad.right, height = card.getHeight() - pad.top - pad.bottom;
      Bitmap bitmap = Bitmap.createBitmap(width + 2, height + 2, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(bitmap);
      c.clipRect(1, 1, width + 1, height + 1);
      android.graphics.Path round = new android.graphics.Path(); // the card is larger on its way: its corners would be seen inside it
      final float edge = whole ? Theme.tgx101WindowEdgeWidth() + 1f : 0f; // its own edge would be seen as a line inside the sheet
      round.addRoundRect(new RectF(1 + edge, 1 + edge, width + 1 - edge, height + 1 - edge), radius - edge, radius - edge, android.graphics.Path.Direction.CW);
      c.clipPath(round);
      settleTexts(card);
      c.translate(1 - pad.left, 1 - pad.top);
      if (whole) card.draw(c); else {
        for (int i = 0; i < card.getChildCount(); i++) {
          View child = card.getChildAt(i);
          if (child.getVisibility() != View.VISIBLE) continue;
          final int save = c.save();
          c.translate(child.getLeft() + child.getTranslationX(), child.getTop() + child.getTranslationY());
          if (child instanceof android.widget.ScrollView) { // drawn by hand it is neither cut nor scrolled
            c.clipRect(0, 0, child.getWidth(), child.getHeight());
            c.translate(0, -child.getScrollY());
          }
          child.draw(c);
          c.restoreToCount(save);
        }
        if (card instanceof MenuMoreWrap) ((MenuMoreWrap) card).tgx101DrawSeparators(c);
      }
      bitmap.prepareToDraw(); // it goes to the graphics memory before the sheet moves, not in the middle of the way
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
      if (child instanceof TextView) ((TextView) child).onPreDraw();
      else if (child instanceof ViewGroup) settleTexts((ViewGroup) child);
    }
  }

  private ViewGroup root;
  private ViewGroup card;
  private @Nullable PopupLayout popup; // the card's window
  private Rect in;
  private boolean inPlace, whole;
  private float cardRadius;
  private int cardColor;
  private @Nullable Shade shade;
  private boolean leftSide;
  private @Nullable Sheet sheet;
  private boolean goingBack, cameBack;
  private @Nullable Runnable onDone;

  private int topAt = -1;

  /**
   * The card stands under the menu's side, near the middle of the screen — where the bookmarks do (user 2026-12-31 «не должно быть
   * сверху… немножко спускаться, чтобы было удобно под пальцем… этот принцип применяй ко всем окнам»): the thumb reaches it without a
   * stretch. Never over the menu's top. Again after it changed its size
   */
  public boolean place () {
    if (root == null || !inPlace || root.getHeight() == 0 || card.getHeight() == 0) return false;
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    final int gap = Screen.dp(8f);
    final int width = card.getWidth() - in.left - in.right, height = card.getHeight() - in.top - in.bottom;
    final int corner = (leftSide ? from.left : from.right - width) - at[0];
    final int x = Math.max(gap, Math.min(root.getWidth() - gap - width, corner));
    final int minY = from.top - at[1], maxY = root.getHeight() - Screen.dp(56f);
    if (topAt == -1) topAt = held ? from.centerY() - at[1] - height / 2 : minY + Math.max(0, Math.round((maxY - minY - height) * .45f));
    final int y = Math.max(held ? Screen.getStatusBarHeight() + gap : 0, Math.min(maxY - height, topAt));
    card.setTranslationX(x - in.left - card.getLeft());
    card.setTranslationY(y - in.top - card.getTop());
    card.setPivotX(leftSide ? in.left : in.left + width); // it goes into the same corner
    card.setPivotY(in.top);
    return true;
  }

  private RectF cardRect () {
    final float x = card.getLeft() + card.getTranslationX() + in.left, y = card.getTop() + card.getTranslationY() + in.top;
    return new RectF(x, y, x + card.getWidth() - in.left - in.right, y + card.getHeight() - in.top - in.bottom);
  }

  private RectF menuRect () {
    int[] at = new int[2];
    root.getLocationOnScreen(at);
    return new RectF(from.left - at[0], from.top - at[1], from.right - at[0], from.bottom - at[1]);
  }

  /**
   * The card is measured and laid out in root, not seen yet
   * @param in the card's own room around what is seen of it (its shadow)
   * @param inPlace the card keeps to the menu's side; false — it stands where it is laid out
   * @param whole the card draws more than its children do (a tone over them); then its own edge is not in the picture
   * @param shade draws the card's shadow by hand; null — the system does by its elevation
   * @return false — it can't be done, the card comes its usual way
   */
  public boolean start (ViewGroup root, ViewGroup card, Rect in, boolean inPlace, boolean whole, float radius, int color, @Nullable Shade shade, Runnable onDone) {
    this.root = root;
    this.card = card;
    this.in = in;
    this.inPlace = inPlace;
    this.whole = whole;
    this.cardRadius = radius;
    this.cardColor = color;
    this.shade = shade;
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
    View up = root;
    while (up != null && !(up instanceof PopupLayout)) up = up.getParent() instanceof View ? (View) up.getParent() : null;
    popup = (PopupLayout) up;
    if (popup != null) popup.tgx101Morph = this;
    if (U.getAnimationScale(root.getContext()) <= 0f) { // the system's animations are off: at once in its place, over the same dim
      whenOnScreen(card, () -> {
        if (goingBack || (popup != null && popup.isWindowHidden())) return;
        hideMenu();
        if (!canGoBack) dropMenu();
        if (onDone != null) onDone.run();
      });
      return true;
    }
    sheet = new Sheet(root.getContext(), false, menuRect(), cardRect(), rows, picture);
    lay(sheet);
    // the menu may be in another window of the system, the two are not shown in one frame: the sheet first stands over the menu
    // as it is, then the menu goes from under it, and only then the sheet moves. The menu's window itself stays: to take a window
    // away is 20 ms of the main thread (the user's Vivo), and it is there for «back»
    final Sheet sheet = this.sheet;
    whenOnScreen(sheet, () -> {
      if (this.sheet != sheet) return;
      hideMenu();
      sheet.go();
    });
    return true;
  }

  /** two windows of the system are not shown in one frame: what is under goes only when this view's next frame is on the screen */
  private static void whenOnScreen (View view, Runnable then) {
    final boolean[] done = new boolean[1];
    final Runnable once = () -> {
      if (done[0]) return;
      done[0] = true;
      then.run();
    };
    if (Build.VERSION.SDK_INT >= 29 && view.isAttachedToWindow() && view.isHardwareAccelerated()) {
      view.getViewTreeObserver().registerFrameCommitCallback(() -> UI.post(() -> ViewCompat.postOnAnimation(view, once)));
      view.invalidate();
      UI.post(once, 200); // no frame came: it isn't waited for
    } else {
      view.invalidate();
      ViewCompat.postOnAnimation(view, () -> ViewCompat.postOnAnimation(view, () -> ViewCompat.postOnAnimation(view, once)));
    }
  }

  private boolean cardFocused;

  /** a field of the card is written in while the sheet moves: what is INVISIBLE has no focus, and the keyboard would come only after */
  public void keepCardFocused () {
    cardFocused = true;
  }

  /** over the card, in its place at once: the window may be in the middle of its own layout and not come back to a new child soon */
  private void lay (Sheet sheet) {
    root.addView(sheet, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    sheet.measure(View.MeasureSpec.makeMeasureSpec(root.getWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(root.getHeight(), View.MeasureSpec.EXACTLY));
    sheet.layout(0, 0, root.getWidth(), root.getHeight());
    if (cardFocused) card.setAlpha(0f); else card.setVisibility(View.INVISIBLE);
  }

  /** the card turns into the menu it came from */
  public void back () {
    if (root == null || goingBack || cameBack || popup == null || popup.isWindowHidden()) return;
    if (menuGone || !canGoBack) {
      popup.hideWindow(true);
      return;
    }
    finish();
    menuCard.setPressed(false);
    for (int i = 0; i < menuCard.getChildCount(); i++) menuCard.getChildAt(i).jumpDrawablesToCurrentState();
    findMenu();
    final Bitmap was = picture(card, in, whole, cardRadius), will = picture(menuCard, menuPad, false, fromRadius);
    org.thunderdog.challegram.Tgx101Diag.mark("morph: back to the menu");
    goingBack = true;
    if (was == null || will == null || U.getAnimationScale(root.getContext()) <= 0f) {
      if (stay != null) stay.coming();
      finish();
      return;
    }
    sheet = new Sheet(root.getContext(), true, cardRect(), menuRect(), was, will);
    lay(sheet);
    if (stay != null) stay.coming();
    final Sheet sheet = this.sheet;
    ViewCompat.postOnAnimation(sheet, () -> {
      if (this.sheet == sheet) sheet.go();
    });
  }

  /** it goes as the other menus do, into the corner it came from */
  public void close (Runnable gone) {
    finish();
    if (stay != null) dropMenu(); // its dim goes with the card
    card.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(PopupLayout.tgx101RealDuration(card.getContext(), PopupLayout.TGX101_MENU_OUT_MS)).setInterpolator(PopupLayout.TGX101_DIM_CURVE).withEndAction(gone).start();
  }

  /** the card itself from here on (or the menu, when it was on its way back); also when it is closed half-way */
  public void finish () {
    if (goingBack) {
      if (cameBack) return;
      cameBack = true;
      final Sheet over = sheet;
      sheet = null;
      if (over != null) over.stop();
      menu.tgx101BackFromMorph();
      if (stay != null) stay.back();
      // the menu's window shows it again first, then this one goes from over it
      final PopupLayout popup = this.popup;
      whenOnScreen(menu, () -> popup.hideWindow(false));
      return;
    }
    if (sheet == null) return;
    final Sheet gone = sheet;
    sheet = null;
    gone.stop();
    hideMenu();
    if (cardFocused) card.setAlpha(1f); else card.setVisibility(View.VISIBLE);
    root.removeView(gone);
    if (!canGoBack) UI.post(this::dropMenu, 80); // nothing leads back to it; its window goes when nothing moves
    if (onDone != null) onDone.run();
  }

  public interface Shade {
    void draw (Canvas c, RectF rect, float radius, float share);
  }

  private final class Sheet extends View implements RootFrameLayout.MarginModifier, Runnable {
    @Override
    public void onApplyMarginInsets (View child, FrameLayout.LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
      // it covers all of the window
    }

    private final boolean back;
    private final RectF a, b, now = new RectF();
    private final float elevation;
    private final Paint ground = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint oldPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), newPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final BitmapShader oldShader, newShader;
    private final Matrix matrix = new Matrix();
    private final int oldWidth, newWidth;
    private final long duration;
    private long passed, last;
    private boolean stopped;
    private float t, f, radius;

    Sheet (Context context, boolean back, RectF a, RectF b, Bitmap was, Bitmap will) {
      super(context);
      this.back = back;
      this.a = a;
      this.b = b;
      this.elevation = shade == null && Build.VERSION.SDK_INT >= 21 ? card.getElevation() : 0f;
      this.oldWidth = was.getWidth();
      this.newWidth = will.getWidth();
      this.duration = Math.round((Math.abs(b.centerY() - a.centerY()) < Screen.dp(80f) ? MS : FAR_MS) * Math.max(1f, U.getAnimationScale(context)));
      oldPaint.setShader(oldShader = new BitmapShader(was, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
      newPaint.setShader(newShader = new BitmapShader(will, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
      rim.setStyle(Paint.Style.STROKE);
      rim.setStrokeWidth(Theme.tgx101WindowEdgeWidth());
      rim.setColor(Theme.tgx101WindowEdge(androidx.core.graphics.ColorUtils.calculateLuminance(cardColor) < .5));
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

    void go () {
      last = AnimationUtils.currentAnimationTimeMillis();
      ViewCompat.postOnAnimation(this, this);
    }

    void stop () {
      stopped = true;
    }

    @Override
    public void run () {
      if (stopped) return;
      final long time = AnimationUtils.currentAnimationTimeMillis();
      passed += Math.min(MOST_STEP_MS, Math.max(0, time - last));
      last = time;
      if (passed >= duration) {
        set(1f);
        ViewCompat.postOnAnimation(this, () -> {
          if (sheet == this) finish();
        });
        return;
      }
      set(passed / (float) duration);
      ViewCompat.postOnAnimation(this, this);
    }

    private float between (float from, float to) {
      return from + (to - from) * f;
    }

    void set (float t) {
      this.t = t;
      f = t >= 1f ? 1f : 1f - (float) Math.pow(1f - t, 4.2f); // most of the way at once, a long soft end
      now.set(between(a.left, b.left), between(a.top, b.top), between(a.right, b.right), between(a.bottom, b.bottom));
      radius = back ? between(cardRadius, fromRadius) : between(fromRadius, cardRadius);
      if (elevation > 0f && Build.VERSION.SDK_INT >= 21) {
        setElevation(elevation * (back ? 1f - f : f));
        invalidateOutline();
      }
      invalidate();
    }

    private float share (float start, float end) {
      return PopupLayout.TGX101_DIM_CURVE.getInterpolation(Math.max(0f, Math.min(1f, (t - start) / (end - start))));
    }

    /** the picture is as wide as the sheet is now: nothing is cut off at its side */
    private void content (Canvas c, Paint paint, BitmapShader shader, int width, float dy, float size, float alpha) {
      if (alpha <= 0f) return;
      final float scale = now.width() / (width - 2f) * size;
      matrix.setScale(scale, scale);
      matrix.postTranslate(now.centerX() - width * scale / 2f, now.top - scale + dy);
      shader.setLocalMatrix(matrix);
      paint.setAlpha(Math.round(255 * alpha));
      c.drawRoundRect(now, radius, radius, paint);
    }

    @Override
    protected void onDraw (Canvas c) {
      final float gone = share(0f, .24f), come = share(.12f, .5f), rest = 1f - f;
      if (shade != null) shade.draw(c, now, radius, back ? 1f - f : f);
      ground.setColor(ColorUtils.fromToArgb(back ? cardColor : fromColor, back ? fromColor : cardColor, f));
      c.drawRoundRect(now, radius, radius, ground);
      // (2026-12-31): the old text is nearly gone when the new one comes — half and half they read as a muddle
      // forth: the old rows go up a little, the new ones come from below; back — the same the other way
      final float low = Screen.dp(10f), high = -Screen.dp(6f);
      content(c, oldPaint, oldShader, oldWidth, (back ? low : high) * f, 1f - (back ? .03f : .015f) * f, 1f - gone);
      content(c, newPaint, newShader, newWidth, (back ? high : low) * rest, 1f - (back ? .015f : .03f) * rest, Math.max(1f / 255f, come)); // its picture is ready from the first frame on
      final float half = rim.getStrokeWidth() / 2f;
      now.inset(half, half);
      c.drawRoundRect(now, radius - half, radius - half, rim);
      now.inset(-half, -half);
    }
  }
}
