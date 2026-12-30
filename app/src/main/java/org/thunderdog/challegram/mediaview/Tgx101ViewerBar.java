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
package org.thunderdog.challegram.mediaview;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.ui.Tgx101MessageMenu;

import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-11-29 «Клод TGX» 10:41–10:45 and the mockup claude.ai/artifact/GhmwAAugmosqjxRzqLEqPU, boards 5–7,
 * chosen: «только значки, ответить поменяй с загрузить, должно работать не отрывая палец»): the photo viewer's bottom —
 * a glass round «Share» on the left, a glass «⋮» on the right that opens upwards into a drop of icons: Reply, Save,
 * Edit, Delete (red), with a «down» arrow in the «⋮» place. Pressing «⋮» and sliding up without lifting the finger lights
 * the icon under it (a little bigger, its name on a glass tag beside it, a tick) and lifting does it; a plain tap
 * leaves the drop open.
 */
final class Tgx101ViewerBar extends FrameLayout {
  static final int ACTION_SHARE = 1, ACTION_REPLY = 2, ACTION_SAVE = 3, ACTION_EDIT = 4, ACTION_DELETE = 5;

  interface Callback {
    void onBarAction (int action);
    /** which of the drop's actions the current item allows */
    boolean barCanDo (int action);
  }

  // (tester 2026-11-30 01:07 screenshot «кнопки сильно низко к низу, нужно чуть поднять»): over the gesture bar, 12 → 22 dp
  // (user 2026-12-03, the iPhone's viewer beside ours «кнопки тоже можно сделать меньше, они сильно крупные»): 52 → 42 dp,
  // as there (~42 pt); the caption above comes 10 dp lower with them
  private static final int BUTTON_DP = 42, SIDE_DP = 16, BOTTOM_DP = 22;
  private static final int[] DROP_ACTIONS = {ACTION_REPLY, ACTION_SAVE, ACTION_EDIT, ACTION_DELETE};
  private static final int[] DROP_ICONS = {R.drawable.baseline_reply_24, R.drawable.baseline_file_download_24, R.drawable.baseline_edit_24, R.drawable.baseline_delete_24};
  private static final int[] DROP_NAMES = {R.string.Reply, R.string.Tgx101ViewerSave, R.string.Tgx101ViewerEdit, R.string.Delete};
  private static final int DELETE_COLOR = 0xffff8a80;

  private final Callback callback;
  private final ImageView share, more;
  private final LinearLayout drop;
  private final List<ImageView> dropButtons = new ArrayList<>();
  private final List<Integer> dropShown = new ArrayList<>();
  private final ImageView dropClose;
  private final TextView tag;
  private boolean open;
  private int hovered = -1;

  Tgx101ViewerBar (Context context, Callback callback) {
    super(context);
    this.callback = callback;
    setClipChildren(false);
    setClipToPadding(false);
    int size = Screen.dp(BUTTON_DP);

    share = round(context, R.drawable.tgx101_share_links_24, Lang.getString(R.string.Share)); // (user 2026-11-29) the dots-and-lines share icon
    LayoutParams sp = new LayoutParams(size, size, Gravity.BOTTOM | Gravity.LEFT);
    sp.leftMargin = Screen.dp(SIDE_DP);
    sp.bottomMargin = Screen.dp(BOTTOM_DP);
    addView(share, sp);
    share.setOnClickListener(v -> callback.onBarAction(ACTION_SHARE));

    // the drop: a glass column, its last place the «down» arrow standing where «⋮» was
    drop = new LinearLayout(context);
    drop.setOrientation(LinearLayout.VERTICAL);
    drop.setGravity(Gravity.CENTER_HORIZONTAL);
    drop.setBackground(glass(Screen.dp(BUTTON_DP / 2f), false));
    drop.setPadding(0, Screen.dp(4f), 0, 0);
    for (int i = 0; i < DROP_ACTIONS.length; i++) {
      ImageView b = icon(context, DROP_ICONS[i], Lang.getString(DROP_NAMES[i]), DROP_ACTIONS[i] == ACTION_DELETE ? DELETE_COLOR : 0xffffffff);
      final int action = DROP_ACTIONS[i];
      b.setOnClickListener(v -> pick(action));
      b.setTag(action);
      drop.addView(b, new LinearLayout.LayoutParams(size, size));
      dropButtons.add(b);
    }
    View line = new View(context);
    line.setBackgroundColor(0x33ffffff);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Screen.dp(28f), Math.max(1, Screen.dp(1f)));
    lp.topMargin = lp.bottomMargin = Screen.dp(2f);
    drop.addView(line, lp);
    dropClose = icon(context, R.drawable.tgx101_gull_down_24, Lang.getString(R.string.Tgx101ViewerHide), 0xffffffff);
    dropClose.setOnClickListener(v -> setOpen(false));
    drop.addView(dropClose, new LinearLayout.LayoutParams(size, size));
    LayoutParams dp = new LayoutParams(size, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
    dp.rightMargin = Screen.dp(SIDE_DP);
    dp.bottomMargin = Screen.dp(BOTTOM_DP);
    addView(drop, dp);
    drop.setVisibility(View.INVISIBLE);

    more = round(context, R.drawable.tgx101_gull_24, Lang.getString(R.string.Tgx101ViewerActions)); // (user 2026-11-30) the gull, mockup 2а
    LayoutParams mp = new LayoutParams(size, size, Gravity.BOTTOM | Gravity.RIGHT);
    mp.rightMargin = Screen.dp(SIDE_DP);
    mp.bottomMargin = Screen.dp(BOTTOM_DP);
    addView(more, mp);
    more.setOnTouchListener(this::onMoreTouch);

    tag = new TextView(context);
    tag.setTextColor(0xffffffff);
    tag.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    tag.setBackground(glass(Screen.dp(14f), true));
    tag.setPadding(Screen.dp(12f), Screen.dp(6f), Screen.dp(12f), Screen.dp(6f));
    tag.setAlpha(0f);
    addView(tag, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));
  }

  /** how far in from the screen's side the round buttons reach */
  static int sideReach () {
    return Screen.dp(SIDE_DP + BUTTON_DP);
  }

  /** the middle of the round buttons over the screen's bottom (the strip of thumbs stands in their row) */
  static int buttonsMiddle () {
    return Screen.dp(BOTTOM_DP + BUTTON_DP / 2f);
  }

  /** how far up from the screen's bottom the round buttons reach */
  static int topReach () {
    return Screen.dp(BOTTOM_DP + BUTTON_DP);
  }

  /** how high the bar stands over its bottom: the caption sits above it */
  static int barHeight () {
    return Screen.dp(BUTTON_DP + BOTTOM_DP + 8);
  }

  boolean isOpen () {
    return open;
  }

  // Glass

  private static GradientDrawable glass (float radius, boolean rect) {
    GradientDrawable d = new GradientDrawable();
    if (radius < 0) d.setShape(GradientDrawable.OVAL); else d.setCornerRadius(radius);
    d.setColor(0x9e1c2026);
    // (user 2026-12-30 «может, тоже добавим лёгкий ободок? не всегда их видно там, особенно со стеклом»): it was 14 %
    d.setStroke(Math.max(1, Screen.dp(1f)), 0x5cffffff);
    return d;
  }

  private static ImageView round (Context context, int iconRes, String name) {
    ImageView v = icon(context, iconRes, name, 0xffffffff);
    GradientDrawable d = glass(-1, false);
    v.setBackground(d);
    if (android.os.Build.VERSION.SDK_INT >= 21) v.setElevation(Screen.dp(2f));
    return v;
  }

  private static ImageView icon (Context context, int iconRes, String name, int color) {
    ImageView v = new ImageView(context);
    v.setImageResource(Tgx101MessageMenu.outlined(iconRes));
    v.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
    v.setScaleType(ImageView.ScaleType.CENTER);
    v.setContentDescription(name);
    v.setClickable(true);
    return v;
  }

  // The drop

  /** the actions the current item allows; the drop shows only them */
  void refreshActions () {
    dropShown.clear();
    for (ImageView b : dropButtons) {
      int action = (Integer) b.getTag();
      boolean can = callback.barCanDo(action);
      b.setVisibility(can ? View.VISIBLE : View.GONE);
      if (can) dropShown.add(action);
    }
    more.setVisibility(dropShown.isEmpty() && !open ? View.INVISIBLE : View.VISIBLE);
    share.setVisibility(callback.barCanDo(ACTION_SHARE) ? View.VISIBLE : View.INVISIBLE);
  }

  void setOpen (boolean open) {
    if (this.open == open) return;
    this.open = open;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer bar: drop " + (open ? "open" : "closed"));
    drop.animate().cancel();
    more.animate().cancel();
    if (open) {
      refreshActions();
      drop.setVisibility(View.VISIBLE);
      drop.setPivotY(drop.getHeight() > 0 ? drop.getHeight() : Screen.dp(BUTTON_DP * 5));
      drop.setPivotX(Screen.dp(BUTTON_DP / 2f));
      drop.setScaleY(.3f);
      drop.setScaleX(.9f);
      drop.setAlpha(0f);
      drop.animate().scaleY(1f).scaleX(1f).alpha(1f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
      // (user 2026-12-02 22:26 recording «мигает значок стрелки при переключении»: the «up» faded out through the «down» coming in —
      // a ◇ for a frame or two): one arrow turns over instead — the round button stays on top and rotates to «down», then the
      // column's own arrow (the same picture) takes its place
      dropClose.animate().cancel();
      dropClose.setAlpha(0f);
      more.setAlpha(1f);
      tgx101FadeMoreGlass(1f, 0f, 180); // its glass gives way to the column's, which comes in under it — never two at once
      more.animate().rotation(180f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).withEndAction(() -> {
        if (this.open) {
          dropClose.setAlpha(1f);
          more.setAlpha(0f);
          more.setRotation(0f);
          tgx101SetMoreGlass(1f);
        }
      }).start();
    } else {
      setHovered(-1);
      drop.animate().scaleY(.3f).scaleX(.9f).alpha(0f).setDuration(150).withEndAction(() -> {
        if (!this.open) drop.setVisibility(View.INVISIBLE);
      }).start();
      // the arrow turns back up: the round button takes over from the column's arrow at once and rotates
      dropClose.animate().cancel();
      dropClose.setAlpha(0f);
      more.setRotation(180f);
      // (user 2026-12-02 22:33 recording «подложка тёмная пропадает на мгновение»: the round glass faded in while the column's faded
      // out — halfway both were half there and the place showed light for 3–4 frames): the round glass is whole at once, the
      // column goes over it
      if (tgx101MoreGlassAnimator != null) tgx101MoreGlassAnimator.cancel();
      tgx101SetMoreGlass(1f);
      more.setAlpha(1f);
      more.animate().rotation(0f).setDuration(150).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }
  }

  private android.animation.ValueAnimator tgx101MoreGlassAnimator;

  private void tgx101SetMoreGlass (float alpha) {
    if (more.getBackground() != null) more.getBackground().setAlpha(Math.round(255 * Math.max(0f, Math.min(1f, alpha))));
  }

  private void tgx101FadeMoreGlass (float from, float to, long ms) {
    if (tgx101MoreGlassAnimator != null) tgx101MoreGlassAnimator.cancel();
    if (more.getBackground() != null) more.setBackground(more.getBackground().mutate());
    tgx101MoreGlassAnimator = android.animation.ValueAnimator.ofFloat(from, to);
    tgx101MoreGlassAnimator.setDuration(ms);
    tgx101MoreGlassAnimator.addUpdateListener(a -> tgx101SetMoreGlass((Float) a.getAnimatedValue()));
    tgx101MoreGlassAnimator.start();
  }

  private void pick (int action) {
    setOpen(false);
    org.thunderdog.challegram.Tgx101Diag.mark("viewer bar: action " + action);
    callback.onBarAction(action);
  }

  // Not lifting the finger: down on «⋮», slide up, lift on an icon

  private float downY;
  private boolean slid, wasOpen;
  private final int[] location = new int[2];

  @SuppressLint("ClickableViewAccessibility")
  private boolean onMoreTouch (View v, MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downY = e.getRawY();
        slid = false;
        wasOpen = open;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        setOpen(true);
        return true;
      case MotionEvent.ACTION_MOVE: {
        if (!slid && Math.abs(e.getRawY() - downY) > Screen.getTouchSlop()) slid = true;
        if (slid) setHovered(indexAt(e.getRawX(), e.getRawY()));
        return true;
      }
      case MotionEvent.ACTION_UP: {
        int at = slid ? indexAt(e.getRawX(), e.getRawY()) : -1;
        setHovered(-1);
        if (at >= 0) {
          pick((Integer) dropButtons.get(at).getTag());
        } else if (slid) {
          setOpen(false); // slid away from the icons: nothing
        } else if (wasOpen) {
          setOpen(false); // a tap on an open drop's place closes it
        }
        // a plain tap: the drop stays open
        return true;
      }
      case MotionEvent.ACTION_CANCEL:
        setHovered(-1);
        if (slid) setOpen(false);
        return true;
    }
    return true;
  }

  private int indexAt (float rawX, float rawY) {
    for (int i = 0; i < dropButtons.size(); i++) {
      View b = dropButtons.get(i);
      if (b.getVisibility() != View.VISIBLE) continue;
      b.getLocationOnScreen(location);
      // a little wider than the column: the thumb drifts left while sliding up
      if (rawX >= location[0] - Screen.dp(56f) && rawX <= location[0] + b.getWidth() + Screen.dp(16f)
        && rawY >= location[1] && rawY < location[1] + b.getHeight()) {
        return i;
      }
    }
    return -1;
  }

  private void setHovered (int index) {
    if (hovered == index) return;
    if (hovered >= 0) {
      ImageView old = dropButtons.get(hovered);
      old.setBackground(null);
      old.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
    }
    hovered = index;
    if (index < 0) {
      tag.animate().alpha(0f).setDuration(100).start();
      return;
    }
    ImageView b = dropButtons.get(index);
    GradientDrawable lit = new GradientDrawable();
    lit.setShape(GradientDrawable.OVAL);
    lit.setColor(0x40ffffff);
    b.setBackground(lit);
    b.animate().scaleX(1.12f).scaleY(1.12f).setDuration(100).start();
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
    tag.setText(b.getContentDescription());
    tag.setTextColor((Integer) b.getTag() == ACTION_DELETE ? DELETE_COLOR : 0xffffffff);
    tag.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    int[] self = new int[2];
    getLocationOnScreen(self);
    b.getLocationOnScreen(location);
    tag.setX(location[0] - self[0] - tag.getMeasuredWidth() - Screen.dp(12f));
    tag.setY(location[1] - self[1] + (b.getHeight() - tag.getMeasuredHeight()) / 2f);
    tag.animate().alpha(1f).setDuration(100).start();
  }
}
