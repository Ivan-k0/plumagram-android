package org.thunderdog.challegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.animation.Interpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.PopupLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import me.vkryl.core.lambda.RunnableData;

/**
 * TGx101 (user 2026-12-25 «когда я нажимаю на эту стрелочку… начинает расти окно вниз с языками. Не до самого конца, а
 * максимум до верхней части пробела», mockup Б «узкое окно, отмена снизу»): the languages grow out of the send button's
 * menu — the same place and width, down over the keyboard to the top of its space bar — and fold back into it.
 * <p>
 * Over the keyboard it is a window of its own that takes no focus, so the keyboard stays. The search needs the letters: the
 * card goes up above the keyboard, moves into the activity's window and only then its field takes the focus — inside one
 * window, the keyboard doesn't leave.
 */
final class Tgx101LanguageDrop implements PopupLayout.AnimatedPopupProvider {
  private static final long OPEN_MS = 340, CLOSE_MS = 320, MOVE_MS = 220;
  /** the card comes over the menu, then the menu's own shadow goes: no moment when either of them changes at once */
  private static final long COVER_MS = 110, SHADOW_MS = 100;
  private static final Interpolator GROW = androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .1f, 1f);
  private static final Interpolator FOLD = androidx.core.view.animation.PathInterpolatorCompat.create(.35f, 0f, .1f, 1f);
  private static final float RADIUS = 18f; // the menu's
  /** the share of the keyboard's height from the screen's bottom to the top of the space bar's row */
  private static final float SPACE_ROW = .33f;

  private static final int ROW_HEADER = 0, ROW_LANGUAGE = 1, ROW_EMPTY = 2;

  /** @param menu the hold menu it grows from; its popup stays under, its card hidden */
  static void open (ViewController<?> c, PopupLayout menuPopup, View menu, String current, String[] all, List<String> recents, RunnableData<String> onPick) {
    if (menuPopup.isWindowHidden() || menu.getWidth() == 0) return;
    new Tgx101LanguageDrop(c, menuPopup, menu, current, all, recents, onPick).show();
  }

  private final ViewController<?> c;
  private final Context context;
  private final PopupLayout menuPopup, popup;
  private final View menu;
  private final String current;
  private final String[] all;
  private final List<String> recents;
  private final RunnableData<String> onPick;

  private final FrameLayout root;
  private final Shade shade;
  private final Card card;
  private final EditText search;
  private final Adapter adapter;
  private final TextView cancel;
  private final LinearLayout column;
  private final RecyclerView list;
  private boolean lowAndWide;

  private final boolean hadKeyboard;
  private boolean overKeyboard; // in a window of its own now
  private boolean searching, closing, picked, shown;

  // all of it in the screen's coordinates
  private final RectF from = new RectF(), now = new RectF(), to = new RectF(), target = new RectF();
  private float ghost = 1f; // how much of the menu is seen in the card
  private ValueAnimator animator;
  private final int[] at = new int[2];

  private Tgx101LanguageDrop (ViewController<?> c, PopupLayout menuPopup, View menu, String current, String[] all, List<String> recents, RunnableData<String> onPick) {
    this.c = c;
    this.context = c.context();
    this.menuPopup = menuPopup;
    this.menu = menu;
    this.current = current;
    this.all = all;
    this.recents = recents;
    this.onPick = onPick;
    this.hadKeyboard = keyboardCover() > 0;

    popup = new PopupLayout(context);
    popup.init(true);
    overKeyboard = hadKeyboard;
    popup.tgx101CloseOnTurn = true;
    if (overKeyboard) popup.tgx101MayMoveIntoActivity();
    else popup.setNeedRootInsets();
    popup.setOverlayStatusBar(true);
    popup.setDismissOtherPopUps(false); // the menu waits under it

    root = new FrameLayout(context);
    root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.setClipChildren(false);

    menuRect(now);
    openRect(target);
    card = new Card(context, picture(menu));
    card.setClickable(true); // a tap between its rows stays in it
    root.addView(shade = new Shade(context), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.addView(card, new FrameLayout.LayoutParams(Math.round(target.width()), Math.round(target.height()), Gravity.TOP | Gravity.LEFT));

    column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    card.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    card.content = column;

    search = new org.thunderdog.challegram.widget.Tgx101Field(context);
    search.setSingleLine(true);
    search.setHint(Lang.getString(R.string.Tgx101TranslateSearch));
    search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    Tgx101SavedHomeController.styleField(search, true);
    if (!Theme.isDark()) { // the field's own tone is the card's here
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(me.vkryl.core.ColorUtils.compositeColor(windowColor(), 0x12000000));
      bg.setCornerRadius(Screen.dp(21f));
      me.vkryl.android.ViewUtils.setBackground(search, bg);
    }
    search.setFocusable(false); // see startSearch
    search.setOnClickListener(v -> startSearch());
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(42f));
    sp.setMargins(Screen.dp(12f), Screen.dp(12f), Screen.dp(12f), Screen.dp(4f));
    column.addView(search, sp);

    final int cancelHeight = Settings.tgx101MenuRow(48f);
    list = new RecyclerView(context);
    list.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    list.setItemAnimator(null);
    list.setOverScrollMode(View.OVER_SCROLL_NEVER);
    list.setClipToPadding(false);
    list.setPadding(0, 0, 0, cancelHeight + Screen.dp(4f));
    list.setAdapter(adapter = new Adapter());
    column.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

    cancel = Tgx101SavedHomeController.text(context, 15.5f, Theme.getColor(ColorId.textLink), true);
    cancel.setText(Lang.getString(R.string.Cancel));
    cancel.setGravity(Gravity.CENTER);
    cancel.setSingleLine(true);
    FrameLayout foot = new FrameLayout(context) {
      private final Paint line = new Paint();

      @Override
      protected void dispatchDraw (Canvas canvas) {
        canvas.drawColor(windowColor());
        super.dispatchDraw(canvas);
        line.setColor(Theme.separatorColor());
        canvas.drawRect(0, 0, getWidth(), Math.max(1, Screen.dp(.5f)), line);
      }
    };
    foot.setWillNotDraw(false);
    Views.setClickable(cancel);
    RippleSupport.setTransparentSelector(cancel);
    cancel.setOnClickListener(v -> popup.hideWindow(true));
    foot.addView(cancel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    card.foot = foot;
    card.addView(foot, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, cancelHeight, Gravity.TOP));

    adapter.fill("");
    search.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int st, int c1, int a) { }
      @Override public void onTextChanged (CharSequence s, int st, int b, int c1) { }
      @Override public void afterTextChanged (android.text.Editable e) {
        adapter.fill(e.toString().trim().toLowerCase(Locale.ROOT));
        list.scrollToPosition(0);
      }
    });
  }

  private void show () {
    final ViewTreeObserver.OnGlobalLayoutListener settle = this::settle;
    root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (@NonNull View v) {
        v.getViewTreeObserver().addOnGlobalLayoutListener(settle);
      }

      @Override
      public void onViewDetachedFromWindow (@NonNull View v) {
        v.getViewTreeObserver().removeGlobalOnLayoutListener(settle);
      }
    });
    root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> apply());
    Tgx101Diag.mark("languages: open, over the keyboard " + overKeyboard);
    popup.showAnimatedPopupView(root, this);
    popup.tgx101StepOver(menuPopup); // no dim of its own; closed, the menu comes back
  }

  // Places

  private int keyboardCover () {
    int cover = Tgx101Sheet.tgx101KeyboardCover(c), bar = Tgx101Sheet.tgx101NavigationInset(c);
    return cover > bar + Screen.dp(60f) ? cover : 0;
  }

  private int screenBottom () {
    View decor = c.context().getWindow().getDecorView();
    int[] p = new int[2];
    decor.getLocationOnScreen(p);
    return p[1] + decor.getHeight();
  }

  private float topRoom () {
    return HeaderView.getTopOffset() + Screen.dp(8f);
  }

  /** the menu's card, without its shadow's room */
  private void menuRect (RectF out) {
    int[] p = new int[2];
    menu.getLocationOnScreen(p);
    Rect pad = menuPadding(menu);
    out.set(p[0] + pad.left, p[1] + pad.top, p[0] + menu.getWidth() - pad.right, p[1] + menu.getHeight() - pad.bottom);
  }

  private static Rect menuPadding (View menu) {
    Rect pad = new Rect();
    Drawable background = menu.getBackground();
    if (background != null) background.getPadding(pad);
    return pad;
  }

  private void openRect (RectF out) {
    RectF m = new RectF();
    menuRect(m);
    // as wide as the menu; a menu of short words is let grow to the free side
    float width = Math.min(Math.max(m.width(), Screen.dp(236f) * Math.max(1f, Settings.tgx101RowScale())), Screen.currentWidth() - Screen.dp(16f));
    boolean right = m.centerX() >= Screen.currentWidth() / 2f;
    float left = right ? Math.max(Screen.dp(8f), m.right - width) : Math.max(Screen.dp(8f), Math.min(m.left, Screen.currentWidth() - Screen.dp(8f) - width));

    Rect bars = c.context().getRootView().getSystemInsetsWithoutIme(); // landscape: the buttons' bar at the side cut it
    if (bars != null) {
      left = Math.min(left, c.context().getRootView().getWidth() - bars.right - Screen.dp(8f) - width);
      left = Math.max(left, bars.left + Screen.dp(8f));
    }

    int cover = keyboardCover();
    float limit = cover > 0 ? screenBottom() - cover * SPACE_ROW : screenBottom() - Tgx101Sheet.tgx101NavigationInset(c) - Screen.dp(8f);
    float bottom = Math.min(limit, m.top + Screen.dp(470f));
    bottom = Math.max(bottom, m.bottom);
    float top = m.top;
    float least = Screen.dp(360f);
    if (bottom - top < least) { // no keyboard: the menu stands at the bottom, there is no room to go down
      top = Math.max(topRoom(), bottom - least);
    }
    out.set(left, top, left + width, bottom);
  }

  /** above the keyboard, for the search */
  private void searchRect (RectF out) {
    int cover = keyboardCover();
    openRect(out);
    if (cover == 0) return;
    float bottom = screenBottom() - cover - Screen.dp(8f);
    float height = Math.min(Math.min(out.height(), Screen.dp(330f)), bottom - topRoom());
    out.top = bottom - height;
    out.bottom = bottom;
    if (isLow(out)) {
      Rect bars = c.context().getRootView().getSystemInsetsWithoutIme();
      float width = out.width(), screen = c.context().getRootView().getWidth();
      if (out.centerX() >= screen / 2f) out.left = Math.max((bars != null ? bars.left : 0) + Screen.dp(8f), out.right - width * 2f);
      else out.right = Math.min(screen - (bars != null ? bars.right : 0) - Screen.dp(8f), out.left + width * 2f);
    }
  }

  private static boolean isLow (RectF rect) {
    return rect.height() < Settings.tgx101MenuRow(42f) + Settings.tgx101MenuRow(48f) + Settings.tgx101MenuRow(44f) * 1.5f;
  }

  /** (user 2026-12-25, the phone on its side) between the clock and the keyboard there is room for two rows: the field stands
   *  beside what was found, not over it, and «Cancel» isn't shown — Back and a tap beside do the same */
  private void setLowAndWide (boolean low) {
    if (lowAndWide == low) return;
    lowAndWide = low;
    column.setOrientation(low ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(low ? 0 : ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(42f), low ? 1f : 0f);
    sp.setMargins(Screen.dp(12f), Screen.dp(12f), Screen.dp(low ? 0f : 12f), Screen.dp(4f));
    search.setLayoutParams(sp);
    list.setLayoutParams(low ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f) : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    list.setPadding(0, 0, 0, low ? 0 : Settings.tgx101MenuRow(48f) + Screen.dp(4f));
    card.foot.setVisibility(low ? View.GONE : View.VISIBLE);
    adapter.notifyDataSetChanged();
  }

  /** the keyboard came, went or changed its height: the card goes where it should be now */
  private void settle () {
    if (closing || !shown || startingSearch) return;
    RectF want = new RectF();
    if (searching) searchRect(want); else openRect(want);
    setLowAndWide(searching && keyboardCover() > 0 && isLow(want));
    if (Math.abs(want.top - target.top) < 2 && Math.abs(want.bottom - target.bottom) < 2 && Math.abs(want.left - target.left) < 2) return;
    moveTo(want, 0f, MOVE_MS, PopupLayout.TGX101_IN_CURVE, null);
  }

  // Motion

  private void apply () {
    root.getLocationOnScreen(at);
    card.place(now.left - at[0], now.top - at[1], now.width(), now.height(), ghost);
    shade.place(now.left - at[0], now.top - at[1], now.width(), now.height());
  }

  private long realTime (long ms) { // the user's phone runs at 0.5×: a motion shorter than a few frames is a jerk
    float scale = 1f;
    try { scale = android.provider.Settings.Global.getFloat(context.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f); } catch (Throwable ignored) { }
    return scale > 0f && scale < 1f ? Math.round(ms / scale) : ms;
  }

  private static float part (float value, float from, float to) {
    return Math.max(0f, Math.min(1f, (value - from) / (to - from)));
  }

  private void moveTo (RectF where, float toGhost, long ms, Interpolator curve, Runnable after) {
    moveTo(where, toGhost, ms, curve, null, after);
  }

  /** @param along called on every frame with the part of the way, 0…1 by the clock */
  private void moveTo (RectF where, float toGhost, long ms, Interpolator curve, me.vkryl.core.lambda.RunnableFloat along, Runnable after) {
    if (animator != null) {
      animator.removeAllListeners();
      animator.cancel();
    }
    target.set(where);
    from.set(now);
    to.set(where);
    final float fromGhost = ghost;
    // never clipped by its own bounds on the way; on the place they are exact, so the list's end can be reached
    card.setHeight(Math.round(Math.max(card.getLayoutParams().height, Math.max(from.height(), to.height()))));
    if (!closing) card.setWidth(Math.round(to.width())); // the rows stand as they will at the end, the edge uncovers them
    animator = ValueAnimator.ofFloat(0f, 1f);
    animator.setDuration(realTime(ms));
    animator.setInterpolator(null);
    animator.addUpdateListener(a -> {
      float t = a.getAnimatedFraction(), f = curve.getInterpolation(t);
      now.set(from.left + (to.left - from.left) * f, from.top + (to.top - from.top) * f, from.right + (to.right - from.right) * f, from.bottom + (to.bottom - from.bottom) * f);
      // one set of words goes, then the other comes (Card.place): never two texts over each other
      ghost = fromGhost + (toGhost - fromGhost) * (toGhost > fromGhost ? part(t, .05f, .7f) : part(t, .08f, .6f));
      apply();
      if (along != null) along.runWithFloat(t);
    });
    animator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        now.set(to);
        ghost = toGhost;
        if (!closing) card.setHeight(Math.round(to.height()));
        apply();
        if (after != null) after.run();
      }
    });
    animator.start();
  }

  @Override
  public void prepareShowAnimation () {
    apply();
  }

  @Override
  public void launchShowAnimation (PopupLayout popup) {
    menuPopup.tgx101HoldForGrowingStep();
    if (!Card.CAN_CLIP) {
      menu.animate().alpha(0f).setDuration(150).start();
      now.set(target);
      ghost = 0f;
      apply();
      card.setAlpha(0f);
      card.animate().alpha(1f).setDuration(180).start();
      onShown();
      return;
    }
    // (user 2026-12-25 «нажимаю на кнопочку, оно мигает, а потом уже только открывается»): the menu left before this window
    // was on the screen, and the grey of the pressed row with the shadow changed in one frame. The menu stays until the
    // card has come over it; the way starts when the window has drawn itself, not while it is being laid out
    cover(0f);
    root.postOnAnimation(() -> root.postOnAnimation(() -> {
      if (closing) return;
      final float cover = (float) COVER_MS / OPEN_MS, shadow = (float) (COVER_MS + SHADOW_MS) / OPEN_MS;
      moveTo(new RectF(target), 0f, OPEN_MS, GROW, t -> {
        cover(part(t, 0f, cover));
        menu.setAlpha(1f - part(t, cover, shadow));
      }, () -> {
        cover(1f);
        menu.setAlpha(0f);
        for (int i = 0; menu instanceof ViewGroup && i < ((ViewGroup) menu).getChildCount(); i++) {
          View row = ((ViewGroup) menu).getChildAt(i);
          row.setPressed(false); // a hold opened it: the row must not come back grey
          row.jumpDrawablesToCurrentState();
        }
        onShown();
      });
    }));
  }

  private float covered = 1f;

  private void cover (float alpha) {
    covered = alpha;
    card.setAlpha(Math.max(alpha, .004f)); // drawn from the first frame: its rows are ready when they are to be seen
    shade.setAlpha(alpha);
  }

  private void onShown () {
    if (shown || closing) return;
    shown = true;
    popup.setRevealFactor(1f); // from now a tap beside it closes it
    popup.onCustomShowComplete();
    settle();
  }

  @Override
  public boolean launchHideAnimation (PopupLayout popup, me.vkryl.android.animator.FactorAnimator originalAnimator) {
    closing = true;
    if (menuLost && !picked) {
      picked = true; // the menu doesn't come back
      UI.post(() -> menuPopup.hideWindow(false));
    }
    boolean fold = !picked && Card.CAN_CLIP;
    final View chatInput = search.hasFocus() ? ((BaseActivity) context).tgx101InputToRestore() : null;
    if (search.hasFocus() && chatInput == null) {
      Keyboard.hide(search);
      fold = false; // the menu goes down with the keyboard: nothing to fold into yet
    }
    if (chatInput != null && !fold) Keyboard.show(chatInput); // straight back to the chat's field: the keyboard stays
    final boolean later = chatInput != null && fold; // changing fields costs a few frames: not in the middle of the motion
    Runnable done = () -> {
      if (!picked) menu.setAlpha(1f);
      if (later) Keyboard.show(chatInput);
      popup.onCustomHideAnimationComplete();
    };
    if (fold) {
      RectF m = new RectF();
      menuRect(m);
      final float fromCover = covered, fromMenu = menu.getAlpha();
      // the menu comes back under the card, its shadow in place of the card's; at the end the two are the same picture
      moveTo(m, 1f, CLOSE_MS, FOLD, t -> {
        float back = part(t, .55f, 1f);
        card.setAlpha(fromCover + (1f - fromCover) * part(t, 0f, .3f));
        shade.setAlpha((fromCover + (1f - fromCover) * part(t, 0f, .3f)) * (1f - back));
        menu.setAlpha(Math.max(fromMenu, back));
      }, done);
    } else {
      if (animator != null) {
        animator.removeAllListeners();
        animator.cancel();
      }
      if (!picked) menu.animate().alpha(1f).setDuration(realTime(160)).start();
      shade.animate().alpha(0f).setDuration(realTime(160)).setInterpolator(PopupLayout.TGX101_OUT_CURVE).start();
      card.animate().alpha(0f).setDuration(realTime(160)).setInterpolator(PopupLayout.TGX101_OUT_CURVE).withEndAction(done).start();
    }
    return true;
  }

  // Search

  private boolean startingSearch;
  private boolean menuLost; // it has no place without the keyboard's: cancelled, all goes at once

  private void startSearch () {
    if (searching || startingSearch || closing || !shown) return;
    Tgx101Diag.mark("languages: search");
    if (!overKeyboard) {
      focusSearch();
      return;
    }
    startingSearch = true;
    RectF up = new RectF();
    searchRect(up);
    setLowAndWide(isLow(up));
    moveTo(up, 0f, MOVE_MS, PopupLayout.TGX101_IN_CURVE, () -> {
      overKeyboard = false;
      if (menuPopup.tgx101IsMovableOverKeyboard()) { // unseen, it would still take the touches meant for the card
        menuPopup.tgx101MoveIntoActivityForInput();
        menuLost = true;
      }
      popup.tgx101MoveIntoActivityForInput();
      UI.post(() -> {
        startingSearch = false;
        if (!closing) focusSearch();
      });
    });
  }

  private void focusSearch () {
    searching = true;
    search.setFocusable(true);
    search.setFocusableInTouchMode(true);
    search.setOnClickListener(null);
    search.requestFocus();
    Keyboard.show(search);
    settle();
  }

  private void pick (String code) {
    if (closing || picked) return;
    picked = true;
    popup.tgx101HideAsDone(); // and the menu under it
    onPick.runWithData(code);
  }

  // The languages

  private final Map<String, String[]> names = new HashMap<>();

  /** its own name, and ours for it */
  private String[] namesOf (String code) {
    String[] n = names.get(code);
    if (n == null) names.put(code, n = new String[] {MessagesController.tgx101NativeName(code), Lang.tgx101LanguageName(code)});
    return n;
  }

  private boolean matches (String code, String q) {
    String[] n = namesOf(code);
    return n[0].toLowerCase(Locale.ROOT).contains(q) || n[1].toLowerCase(Locale.ROOT).contains(q)
      || Lang.getLanguageName(code, code).toLowerCase(Locale.ROOT).contains(q) || code.toLowerCase(Locale.ROOT).startsWith(q);
  }

  private final class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final List<Integer> types = new ArrayList<>();
    private final List<String> values = new ArrayList<>();

    private void add (int type, String value) {
      types.add(type);
      values.add(value);
    }

    @android.annotation.SuppressLint("NotifyDataSetChanged")
    void fill (String q) {
      types.clear();
      values.clear();
      if (q.isEmpty()) {
        LinkedHashSet<String> recent = new LinkedHashSet<>();
        recent.add(current);
        recent.addAll(recents);
        add(ROW_HEADER, Lang.getString(R.string.Tgx101TranslateRecent));
        for (String code : recent) add(ROW_LANGUAGE, code);
        add(ROW_HEADER, Lang.getString(R.string.Tgx101TranslateAll));
        for (String code : all) if (!recent.contains(code)) add(ROW_LANGUAGE, code);
      } else {
        for (String code : all) if (matches(code, q)) add(ROW_LANGUAGE, code);
        if (types.isEmpty()) add(ROW_EMPTY, Lang.getString(R.string.Tgx101TranslateNothing));
      }
      notifyDataSetChanged();
    }

    @Override public int getItemCount () { return types.size(); }
    @Override public int getItemViewType (int position) { return types.get(position); }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int type) {
      View v;
      if (type == ROW_LANGUAGE) {
        v = new Row(context);
        v.setOnClickListener(row -> pick(((Row) row).code));
      } else {
        TextView t = Tgx101SavedHomeController.text(context, type == ROW_HEADER ? 12.5f : 14f, Theme.textDecentColor(), type == ROW_HEADER);
        t.setGravity(Lang.gravity());
        t.setPadding(Screen.dp(18f), Screen.dp(type == ROW_HEADER ? 8f : 12f), Screen.dp(18f), Screen.dp(type == ROW_HEADER ? 2f : 12f));
        t.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        v = t;
      }
      return new RecyclerView.ViewHolder(v) { };
    }

    @Override
    public void onBindViewHolder (@NonNull RecyclerView.ViewHolder holder, int position) {
      if (holder.itemView instanceof Row) ((Row) holder.itemView).set(values.get(position));
      else ((TextView) holder.itemView).setText(values.get(position));
    }
  }

  /** «Deutsch … Немецкий» in one line; when the two don't fit, ours goes under */
  private final class Row extends LinearLayout {
    private final LinearLayout words;
    private final TextView own, ours;
    private final ImageView check;
    String code;

    Row (Context context) {
      super(context);
      setOrientation(HORIZONTAL);
      setGravity(Gravity.CENTER_VERTICAL);
      setPadding(Screen.dp(18f), 0, Screen.dp(18f), 0);
      setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(44f)));
      Views.setClickable(this);
      org.thunderdog.challegram.support.Tgx101PressBubble.set(this);
      own = Tgx101SavedHomeController.text(context, 16f, Theme.textAccentColor(), false);
      ours = Tgx101SavedHomeController.text(context, 13.5f, Theme.textDecentColor(), false);
      for (TextView t : new TextView[] {own, ours}) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
      }
      words = new LinearLayout(context);
      words.setGravity(Gravity.CENTER_VERTICAL);
      check = new ImageView(context);
      check.setImageResource(R.drawable.baseline_check_24);
      check.setColorFilter(Theme.getColor(ColorId.textLink));
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f));
      if (Lang.rtl()) cp.rightMargin = Screen.dp(8f); else cp.leftMargin = Screen.dp(8f);
      LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      if (Lang.rtl()) {
        addView(check, cp);
        addView(words, wp);
      } else {
        addView(words, wp);
        addView(check, cp);
      }
    }

    void set (String code) {
      this.code = code;
      String[] n = namesOf(code);
      boolean selected = code.equals(current), same = n[0].equalsIgnoreCase(n[1]);
      own.setText(n[0]);
      ours.setText(n[1]);
      ours.setVisibility(same ? GONE : VISIBLE);
      check.setVisibility(selected ? VISIBLE : GONE);
      float room = (lowAndWide ? target.width() / 2f : target.width()) - Screen.dp(36f) - (selected ? Screen.dp(28f) : 0) - Screen.dp(12f);
      boolean one = same || own.getPaint().measureText(n[0]) + ours.getPaint().measureText(n[1]) <= room;
      words.removeAllViews();
      words.setOrientation(one ? HORIZONTAL : VERTICAL);
      if (one) {
        boolean rtl = Lang.rtl();
        LinearLayout.LayoutParams first = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        // the sides by the interface, not by the name's own letters: «العربية» stood glued to «Арабский»
        own.setGravity(rtl ? Gravity.RIGHT : Gravity.LEFT);
        ours.setGravity(rtl ? Gravity.LEFT : Gravity.RIGHT);
        if (same) first = second;
        if (rtl) {
          if (!same) words.addView(ours, second);
          words.addView(own, first);
        } else {
          words.addView(own, first);
          if (!same) words.addView(ours, second);
        }
      } else {
        for (TextView t : new TextView[] {own, ours}) {
          t.setGravity(Lang.gravity());
          words.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
      }
      int height = Settings.tgx101MenuRow(one ? 44f : 54f);
      if (getLayoutParams().height != height) {
        getLayoutParams().height = height;
        requestLayout();
      }
    }
  }

  // The card

  private static int windowColor () {
    return Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark()); // the menu's own
  }

  /** the menu as it is, for the first moments of the card: kept in memory only, gone with the window */
  private static Bitmap picture (View menu) {
    try {
      Rect pad = menuPadding(menu);
      Bitmap b = Bitmap.createBitmap(menu.getWidth() - pad.left - pad.right, menu.getHeight() - pad.top - pad.bottom, Bitmap.Config.ARGB_8888);
      Canvas canvas = new Canvas(b);
      canvas.translate(-pad.left, -pad.top);
      // its rows only: its own edge would be seen inside the growing card
      if (menu instanceof ViewGroup) {
        ViewGroup group = (ViewGroup) menu;
        for (int i = 0; i < group.getChildCount(); i++) {
          View row = group.getChildAt(i);
          if (row.getVisibility() != View.VISIBLE) continue;
          canvas.save();
          canvas.translate(row.getX(), row.getY());
          row.draw(canvas);
          canvas.restore();
        }
      }
      return b;
    } catch (Throwable t) {
      Tgx101Diag.mark("languages: no picture of the menu " + t);
      return null;
    }
  }

  /** The menu's own soft shadow (MenuMoreWrap.tgx101RoundBackground), so that one can take the other's place */
  private static final class Shade extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF place = new RectF(), rect = new RectF();

    Shade (Context context) {
      super(context);
      paint.setColor(me.vkryl.core.ColorUtils.alphaColor(.035f, 0xff000000));
    }

    void place (float x, float y, float width, float height) {
      if (place.left == x && place.top == y && place.width() == width && place.height() == height) return;
      place.set(x, y, x + width, y + height);
      invalidate();
    }

    @Override
    protected void onDraw (Canvas canvas) {
      float r = Screen.dp(RADIUS);
      for (int i = 3; i >= 1; i--) {
        float g = Screen.dp(i * 1.5f);
        rect.set(place.left - g, place.top - g * .5f, place.right + g, place.bottom + g * 1.5f);
        canvas.drawRoundRect(rect, r + g, r + g, paint);
      }
    }
  }

  /** Laid out once at its largest; on the way only its outline and place change, the rows are not measured again */
  private static final class Card extends FrameLayout {
    static final boolean CAN_CLIP = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP;

    View content, foot;
    private final Bitmap menu;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private float width, height, ghost = 1f;

    Card (Context context, Bitmap menu) {
      super(context);
      this.menu = menu;
      setWillNotDraw(false);
      if (CAN_CLIP) outline();
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private void outline () {
      setClipToOutline(true);
      setOutlineProvider(new ViewOutlineProvider() {
        @Override
        public void getOutline (View view, Outline outline) {
          outline.setRoundRect(0, 0, Math.max(1, Math.round(width)), Math.max(1, Math.round(height)), Screen.dp(RADIUS));
        }
      });
    }

    void setWidth (int width) {
      if (getLayoutParams().width != width) {
        getLayoutParams().width = width;
        requestLayout();
      }
    }

    void setHeight (int height) {
      if (getLayoutParams().height != height) {
        getLayoutParams().height = height;
        requestLayout();
      }
    }

    void place (float x, float y, float width, float height, float ghost) {
      setTranslationX(x);
      setTranslationY(y);
      if (foot != null) foot.setTranslationY(height - foot.getLayoutParams().height);
      if (this.width == width && this.height == height && this.ghost == ghost) return;
      this.width = width;
      this.height = height;
      this.ghost = ghost;
      float languages = Math.max(1f - ghost / .55f, .004f);
      if (content != null) content.setAlpha(languages);
      if (foot != null) foot.setAlpha(languages);
      if (CAN_CLIP) invalidateOutline();
      invalidate();
    }

    @Override
    protected void onDraw (Canvas canvas) {
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(windowColor());
      rect.set(0, 0, width, height);
      canvas.drawRoundRect(rect, Screen.dp(RADIUS), Screen.dp(RADIUS), paint);
    }

    @Override
    protected void dispatchDraw (Canvas canvas) {
      super.dispatchDraw(canvas);
      if (menu != null && ghost > 0f) {
        picture.setAlpha(Math.round(255f * Math.max(0f, (ghost - .45f) / .55f)));
        canvas.drawBitmap(menu, width - menu.getWidth(), 0, picture);
      }
      float line = Theme.tgx101WindowEdgeWidth();
      rect.set(line / 2f, line / 2f, width - line / 2f, height - line / 2f);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(line);
      paint.setColor(Theme.tgx101WindowEdge(Theme.isDark()));
      canvas.drawRoundRect(rect, Screen.dp(RADIUS), Screen.dp(RADIUS), paint);
    }
  }
}
