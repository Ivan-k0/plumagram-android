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
 */
package org.thunderdog.challegram.ui;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import java.util.Collections;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-11-29 «Плашки фото/видео пусть прячутся при прокрутке. И их переделай под сегмент», «нет в ползунке
 * даты», «плохая анимация щипка», «позиция в галерее должна сохраняться… стрелка как в чатах?»): everything drawn over the
 * profile's «Media» grid. The list itself has no wrapper (the profile routes touches into it), so this is a decoration
 * that draws over the cells and an item touch listener that takes the taps and drags meant for it:
 *  - the «All / Photos / Videos» segment (approved mockup «Переключатель реакций», variant 2 «Сегмент, как iOS») with the
 *    columns pill and the calendar. The list's first row only keeps the room for it; the segment itself is always drawn
 *    here: at that row while the row is on screen, otherwise floating right under the profile's tabs — it leaves upwards
 *    while the list goes to older media and comes back as soon as the list goes back (the browser tabs' way);
 *  - the right-side scroll thumb with the month of the top media next to it; the thumb can be dragged;
 *  - the old grid's picture during a pinch step (the new grid grows out of it, see {@link #startPinchSnapshot});
 *  - the round «down» arrow to the place the gallery was left at (user 2026-11-29 «профиль должен открываться как
 *    положено, но появляется стрелка, что ведёт на место, где был в последний раз»).
 */
final class Tgx101MediaGridOverlay extends RecyclerView.ItemDecoration implements RecyclerView.OnItemTouchListener {
  interface Host {
    int filterMode ();
    void setFilterMode (int mode);
    int columns ();
    void openCalendar ();
    /** The visible top of the list (below the profile's tabs and their shadow), in the list's coordinates */
    int itemsBound ();
    /** The month label of the media at that adapter position or the closest one after it, null if there's none */
    String monthAt (int position);
    /** Called after the thumb moved the list, so the profile's header follows */
    void afterThumbScroll ();
    /** The bottom of the profile's tabs strip in the list's coordinates (user 2026-11-29 «плашка должна прилипать к шапке») */
    int stripBottom ();
    /** The «▦ N» pill was tapped (user 2026-11-29 «кнопка отображения сетки должна быть кликабельна») */
    void nextColumns ();
    /** The round arrow was tapped */
    void onArrowClick ();
  }

  static final float BAND_HEIGHT = 50f;
  private static final float SEGMENT_TOP = 9f, SEGMENT_HEIGHT = 36f, SIDE = 12f, GAP = 6f;

  private final RecyclerView list;
  private final Host host;
  private final int touchSlop;

  Tgx101MediaGridOverlay (RecyclerView list, Host host) {
    this.list = list;
    this.host = host;
    this.touchSlop = ViewConfiguration.get(list.getContext()).getScaledTouchSlop();
    list.addItemDecoration(this);
    list.addOnItemTouchListener(this);
    list.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        onListScrolled(dy);
      }

      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
          settleBand();
          scheduleThumbHide();
        } else {
          list.removeCallbacks(hideThumb);
        }
      }
    });
  }

  // State

  private float hide; // 0 — the floating segment is in place, 1 — gone up
  private ValueAnimator hideAnimator;
  private boolean lastFloatingShown = true;
  private float thumbAlpha;
  private ValueAnimator thumbAnimator;
  private boolean draggingThumb;
  private float thumbGrabOffset;
  private float selection = -1f; // the segment's thumb position, 0…2
  private ValueAnimator selectionAnimator;
  private boolean arrowVisible;
  private float arrowAlpha;
  private ValueAnimator arrowAnimator;
  private boolean skipDraw;

  private Bitmap snapshot;
  private float snapshotScale, snapshotPivotX, snapshotPivotY, snapshotAlpha;
  private ValueAnimator snapshotAnimator;

  void setSkipDraw (boolean skip) {
    this.skipDraw = skip;
  }

  /** The filter changed: the segment's white thumb moves to it */
  void onFilterChanged () {
    int mode = host.filterMode();
    if (selection < 0f) {
      selection = mode;
      list.invalidate();
      return;
    }
    if (selectionAnimator != null) selectionAnimator.cancel();
    selectionAnimator = ValueAnimator.ofFloat(selection, mode);
    selectionAnimator.setDuration(200);
    selectionAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    selectionAnimator.addUpdateListener(a -> {
      selection = (float) a.getAnimatedValue();
      list.invalidate();
    });
    selectionAnimator.start();
  }

  void setArrowVisible (boolean visible) {
    if (this.arrowVisible == visible) return;
    this.arrowVisible = visible;
    if (arrowAnimator != null) arrowAnimator.cancel();
    arrowAnimator = ValueAnimator.ofFloat(arrowAlpha, visible ? 1f : 0f);
    arrowAnimator.setDuration(180);
    arrowAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    arrowAnimator.addUpdateListener(a -> {
      arrowAlpha = (float) a.getAnimatedValue();
      list.invalidate();
    });
    arrowAnimator.start();
  }

  // Geometry

  /** Where the first row (the room for the segment) is now, or {@link Integer#MIN_VALUE} if it's off screen */
  private int rowBandTop () {
    RecyclerView.LayoutManager manager = list.getLayoutManager();
    View view = manager != null ? manager.findViewByPosition(0) : null;
    if (view == null) return Integer.MIN_VALUE;
    return view.getBottom() - Screen.dp(BAND_HEIGHT);
  }

  private int naturalTop () {
    return host.stripBottom(); // right under the tabs, over their shadow — no gap the grid shows through
  }

  private float bandTop () {
    float floating = naturalTop() - hide * Screen.dp(BAND_HEIGHT);
    int row = rowBandTop();
    return row == Integer.MIN_VALUE ? floating : Math.max(floating, row);
  }

  private boolean isRowOnScreen () {
    int row = rowBandTop();
    return row != Integer.MIN_VALUE && row + Screen.dp(BAND_HEIGHT) > naturalTop();
  }

  private float bandAlpha (float top) {
    return Math.max(0f, Math.min(1f, (top - (naturalTop() - Screen.dp(BAND_HEIGHT))) / Screen.dp(BAND_HEIGHT)));
  }

  private final RectF segmentRect = new RectF(), columnsRect = new RectF(), calendarRect = new RectF(), tmpRect = new RectF();

  private void layoutBand (float top) {
    int width = list.getMeasuredWidth();
    float segTop = top + Screen.dp(SEGMENT_TOP), segBottom = segTop + Screen.dp(SEGMENT_HEIGHT);
    float right = width - Screen.dp(SIDE);
    calendarRect.set(right - Screen.dp(SEGMENT_HEIGHT), segTop, right, segBottom);
    right = calendarRect.left - Screen.dp(GAP);
    TextPaint paint = mediumPaint(13f);
    float columnsWidth = paint.measureText(columnsText()) + Screen.dp(24f);
    columnsRect.set(right - columnsWidth, segTop, right, segBottom);
    right = columnsRect.left - Screen.dp(GAP + 2f);
    segmentRect.set(Screen.dp(SIDE), segTop, right, segBottom);
  }

  private final TextPaint medium = new TextPaint(Paint.ANTI_ALIAS_FLAG), regular = new TextPaint(Paint.ANTI_ALIAS_FLAG);

  private TextPaint mediumPaint (float sizeDp) {
    medium.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    medium.setTextSize(Screen.dp(sizeDp));
    return medium;
  }

  private TextPaint regularPaint (float sizeDp) {
    regular.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    regular.setTextSize(Screen.dp(sizeDp));
    return regular;
  }

  private String columnsText () {
    return "▦ " + host.columns();
  }

  // Scroll

  private void onListScrolled (int dy) {
    if (dy != 0 && !draggingThumb) {
      // TGx101 (user 2026-12-09 «плашка… чтобы подъезжала плавно и при этом не тормозила список»; video 12:31: it went
      // 1:1 with the scroll and 0.16 s after the last move finished itself in 0.18 s while the list was still flying —
      // it popped in a frame): the floating segment now goes by the direction only — a few dp towards the older media
      // and it slides away, a few dp back and it slides in, each time with its own 220 ms glide over the grid
      if ((dy > 0) != (tgx101DirAccum > 0)) tgx101DirAccum = 0;
      tgx101DirAccum += dy;
      float to = hide;
      if (tgx101DirAccum > Screen.dp(12f)) to = 1f;
      else if (tgx101DirAccum < -Screen.dp(6f)) to = 0f;
      if (to != hideTarget) {
        hideTarget = to;
        animateHide(to);
      }
    }
    boolean rowOnScreen = isRowOnScreen();
    if (dy != 0 && !rowOnScreen) {
      showThumb();
    }
    if (rowOnScreen && thumbAlpha > 0f && !draggingThumb) {
      scheduleThumbHide();
    }
    checkFloatingShown();
  }

  private int firstVisiblePosition () {
    RecyclerView.LayoutManager manager = list.getLayoutManager();
    return manager instanceof androidx.recyclerview.widget.LinearLayoutManager ? ((androidx.recyclerview.widget.LinearLayoutManager) manager).findFirstVisibleItemPosition() : -1;
  }

  private void checkFloatingShown () {
    boolean shown = isRowOnScreen() || hide < .5f;
    if (lastFloatingShown != shown) {
      lastFloatingShown = shown;
      Tgx101Diag.mark("media segment: " + (shown ? "shown" : "hidden") + (isRowOnScreen() ? " (the row is on screen)" : " (floating)"));
    }
  }

  private final Runnable settle = this::settleBand;

  private void settleBand () {
    if (hide == 0f || hide == 1f || (hideAnimator != null && hideAnimator.isRunning())) return;
    animateHide(hide < .5f ? 0f : 1f);
  }

  private int tgx101DirAccum;
  private float hideTarget;

  private void animateHide (float to) {
    hideTarget = to;
    if (hideAnimator != null) hideAnimator.cancel();
    hideAnimator = ValueAnimator.ofFloat(hide, to);
    hideAnimator.setDuration(Math.round(220 * Math.abs(to - hide)) + 40);
    hideAnimator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f));
    hideAnimator.addUpdateListener(a -> {
      hide = (float) a.getAnimatedValue();
      checkFloatingShown();
      list.invalidate();
    });
    hideAnimator.start();
  }

  // Thumb

  private final Runnable hideThumb = () -> animateThumb(0f);

  private void showThumb () {
    if (host.monthAt(0) == null) return; // nothing to scroll through (a person's video 2026-12-27: the knob over «No media to show»)
    list.removeCallbacks(hideThumb);
    if (thumbAlpha != 1f && (thumbAnimator == null || !thumbAnimator.isRunning() || thumbTarget != 1f)) {
      animateThumb(1f);
    }
  }

  private void scheduleThumbHide () {
    list.removeCallbacks(hideThumb);
    if (!draggingThumb) {
      list.postDelayed(hideThumb, 1200);
    }
  }

  private float thumbTarget;

  private void animateThumb (float to) {
    if (thumbAnimator != null) thumbAnimator.cancel();
    thumbTarget = to;
    thumbAnimator = ValueAnimator.ofFloat(thumbAlpha, to);
    thumbAnimator.setDuration(to == 1f ? 120 : 260);
    thumbAnimator.addUpdateListener(a -> {
      thumbAlpha = (float) a.getAnimatedValue();
      list.invalidate();
    });
    thumbAnimator.start();
  }

  private float trackTop () {
    // under the row «All / Photos / Videos» while it's there: the knob came over it at the top of the grid (recorded 2026-12-27)
    return Math.max(host.itemsBound(), bandTop() + Screen.dp(BAND_HEIGHT)) + Screen.dp(8f);
  }

  private float trackBottom () {
    return list.getMeasuredHeight() - list.getPaddingBottom() - Screen.dp(12f);
  }

  private float thumbHeight () {
    return Screen.dp(KNOB);
  }

  // TGx101 (user 2026-12-09, mockup «Медиа: пузырёк с датой и ручка», variant «А» — «как в эталоне»; «ручку более явную, а
  // не просто серую полоску»): the thumb is a round knob with ⇅ by the right edge and a white capsule with the month
  // beside it — both drawn while the grid scrolls, the knob is what the finger takes
  private static final float KNOB = 36f;

  private float scrollFraction () {
    // the first row carries the whole height of the profile's header: the way through it is not a way through the media, and
    // it swelled the list's estimate — the knob went down while the grid was coming to its top
    RecyclerView.LayoutManager manager = list.getLayoutManager();
    int count = manager != null ? manager.getItemCount() : 0;
    if (count == 0 || manager.findViewByPosition(0) != null) return 0f;
    int whole = list.computeVerticalScrollRange();
    float first = whole / (float) count; // the estimate counts it as one more row
    float range = whole - list.computeVerticalScrollExtent() - first;
    if (range <= 0) return 0f;
    return Math.max(0f, Math.min(1f, (list.computeVerticalScrollOffset() - first) / range));
  }

  private float dragThumbTop = -1f;

  private float thumbTop () {
    if (draggingThumb && dragThumbTop >= 0f) return dragThumbTop;
    float space = trackBottom() - trackTop() - thumbHeight();
    return trackTop() + Math.max(0f, space) * scrollFraction();
  }

  private void dragThumbTo (float y) {
    float space = trackBottom() - trackTop() - thumbHeight();
    if (space <= 0f) return;
    float top = Math.max(trackTop(), Math.min(trackTop() + space, y - thumbGrabOffset));
    dragThumbTop = top;
    float fraction = (top - trackTop()) / space;
    int range = list.computeVerticalScrollRange() - list.computeVerticalScrollExtent();
    int target = Math.round(fraction * range);
    int diff = target - list.computeVerticalScrollOffset();
    if (diff != 0) {
      list.scrollBy(0, diff);
      host.afterThumbScroll();
    }
    list.invalidate();
  }

  private void updateExclusion (float thumbTop) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
    if (thumbAlpha > 0f) {
      int width = list.getMeasuredWidth();
      Rect rect = new Rect(width - Screen.dp(KNOB + 12f), (int) thumbTop - Screen.dp(8f), width, (int) (thumbTop + thumbHeight()) + Screen.dp(8f));
      if (!rect.equals(lastExclusion)) {
        lastExclusion = rect;
        list.setSystemGestureExclusionRects(Collections.singletonList(rect));
      }
    } else if (lastExclusion != null) {
      lastExclusion = null;
      list.setSystemGestureExclusionRects(Collections.emptyList());
    }
  }

  private Rect lastExclusion;

  // Pinch

  /**
   * The grid got another column count under the fingers: the old grid's picture is drawn over the new grid and goes
   * from the size it was seen at to the new cells' size around the pinch point while it fades out; the new grid stays
   * at its own size under it, so no empty edges show (phone video 2026-11-29 09:27)
   */
  void startPinchSnapshot (Bitmap bitmap, float fromScale, float toScale, float pivotX, float pivotY, long duration) {
    clearSnapshot();
    snapshot = bitmap;
    snapshotScale = fromScale;
    snapshotPivotX = pivotX;
    snapshotPivotY = pivotY;
    snapshotAlpha = 1f;
    snapshotAnimator = ValueAnimator.ofFloat(1f, 0f);
    snapshotAnimator.setDuration(duration);
    snapshotAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    final Bitmap own = bitmap;
    snapshotAnimator.addUpdateListener(a -> {
      snapshotAlpha = (float) a.getAnimatedValue();
      snapshotScale = fromScale + (toScale - fromScale) * (1f - snapshotAlpha);
      list.invalidate();
    });
    snapshotAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (snapshot == own) clearSnapshot();
      }
    });
    snapshotAnimator.start();
  }

  private void clearSnapshot () {
    if (snapshotAnimator != null) {
      ValueAnimator animator = snapshotAnimator;
      snapshotAnimator = null;
      animator.cancel();
    }
    if (snapshot != null) {
      snapshot.recycle();
      snapshot = null;
    }
    list.invalidate();
  }

  // Drawing

  private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
  private final Paint shadow = new Paint();
  private int shadowColor;
  private Paint iconPaint;
  private int iconPaintColor;
  private final Rect srcRect = new Rect(), dstRect = new Rect();

  @Override
  public void onDrawOver (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
    if (skipDraw) return;
    if (snapshot != null && !snapshot.isRecycled() && snapshotAlpha > 0f) {
      c.save();
      c.scale(snapshotScale, snapshotScale, snapshotPivotX, snapshotPivotY);
      bitmapPaint.setAlpha((int) (255 * snapshotAlpha));
      srcRect.set(0, 0, snapshot.getWidth(), snapshot.getHeight());
      dstRect.set(0, 0, parent.getMeasuredWidth(), parent.getMeasuredHeight());
      c.drawBitmap(snapshot, srcRect, dstRect, bitmapPaint);
      c.restore();
    }
    // the pinch scales the whole list: the controls stay their own size
    c.save();
    float sx = parent.getScaleX(), sy = parent.getScaleY();
    if (sx != 1f || sy != 1f) {
      c.scale(1f / sx, 1f / sy, parent.getPivotX(), parent.getPivotY());
    }
    drawBand(c);
    drawThumb(c);
    drawArrow(c);
    c.restore();
  }

  private int trackColor () {
    int text = Theme.getColor(ColorId.text);
    return ColorUtils.compositeColor(Theme.fillingColor(), ColorUtils.alphaColor(Theme.isDark() ? .10f : .07f, text));
  }

  private int thumbColor () {
    return Theme.isDark() ? ColorUtils.compositeColor(Theme.fillingColor(), ColorUtils.alphaColor(.20f, Theme.getColor(ColorId.text))) : Theme.fillingColor();
  }

  private void drawBand (Canvas c) {
    float top = bandTop();
    float alpha = bandAlpha(top);
    if (alpha <= 0f) return;
    int width = list.getMeasuredWidth();
    int bandHeight = Screen.dp(BAND_HEIGHT);
    int row = rowBandTop();
    boolean floating = row == Integer.MIN_VALUE || top > row + .5f;
    c.save();
    if (floating) {
      c.clipRect(0, naturalTop(), width, list.getMeasuredHeight());
    }
    layoutBand(top);
    fill.setColor(ColorUtils.alphaColor(alpha, Theme.fillingColor()));
    c.drawRect(0, top, width, top + bandHeight, fill);
    if (floating) {
      int color = ColorUtils.alphaColor(alpha * .10f, 0xff000000);
      if (shadowColor != color) {
        shadowColor = color;
        shadow.setShader(new LinearGradient(0, 0, 0, Screen.dp(4f), color, 0, Shader.TileMode.CLAMP));
      }
      c.save();
      c.translate(0, top + bandHeight);
      c.drawRect(0, 0, width, Screen.dp(4f), shadow);
      c.restore();
    }

    // segment track
    float trackRadius = Screen.dp(12f);
    fill.setColor(ColorUtils.alphaColor(alpha, trackColor()));
    c.drawRoundRect(segmentRect, trackRadius, trackRadius, fill);
    if (selection < 0f) selection = host.filterMode();
    float inset = Screen.dp(3f);
    float segWidth = (segmentRect.width() - inset * 2) / 3f;
    float thumbLeft = segmentRect.left + inset + segWidth * selection;
    tmpRect.set(thumbLeft, segmentRect.top + inset, thumbLeft + segWidth, segmentRect.bottom - inset);
    float thumbRadius = Screen.dp(9f);
    if (!Theme.isDark()) {
      tmpRect.offset(0, Screen.dp(1f));
      fill.setColor(ColorUtils.alphaColor(alpha * .10f, 0xff000000));
      c.drawRoundRect(tmpRect, thumbRadius, thumbRadius, fill);
      tmpRect.offset(0, -Screen.dp(1f));
    }
    fill.setColor(ColorUtils.alphaColor(alpha, thumbColor()));
    c.drawRoundRect(tmpRect, thumbRadius, thumbRadius, fill);

    int[] labels = {R.string.Tgx101MediaAll, R.string.Tgx101MediaPhotos, R.string.Tgx101MediaVideos};
    int textColor = Theme.getColor(ColorId.text), lightColor = Theme.getColor(ColorId.textLight);
    for (int i = 0; i < 3; i++) {
      float closeness = Math.max(0f, 1f - Math.abs(selection - i));
      boolean selected = closeness >= .5f;
      TextPaint paint = selected ? mediumPaint(13.5f) : regularPaint(13.5f);
      int color = ColorUtils.fromToArgb(lightColor, textColor, closeness);
      paint.setColor(ColorUtils.alphaColor(alpha, color));
      String text = Lang.getString(labels[i]);
      float cx = segmentRect.left + inset + segWidth * i + segWidth / 2f;
      float textWidth = paint.measureText(text);
      c.drawText(text, cx - textWidth / 2f, segmentRect.centerY() - (paint.descent() + paint.ascent()) / 2f, paint);
    }

    // columns pill
    fill.setColor(ColorUtils.alphaColor(alpha, trackColor()));
    c.drawRoundRect(columnsRect, trackRadius, trackRadius, fill);
    TextPaint paint = mediumPaint(13f);
    paint.setColor(ColorUtils.alphaColor(alpha, lightColor));
    String columns = columnsText();
    c.drawText(columns, columnsRect.centerX() - paint.measureText(columns) / 2f, columnsRect.centerY() - (paint.descent() + paint.ascent()) / 2f, paint);

    // calendar
    c.drawRoundRect(calendarRect, trackRadius, trackRadius, fill);
    Drawable icon = Drawables.get(R.drawable.baseline_date_range_24);
    int iconColor = ColorUtils.alphaColor(alpha, Theme.getColor(ColorId.icon));
    if (iconPaint == null || iconPaintColor != iconColor) {
      iconPaintColor = iconColor;
      iconPaint = Paints.createPorterDuffPaint(iconPaint, iconColor);
    }
    Drawables.drawCentered(c, icon, calendarRect.centerX(), calendarRect.centerY(), iconPaint);
    c.restore();
  }

  private final RectF bubbleRect = new RectF();

  // (user 2026-11-29 video «дата должна плавно передвигаться»): the thumb's place comes from the list's own estimate,
  // which jumps with the day headers of other heights and with each page loaded — the thumb and its date bubble jumped
  // with it. They now ease after the place (≈ 70 ms to cover two thirds of the way); under the finger they follow it as is
  private float shownTop = -1f;
  private long shownAt;

  private float tgx101SmoothTop (float target) {
    long now = android.os.SystemClock.uptimeMillis();
    if (draggingThumb || shownAt == 0 || now - shownAt > 400) {
      shownTop = target;
    } else {
      float dt = Math.max(1f, now - shownAt);
      float k = 1f - (float) Math.exp(-dt / 70f);
      shownTop += (target - shownTop) * k;
      if (Math.abs(target - shownTop) < .5f) {
        shownTop = target;
      } else {
        list.postInvalidateOnAnimation();
      }
    }
    shownAt = now;
    return shownTop;
  }

  private void drawThumb (Canvas c) {
    if (thumbAlpha <= 0f || isRowOnScreen() && !draggingThumb) {
      updateExclusion(0f);
      if (thumbAlpha <= 0f) return;
      if (isRowOnScreen() && !draggingThumb) return;
    }
    int width = list.getMeasuredWidth();
    // (the same video «Ползунок пропадает под некоторыми полями в профилях»): the profile's tabs move with the finger, the knob
    // eased after them and went under them. Only its way along the track is eased, the track's own top is taken as is
    float top = trackTop() + tgx101SmoothTop(thumbTop() - trackTop());
    updateExclusion(top);
    float knob = Screen.dp(KNOB);
    float right = width - Screen.dp(6f);
    float cx = right - knob / 2f, cy = top + knob / 2f;
    float r = knob / 2f * (draggingThumb ? 1.08f : 1f);
    int text = Theme.getColor(ColorId.text);
    if (!Theme.isDark()) {
      fill.setColor(ColorUtils.alphaColor(thumbAlpha * .16f, 0xff000000));
      c.drawCircle(cx, cy + Screen.dp(1.5f), r + Screen.dp(.5f), fill);
    }
    fill.setColor(ColorUtils.alphaColor(thumbAlpha, thumbColor()));
    c.drawCircle(cx, cy, r, fill);
    // ⇅: two chevrons in the accent colour
    if (knobPaint == null) {
      knobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      knobPaint.setStyle(Paint.Style.STROKE);
      knobPaint.setStrokeCap(Paint.Cap.ROUND);
      knobPaint.setStrokeJoin(Paint.Join.ROUND);
    }
    knobPaint.setStrokeWidth(Screen.dp(2f));
    knobPaint.setColor(ColorUtils.alphaColor(thumbAlpha, Theme.getColor(ColorId.textLink)));
    float w = Screen.dp(5f), h = Screen.dp(3f), gap = Screen.dp(3.5f);
    knobPath.reset();
    knobPath.moveTo(cx - w, cy - gap);
    knobPath.lineTo(cx, cy - gap - h * 1.4f);
    knobPath.lineTo(cx + w, cy - gap);
    knobPath.moveTo(cx - w, cy + gap);
    knobPath.lineTo(cx, cy + gap + h * 1.4f);
    knobPath.lineTo(cx + w, cy + gap);
    c.drawPath(knobPath, knobPaint);
    tmpRect.set(right - knob, top, right, top + knob);

    String month = host.monthAt(topVisiblePosition());
    if (month == null) return;
    if (month.endsWith(" г.")) month = month.substring(0, month.length() - 3); // «Декабрь 2026», as the reference
    TextPaint paint = mediumPaint(13f);
    float textWidth = paint.measureText(month);
    float bubbleHeight = Screen.dp(32f);
    float bubbleRight = right - knob - Screen.dp(8f);
    bubbleRect.set(bubbleRight - textWidth - Screen.dp(26f), cy - bubbleHeight / 2f, bubbleRight, cy + bubbleHeight / 2f);
    if (!Theme.isDark()) {
      bubbleRect.offset(0, Screen.dp(1.5f));
      fill.setColor(ColorUtils.alphaColor(thumbAlpha * .14f, 0xff000000));
      c.drawRoundRect(bubbleRect, bubbleHeight / 2f, bubbleHeight / 2f, fill);
      bubbleRect.offset(0, -Screen.dp(1.5f));
    }
    fill.setColor(ColorUtils.alphaColor(thumbAlpha, thumbColor()));
    c.drawRoundRect(bubbleRect, bubbleHeight / 2f, bubbleHeight / 2f, fill);
    paint.setColor(ColorUtils.alphaColor(thumbAlpha, text));
    c.drawText(month, bubbleRect.left + Screen.dp(13f), cy - (paint.descent() + paint.ascent()) / 2f, paint);
  }

  private Paint knobPaint;
  private final android.graphics.Path knobPath = new android.graphics.Path();

  private int topVisiblePosition () {
    View view = list.findChildViewUnder(list.getMeasuredWidth() / 2f, host.itemsBound() + Screen.dp(BAND_HEIGHT) * (1f - hide) + Screen.dp(4f));
    if (view == null) return firstVisiblePosition();
    return list.getChildAdapterPosition(view);
  }

  private final RectF arrowRect = new RectF();

  private void layoutArrow () {
    float size = Screen.dp(44f);
    float right = list.getMeasuredWidth() - Screen.dp(20f);
    float bottom = list.getMeasuredHeight() - list.getPaddingBottom() - Screen.dp(20f);
    arrowRect.set(right - size, bottom - size, right, bottom);
  }

  private Paint arrowPaint;
  private int arrowPaintColor;

  private void drawArrow (Canvas c) {
    if (arrowAlpha <= 0f) return;
    layoutArrow();
    float radius = arrowRect.width() / 2f;
    if (!Theme.isDark()) {
      fill.setColor(ColorUtils.alphaColor(arrowAlpha * .14f, 0xff000000));
      c.drawCircle(arrowRect.centerX(), arrowRect.centerY() + Screen.dp(1.5f), radius + Screen.dp(.5f), fill);
    }
    fill.setColor(ColorUtils.alphaColor(arrowAlpha, Theme.isDark() ? thumbColor() : Theme.fillingColor()));
    c.drawCircle(arrowRect.centerX(), arrowRect.centerY(), radius, fill);
    int color = ColorUtils.alphaColor(arrowAlpha, Theme.getColor(ColorId.icon));
    if (arrowPaint == null || arrowPaintColor != color) {
      arrowPaintColor = color;
      arrowPaint = Paints.createPorterDuffPaint(arrowPaint, color);
    }
    Drawables.drawCentered(c, Drawables.get(R.drawable.baseline_arrow_downward_24), arrowRect.centerX(), arrowRect.centerY(), arrowPaint);
  }

  // Touch

  private static final int TARGET_NONE = 0, TARGET_SEGMENT = 1, TARGET_CALENDAR = 2, TARGET_THUMB = 3, TARGET_ARROW = 4, TARGET_COLUMNS = 5;
  private int target = TARGET_NONE;
  private float downX, downY, lastY;
  private boolean dragging;
  private int bandTapPending = TARGET_NONE;

  private int findTarget (float x, float y) {
    if (arrowAlpha > .5f) {
      layoutArrow();
      tmpRect.set(arrowRect);
      tmpRect.inset(-Screen.dp(6f), -Screen.dp(6f));
      // (2026-12-24) at the profile's top the grid lies under the profile's rows, and it gets their touches too: a tap there on
      // the arrow nobody sees threw the profile down to the media
      if (arrowRect.centerY() > naturalTop() && tmpRect.contains(x, y)) return TARGET_ARROW;
    }
    if (thumbAlpha > .3f && !isRowOnScreen() && x >= list.getMeasuredWidth() - Screen.dp(KNOB + 18f)) {
      float top = thumbTop();
      if (y >= top - Screen.dp(20f) && y <= top + thumbHeight() + Screen.dp(20f)) {
        thumbGrabOffset = Math.max(0f, Math.min(thumbHeight(), y - top));
        return TARGET_THUMB;
      }
    }
    float top = bandTop();
    if (bandAlpha(top) > .5f) {
      layoutBand(top);
      float bottom = top + Screen.dp(BAND_HEIGHT);
      if (y >= Math.max(top, naturalTop()) && y <= bottom) {
        if (x >= segmentRect.left && x <= segmentRect.right) return TARGET_SEGMENT;
        if (x >= calendarRect.left - Screen.dp(GAP / 2f)) return TARGET_CALENDAR;
        return TARGET_COLUMNS; // the band takes its own taps, nothing under it is opened
      }
    }
    return TARGET_NONE;
  }

  @Override
  public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
    if (e.getPointerCount() > 1) {
      if (target == TARGET_THUMB) endThumbDrag();
      target = TARGET_NONE;
      return false;
    }
    // (user 2026-12-09 «область свайпа должна быть везде в профиле… свайпаю по плашке все/фото/видео — свайпа не
    // происходит»): the band and the arrow no longer take the finger on the down — the drag goes on as anywhere in the
    // profile (the header, the fling, the tabs' pager). Only a tap on them is theirs: it's taken on the up, which also
    // cancels the media cell under it
    if (bandTapPending != TARGET_NONE) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_MOVE:
          if (Math.abs(e.getX() - downX) > touchSlop || Math.abs(e.getY() - downY) > touchSlop) bandTapPending = TARGET_NONE;
          return false;
        case MotionEvent.ACTION_UP: {
          target = bandTapPending;
          bandTapPending = TARGET_NONE;
          performTap(e.getX(), e.getY());
          target = TARGET_NONE;
          return true;
        }
        case MotionEvent.ACTION_CANCEL:
          bandTapPending = TARGET_NONE;
          return false;
      }
    }
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      target = findTarget(e.getX(), e.getY());
      downX = e.getX();
      downY = lastY = e.getY();
      dragging = false;
      bandTapPending = TARGET_NONE;
      if (target != TARGET_NONE && target != TARGET_THUMB) {
        bandTapPending = target;
        target = TARGET_NONE;
        return false;
      }
      if (target == TARGET_THUMB) {
        draggingThumb = true;
        dragThumbTop = thumbTop();
        rv.stopScroll();
        if (rv.getParent() != null) rv.getParent().requestDisallowInterceptTouchEvent(true);
        list.removeCallbacks(hideThumb);
        org.thunderdog.challegram.tool.Tgx101Haptics.feedback(rv, HapticFeedbackConstants.VIRTUAL_KEY);
        Tgx101Diag.mark("media thumb: grabbed");
        list.invalidate();
      }
      return target != TARGET_NONE;
    }
    return false;
  }

  @Override
  public void onTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_MOVE: {
        if (target == TARGET_THUMB) {
          dragThumbTo(e.getY());
        } else if (target != TARGET_NONE) {
          if (!dragging && Math.abs(e.getY() - downY) > touchSlop) {
            dragging = true;
          }
          if (dragging) {
            // a drag that started on the segment still moves the list (no fling — rare)
            int dy = Math.round(lastY - e.getY());
            if (dy != 0) {
              rv.scrollBy(0, dy);
              host.afterThumbScroll();
            }
          }
        }
        lastY = e.getY();
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (target == TARGET_THUMB) {
          endThumbDrag();
        } else if (!dragging && Math.abs(e.getX() - downX) <= touchSlop) {
          performTap(e.getX(), e.getY());
        }
        target = TARGET_NONE;
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (target == TARGET_THUMB) endThumbDrag();
        target = TARGET_NONE;
        break;
      }
    }
  }

  private void endThumbDrag () {
    draggingThumb = false;
    dragThumbTop = -1f;
    Tgx101Diag.mark("media thumb: let go at " + Math.round(scrollFraction() * 100) + "%");
    scheduleThumbHide();
    list.invalidate();
  }

  private void performTap (float x, float y) {
    switch (target) {
      case TARGET_SEGMENT: {
        float inset = Screen.dp(3f);
        float segWidth = (segmentRect.width() - inset * 2) / 3f;
        int mode = (int) Math.max(0, Math.min(2, Math.floor((x - segmentRect.left - inset) / segWidth)));
        if (mode != host.filterMode()) {
          org.thunderdog.challegram.tool.Tgx101Haptics.feedback(list, HapticFeedbackConstants.VIRTUAL_KEY);
          host.setFilterMode(mode); // it moves the white thumb, see onFilterChanged
        }
        break;
      }
      case TARGET_COLUMNS:
        if (x >= columnsRect.left - Screen.dp(GAP / 2f) && x <= columnsRect.right + Screen.dp(GAP / 2f)) {
          org.thunderdog.challegram.tool.Tgx101Haptics.feedback(list, HapticFeedbackConstants.VIRTUAL_KEY);
          host.nextColumns();
        }
        break;
      case TARGET_CALENDAR:
        host.openCalendar();
        break;
      case TARGET_ARROW:
        setArrowVisible(false);
        host.onArrowClick();
        break;
    }
  }

  @Override
  public void onRequestDisallowInterceptTouchEvent (boolean disallowIntercept) { }
}
