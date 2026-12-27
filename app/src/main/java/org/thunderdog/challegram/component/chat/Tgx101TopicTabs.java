/*
 * This file is a part of TGx101, a modification of Telegram X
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
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.OverScroller;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;

/**
 * TGx101 (approved mockup «Вкладки тем», Б — user 2026-12-27): the topics of a group as tabs under the chat's header, like the
 * folders: a name and its unread count, a line under the open one, all messages behind the dots on the left. It is a part of
 * the header: its colour, and it goes away with it while one types. A tap changes the topic; a finger scrolls the strip only.
 */
public class Tgx101TopicTabs extends View implements FactorAnimator.Target, TGLegacyManager.EmojiLoadListener {
  public static final float HEIGHT = 42f;
  /** the tab of the whole group's feed */
  public static final int ALL = 0;

  public static class Tab {
    public final int id;
    public final String name;
    public final int unread;
    public final boolean muted;

    public Tab (int id, String name, int unread, boolean muted) {
      this.id = id;
      this.name = name;
      this.unread = unread;
      this.muted = muted;
    }
  }

  public interface Callback {
    void onTopicTab (int id);
    void onTopicTabsScrolled (int scroll);
  }

  private static class Item {
    Tab tab;
    Layout name;
    int nameWidth;
    String count; // null — nothing unread
    float countWidth, badgeWidth;
    float left, width; // in the strip, as if written left to right
  }

  private static final float ALL_WIDTH = 44f, SIDE = 11f, BADGE_GAP = 5f, BADGE_HEIGHT = 17f, LINE = 3f, LINE_OUT = 4.5f;

  private final TextPaint namePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG), countPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
  private final Paint fadePaint = new Paint();
  private final RectF rect = new RectF();
  private final List<Item> items = new ArrayList<>();
  private final OverScroller scroller;
  private final FactorAnimator lineAnimator;
  private final int slop, minFling, maxFling;
  private Drawable allIcon;
  private Callback callback;
  private float contentWidth;
  private int scroll, pendingScroll = -1;
  private int selected, lineFrom;
  private float lineFactor = 1f;
  private boolean revealSelected;

  public Tgx101TopicTabs (Context context) {
    super(context);
    namePaint.setTypeface(Fonts.getRobotoMedium());
    namePaint.setTextSize(Screen.dp(14.5f));
    countPaint.setTypeface(Fonts.getRobotoBold());
    countPaint.setTextSize(Screen.dp(11f));
    scroller = new OverScroller(context);
    lineAnimator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 200L, 1f);
    ViewConfiguration configuration = ViewConfiguration.get(context);
    slop = configuration.getScaledTouchSlop();
    minFling = configuration.getScaledMinimumFlingVelocity();
    maxFling = configuration.getScaledMaximumFlingVelocity();
  }

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  // What it shows

  /** {@code scroll} — where the strip stood on the screen this one replaces, -1 — bring the open tab into view */
  public void open (List<Tab> tabs, int selected, int scroll) {
    this.selected = this.lineFrom = selected;
    lineAnimator.forceFactor(1f);
    lineFactor = 1f;
    scroller.abortAnimation();
    this.scroll = Math.max(0, scroll);
    this.pendingScroll = scroll;
    this.revealSelected = true;
    setTabs(tabs);
  }

  /** the same strip with fresh names and counts: it stays where it is */
  public void setTabs (List<Tab> tabs) {
    // a count came or went, a topic was added: what the eye rests on doesn't move — the open tab, or the first one seen
    Item anchor = null;
    if (getWidth() != 0 && !revealSelected) {
      Item open = item(selected);
      if (open != null && open.left + open.width > scroll && open.left < scroll + room()) anchor = open;
      for (int i = 0; anchor == null && i < items.size(); i++) if (items.get(i).left + items.get(i).width > scroll) anchor = items.get(i);
    }
    items.clear();
    int maxName = Screen.dp(190f);
    for (Tab tab : tabs) {
      Item item = new Item();
      item.tab = tab;
      CharSequence name = Emoji.instance().replaceEmoji(tab.name.replace('\n', ' '));
      name = TextUtils.ellipsize(name, namePaint, maxName, TextUtils.TruncateAt.END);
      item.nameWidth = (int) Math.ceil(U.measureEmojiText(name, namePaint));
      item.name = U.createLayout(name, item.nameWidth + 1, namePaint);
      if (tab.unread > 0) {
        item.count = Strings.buildCounter(tab.unread);
        item.countWidth = countPaint.measureText(item.count);
        item.badgeWidth = Math.max(Screen.dp(BADGE_HEIGHT), item.countWidth + Screen.dp(9f));
      }
      items.add(item);
    }
    place();
    Item moved = anchor != null ? item(anchor.tab.id) : null;
    if (moved != null && moved.left != anchor.left) {
      int to = clamp((int) (scroll() + moved.left - anchor.left));
      scroller.abortAnimation();
      setScroll(to);
    }
    invalidate();
  }

  private void place () {
    float x = 0;
    for (Item item : items) {
      item.left = x;
      item.width = Screen.dp(SIDE) * 2 + item.nameWidth + (item.count != null ? Screen.dp(BADGE_GAP) + item.badgeWidth : 0);
      x += item.width;
    }
    contentWidth = x + Screen.dp(8f);
    if (getWidth() == 0) return;
    if (revealSelected && !items.isEmpty()) {
      revealSelected = false;
      if (pendingScroll < 0) scroll = scrollFor(selected);
      pendingScroll = -1;
      post(() -> reveal(true)); // the tab tapped at the strip's edge comes fully into view on the new screen
    }
    if (scroller.isFinished()) scroll = clamp(scroll);
  }

  private int room () {
    return Math.max(0, getWidth() - Screen.dp(ALL_WIDTH));
  }

  private int maxScroll () {
    return Math.max(0, (int) Math.ceil(contentWidth) - room());
  }

  private int clamp (int scroll) {
    return Math.max(0, Math.min(maxScroll(), scroll));
  }

  private Item item (int id) {
    for (Item item : items) if (item.tab.id == id) return item;
    return null;
  }

  /** the least move that shows the tab with a piece of its neighbour */
  private int scrollFor (int id) {
    Item item = item(id);
    if (item == null) return clamp(scroll);
    int peek = Screen.dp(36f), to = scroll;
    if (item.left + item.width + peek > to + room()) to = (int) (item.left + item.width + peek) - room();
    if (item.left - peek < to) to = (int) (item.left - peek);
    return clamp(to);
  }

  private void reveal (boolean animated) {
    int to = scrollFor(selected);
    if (to == scroll || dragging) return;
    if (animated) {
      scroller.startScroll(scroll, 0, to - scroll, 0, 220);
      postInvalidateCompat();
    } else {
      setScroll(to);
    }
  }

  public void select (int id, boolean animated) {
    if (selected == id) return;
    lineFrom = selected;
    selected = id;
    lineAnimator.forceFactor(animated ? 0f : 1f);
    lineFactor = animated ? 0f : 1f;
    if (animated) lineAnimator.animateTo(1f);
    reveal(animated);
    invalidate();
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    lineFactor = factor;
    invalidate();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  private void setScroll (int value) {
    value = clamp(value);
    if (scroll == value) return;
    scroll = value;
    if (callback != null) callback.onTopicTabsScrolled(scroll);
    invalidate();
  }

  public int scroll () {
    return clamp(scroller.isFinished() ? scroll : scroller.getFinalX());
  }

  private void postInvalidateCompat () {
    androidx.core.view.ViewCompat.postInvalidateOnAnimation(this);
  }

  @Override
  public void computeScroll () {
    if (scroller.computeScrollOffset()) {
      setScroll(scroller.getCurrX());
      postInvalidateCompat();
    }
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Screen.dp(HEIGHT), MeasureSpec.EXACTLY));
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldW, int oldH) {
    super.onSizeChanged(w, h, oldW, oldH);
    fadeColor = 0;
    place();
    if (oldW != 0 && oldW != w) reveal(false); // the phone was turned
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    TGLegacyManager.instance().addEmojiListener(this);
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    TGLegacyManager.instance().removeEmojiListener(this);
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidate();
  }

  // Drawing

  private int fadeColor;

  private float mirror (float left, float width) {
    return Lang.rtl() ? getWidth() - left - width : left;
  }

  private static int distance (int a, int b) {
    return Math.abs(((a >> 16) & 0xff) - ((b >> 16) & 0xff)) + Math.abs(((a >> 8) & 0xff) - ((b >> 8) & 0xff)) + Math.abs((a & 0xff) - (b & 0xff));
  }

  @Override
  protected void onDraw (@NonNull Canvas c) {
    final int width = getWidth(), height = getHeight();
    final int header = Theme.headerColor(), active = Theme.headerTextColor(), idle = ColorUtils.alphaColor(.58f, active);
    c.drawRect(0, 0, width, height, Paints.fillingPaint(header));
    // the counts: the app's own badge, unless the header is of nearly the same colour
    int badge = Theme.getColor(ColorId.badge), badgeText = Theme.getColor(ColorId.badgeText);
    if (distance(badge, header) < 150) {
      badge = active;
      badgeText = header;
    }
    final int mutedBadge = ColorUtils.alphaColor(.26f, active);

    final float start = Screen.dp(ALL_WIDTH), cy = height / 2f - Screen.dp(1.5f);
    final boolean rtl = Lang.rtl();
    int save = c.save();
    if (rtl) c.clipRect(0, 0, width - start, height); else c.clipRect(start, 0, width, height);
    for (Item item : items) {
      float left = start + item.left - scroll;
      if (left + item.width < start || left > width) continue;
      if (item.tab.id == pressed) {
        rect.set(mirror(left, item.width), Screen.dp(4f), mirror(left, item.width) + item.width, height - Screen.dp(4f));
        c.drawRoundRect(rect, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(ColorUtils.alphaColor(.08f, active)));
      }
      float x = left + Screen.dp(SIDE);
      float on = item.tab.id == selected ? lineFactor : item.tab.id == lineFrom ? 1f - lineFactor : 0f;
      namePaint.setColor(ColorUtils.fromToArgb(idle, active, on));
      c.save();
      c.translate(mirror(x, item.nameWidth), cy - item.name.getHeight() / 2f);
      item.name.draw(c);
      c.restore();
      if (item.count != null) {
        x += item.nameWidth + Screen.dp(BADGE_GAP);
        float at = mirror(x, item.badgeWidth), h = Screen.dp(BADGE_HEIGHT);
        rect.set(at, cy - h / 2f, at + item.badgeWidth, cy + h / 2f);
        c.drawRoundRect(rect, h / 2f, h / 2f, Paints.fillingPaint(item.tab.muted ? mutedBadge : badge));
        countPaint.setColor(item.tab.muted ? active : badgeText);
        c.drawText(item.count, at + (item.badgeWidth - item.countWidth) / 2f, cy - (countPaint.descent() + countPaint.ascent()) / 2f, countPaint);
      }
    }
    // the line: slides from the tab left to the tab opened; it goes under the dots with its tab
    float fromLeft = lineLeft(lineFrom), fromRight = lineRight(lineFrom), toLeft = lineLeft(selected), toRight = lineRight(selected);
    float lineX = fromLeft + (toLeft - fromLeft) * lineFactor, lineX2 = fromRight + (toRight - fromRight) * lineFactor;
    boolean ofAll = selected == ALL || (lineFrom == ALL && lineFactor < 1f);
    if (!ofAll) drawLine(c, lineX, lineX2, active);
    c.restoreToCount(save);

    // the tabs go under the dots softly
    if (scroll > 0) {
      int fade = Screen.dp(12f);
      if (fadeColor != header) {
        fadeColor = header;
        float x0 = rtl ? width - start : start, x1 = rtl ? x0 - fade : x0 + fade;
        fadePaint.setShader(new LinearGradient(x0, 0, x1, 0, header, ColorUtils.alphaColor(0f, header), Shader.TileMode.CLAMP));
      }
      fadePaint.setAlpha((int) (255 * Math.min(1f, scroll / (float) fade)));
      float x = mirror(start, fade);
      c.drawRect(x, 0, x + fade, height, fadePaint);
    }

    if (allIcon == null) allIcon = Drawables.get(getResources(), R.drawable.baseline_apps_24);
    float all = selected == ALL ? lineFactor : lineFrom == ALL ? 1f - lineFactor : 0f;
    if (pressed == ALL) {
      rect.set(mirror(Screen.dp(4f), start - Screen.dp(8f)), Screen.dp(4f), mirror(Screen.dp(4f), start - Screen.dp(8f)) + start - Screen.dp(8f), height - Screen.dp(4f));
      c.drawRoundRect(rect, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(ColorUtils.alphaColor(.08f, active)));
    }
    if (allIcon != null) {
      float size = Screen.dp(20f), scale = size / Math.max(1, allIcon.getMinimumWidth());
      c.save();
      c.translate(mirror(Screen.dp(12f), size), cy - size / 2f);
      c.scale(scale, scale);
      Drawables.draw(c, allIcon, 0, 0, Paints.getPorterDuffPaint(ColorUtils.fromToArgb(idle, active, all)));
      c.restore();
    }

    if (ofAll) drawLine(c, lineX, lineX2, active);
  }

  private void drawLine (Canvas c, float left, float right, int color) {
    if (right <= left) return;
    float x = mirror(left, right - left), r = Screen.dp(1.5f);
    rect.set(x, getHeight() - Screen.dp(LINE), x + right - left, getHeight());
    c.drawRoundRect(rect, r, r, Paints.fillingPaint(color));
  }

  private float lineLeft (int id) {
    if (id == ALL) return Screen.dp(12f);
    Item item = item(id);
    return item != null ? Screen.dp(ALL_WIDTH) + item.left - scroll + Screen.dp(SIDE - LINE_OUT) : Screen.dp(ALL_WIDTH);
  }

  private float lineRight (int id) {
    if (id == ALL) return Screen.dp(32f);
    Item item = item(id);
    return item != null ? Screen.dp(ALL_WIDTH) + item.left + item.width - scroll - Screen.dp(SIDE - LINE_OUT) : Screen.dp(ALL_WIDTH);
  }

  // Touches

  private static final int NONE = -1;
  private int pressed = NONE;
  private float downX, downY, lastX;
  private boolean dragging, stopped;
  private VelocityTracker velocity;

  private int tabAt (float x) {
    float at = Lang.rtl() ? getWidth() - x : x;
    if (at < Screen.dp(ALL_WIDTH)) return ALL;
    at += scroll - Screen.dp(ALL_WIDTH);
    for (Item item : items) if (at >= item.left && at < item.left + item.width) return item.tab.id;
    return NONE;
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (velocity == null) velocity = VelocityTracker.obtain();
    velocity.addMovement(e);
    int direction = Lang.rtl() ? 1 : -1;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downX = lastX = e.getX();
        downY = e.getY();
        dragging = false;
        stopped = !scroller.isFinished(); // the finger stops a running strip, it doesn't choose a tab
        scroller.abortAnimation();
        pressed = stopped ? NONE : tabAt(downX);
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        invalidate();
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!dragging && Math.abs(e.getX() - downX) > slop) {
          dragging = true;
          lastX = downX + Math.signum(e.getX() - downX) * slop;
          pressed = NONE;
          invalidate();
        }
        if (!dragging && Math.abs(e.getY() - downY) > getHeight()) pressed = NONE;
        if (dragging) {
          setScroll(scroll + Math.round((e.getX() - lastX) * direction));
          lastX = e.getX();
        }
        return true;
      case MotionEvent.ACTION_UP:
        if (dragging) {
          velocity.computeCurrentVelocity(1000, maxFling);
          int vx = (int) velocity.getXVelocity() * direction;
          if (Math.abs(vx) > minFling) {
            scroller.fling(scroll, 0, vx, 0, 0, maxScroll(), 0, 0);
            postInvalidateCompat();
          }
        } else if (pressed != NONE && pressed == tabAt(e.getX())) {
          int id = pressed;
          playSoundEffect(android.view.SoundEffectConstants.CLICK);
          if (id != selected && callback != null) callback.onTopicTab(id);
        }
        release();
        return true;
      case MotionEvent.ACTION_CANCEL:
        release();
        return true;
    }
    return true;
  }

  private void release () {
    dragging = false;
    pressed = NONE;
    if (velocity != null) velocity.recycle();
    velocity = null;
    invalidate();
  }
}
