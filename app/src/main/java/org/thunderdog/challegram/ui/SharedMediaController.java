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
 *
 * File created on 25/12/2016
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.GridSpacingItemDecoration;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.mediaview.MediaCellView;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibSender;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.v.MediaRecyclerView;
import org.thunderdog.challegram.v.RtlGridLayoutManager;
import org.thunderdog.challegram.widget.ForceTouchView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.util.ClickHelper;
import me.vkryl.core.collection.IntList;
import tgx.td.Td;
import tgx.td.data.MessageWithProperties;

public class SharedMediaController extends SharedBaseController<MediaItem> implements ClickHelper.Delegate, ForceTouchView.ActionListener {
  public SharedMediaController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private GridSpacingItemDecoration decoration;
  private int spanCount;

  public SharedMediaController setFilter (TdApi.SearchMessagesFilter filter) {
    this.filter = filter;
    return this;
  }

  @Override
  public CharSequence getName () {
    if (tgx101MediaTab()) {
      return Lang.getString(R.string.TabMedia);
    }
    switch (provideSearchFilter().getConstructor()) {
      case TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR:
        return Lang.getString(R.string.TabMedia);
      case TdApi.SearchMessagesFilterVideo.CONSTRUCTOR:
        return Lang.getString(R.string.TabVideo);
      case TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR:
        return Lang.getString(R.string.TabPhoto);
      case TdApi.SearchMessagesFilterAnimation.CONSTRUCTOR:
        return Lang.getString(R.string.TabGifs);
      case TdApi.SearchMessagesFilterVideoNote.CONSTRUCTOR:
        return Lang.getString(Settings.instance().needSeparateMediaTab() ? R.string.TabVideoMessagesLong : R.string.TabVideoMessages);
    }
    return "";
  }

  @DrawableRes
  @Override
  public int getIcon () {
    if (tgx101MediaTab()) {
      return R.drawable.baseline_image_24;
    }
    switch (provideSearchFilter().getConstructor()) {
      case TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR:
        return R.drawable.baseline_image_24;
      case TdApi.SearchMessagesFilterVideo.CONSTRUCTOR:
        return R.drawable.baseline_videocam_24;
      case TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR:
        return R.drawable.baseline_camera_alt_24;
      case TdApi.SearchMessagesFilterAnimation.CONSTRUCTOR:
        return R.drawable.deproko_baseline_gif_24;
      case TdApi.SearchMessagesFilterVideoNote.CONSTRUCTOR:
        return R.drawable.deproko_baseline_msg_video_24;
    }
    return 0;
  }

  @Override
  protected boolean supportsMessageContent () {
    return true;
  }

  @Override
  protected boolean needSelectableAnimation () {
    return true;
  }

  @Override
  protected int getLoadColumnCount () {
    return spanCount;
  }

  @Override
  protected void onCreateView (final Context context, final MediaRecyclerView recyclerView, final SettingsAdapter adapter) {
    recyclerView.setMeasureCallback((recyclerView1, width, height) -> {
      final int newSpanCount = tgx101SpanCount(width, height);
      if (spanCount != newSpanCount) {
        spanCount = newSpanCount;
        decoration.setSpanCount(spanCount);
        recyclerView1.invalidateItemDecorations();
        ((GridLayoutManager) recyclerView1.getLayoutManager()).setSpanCount(spanCount);
      }
    });
    /*recyclerView.setDrawCallback(new MediaRecyclerView.DrawCallback() {
      @Override
      public void onDraw (Canvas c) {
        int height = calculateItemsHeight();
        c.drawRect(0, 0, recyclerView.getMeasuredWidth(), height, Paints.fillingPaint(0xaaff00ff));
      }
    });*/
    adapter.setClickHelperDelegate(this);
    addThemeInvalidateListener(recyclerView);

    GridLayoutManager.SpanSizeLookup lookup = new GridLayoutManager.SpanSizeLookup() {
      @Override
      public int getSpanSize (int position) {
        int count = adapter.getItems().size();
        return position >= 0 && position < count && adapter.getItems().get(position).getViewType() == ListItem.TYPE_SMALL_MEDIA ? 1 : spanCount;
      }
    };
    lookup.setSpanIndexCacheEnabled(true);

    spanCount = tgx101SpanCount(Screen.currentWidth(), Screen.currentHeight());
    tgx101AttachPinch(recyclerView);
    if (tgx101MediaTab()) {
      tgx101Overlay = new Tgx101MediaGridOverlay(recyclerView, tgx101OverlayHost());
      recyclerView.tgx101SetOwnScrollbar(true);
      recyclerView.addOnScrollListener(new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
        @Override
        public void onScrollStateChanged (@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView rv, int newState) {
          if (newState == androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE) tgx101RememberPlace();
        }

        @Override
        public void onScrolled (@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView rv, int dx, int dy) {
          tgx101CheckArrow();
        }
      });
    }
    decoration = new GridSpacingItemDecoration(spanCount, Screen.dp(3f), false, true, true);
    decoration.setNeedDraw(true, ListItem.TYPE_SMALL_MEDIA);
    decoration.setDrawColorId(ColorId.filling);
    decoration.setSpanSizeLookup(lookup);
    GridLayoutManager manager = new RtlGridLayoutManager(context, spanCount);
    manager.setSpanSizeLookup(lookup);
    recyclerView.addItemDecoration(decoration);
    recyclerView.setLayoutManager(manager);
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (recyclerView != null)
      recyclerView.invalidateItemDecorations();
  }

  @Override
  protected int calculateInitialLoadCount () {
    int minSide = Screen.smallestSide();
    int minWidth = minSide / 3;
    int maxItemCount = Math.max(5, Screen.widestSide() / minWidth);
    int itemWidth = Screen.widestSide() / maxItemCount;
    return Screen.calculateLoadingItems(itemWidth, 18);
  }

  // TGx101 (user 2026-10-11, mockup «Медиа-сетка» approved): the grid is resized with a pinch — spread the fingers for
  // bigger previews (down to 2 columns), pinch for more (up to 5); the choice is remembered. The setting is the columns
  // on a ~360 dp wide phone, wider screens (landscape, tablets) get proportionally more. Above the grid of the «Media»
  // tab — «All / Photos / Videos», a Telegram search by type (nothing extra is loaded).
  private static final float TGX101_FILTER_HEIGHT = Tgx101MediaGridOverlay.BAND_HEIGHT;
  private boolean tgx101MediaTabKnown, tgx101MediaTab;

  /** The profile keeps the list's first ~header under its tab strip (it hid the first month header): the row is that
   *  much taller and its chips sit at the bottom, below the tabs (phone check 11.10 19:17 — the chips were covered) */
  private static int tgx101FilterHiddenPart () {
    return SettingHolder.measureHeightForType(ListItem.TYPE_SHADOW_TOP) + SettingHolder.measureHeightForType(ListItem.TYPE_HEADER);
  }

  private static int tgx101FilterRowHeight () {
    return tgx101FilterHiddenPart() + Screen.dp(TGX101_FILTER_HEIGHT);
  }

  private boolean tgx101MediaTab () {
    if (!tgx101MediaTabKnown) {
      tgx101MediaTabKnown = true;
      tgx101MediaTab = filter == null || filter.getConstructor() == TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR;
    }
    return tgx101MediaTab;
  }

  private static int tgx101SpanCount (int width, int height) {
    if (width <= 0) {
      return calculateSpanCount(width, height);
    }
    float widthDp = width / Screen.density();
    int columns = Settings.instance().tgx101MediaColumns();
    return Math.max(Settings.TGX101_MEDIA_COLUMNS_MIN, Math.round(widthDp * columns / 360f));
  }

  private void tgx101ApplyColumns (int columns) {
    tgx101ApplyColumns(columns, -1f, -1f, 1f);
  }

  /**
   * TGx101 (user 2026-11-29 «Плохая анимация щипка расширения карточек»): the column count changes under the fingers the
   * iOS «Photos» way — the media under the pinch point stays under it (its row is laid out at the same height), the old
   * grid's picture is scaled from that point to the new cells' size and fades out over the new grid at its own size
   * (it used to grow from a shrunk list — empty edges, video 2026-11-29 09:27); no grey half-transparent jump any more
   */
  private void tgx101ApplyColumns (int columns, float focusX, float focusY, float feedback) {
    Settings.instance().setTgx101MediaColumns(columns);
    if (recyclerView == null) return;
    int newSpanCount = tgx101SpanCount(recyclerView.getMeasuredWidth(), recyclerView.getMeasuredHeight());
    if (newSpanCount == spanCount) return;
    final int oldSpanCount = spanCount;
    GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
    // the anchor: the media under the fingers, and where in it they are
    int anchor = -1;
    float anchorFraction = 0f;
    boolean headerArea = manager.findFirstVisibleItemPosition() == 0;
    if (focusX >= 0f && !headerArea) {
      View child = recyclerView.findChildViewUnder(focusX, focusY);
      if (child != null && child.getHeight() > 0) {
        int position = recyclerView.getChildAdapterPosition(child);
        if (position != androidx.recyclerview.widget.RecyclerView.NO_POSITION && adapter.getItems().get(position).getViewType() == ListItem.TYPE_SMALL_MEDIA) {
          anchor = position;
          anchorFraction = Math.max(0f, Math.min(1f, (focusY - child.getTop()) / child.getHeight()));
        }
      }
    }
    android.graphics.Bitmap picture = null;
    if (tgx101Overlay != null && focusX >= 0f) {
      picture = tgx101TakePicture();
    }
    spanCount = newSpanCount;
    decoration.setSpanCount(spanCount);
    manager.setSpanCount(spanCount);
    recyclerView.invalidateItemDecorations();
    if (anchor != -1) {
      int cell = recyclerView.getMeasuredWidth() / spanCount;
      manager.scrollToPositionWithOffset(anchor, Math.round(focusY - anchorFraction * cell));
    }
    org.thunderdog.challegram.tool.Tgx101Haptics.feedback(recyclerView, android.view.HapticFeedbackConstants.VIRTUAL_KEY);
    if (picture != null) {
      float pivotX = recyclerView.getPivotX(), pivotY = recyclerView.getPivotY();
      // the new grid starts at the old cells' size (and the pinch's current stretch), the picture keeps the new cells' size
      // the picture starts at the size it was seen at and goes to the new cells' size; the new grid stays at 1
      tgx101Overlay.startPinchSnapshot(picture, feedback, feedback * oldSpanCount / (float) newSpanCount, pivotX, pivotY, TGX101_PINCH_STEP_MS);
    }
    if (tgx101Overlay != null) recyclerView.invalidate();
    org.thunderdog.challegram.Tgx101Diag.mark("media grid: " + columns + " columns (" + spanCount + " on this screen), anchor " + anchor + (headerArea ? " (top of the profile)" : ""));
  }

  private static final long TGX101_PINCH_STEP_MS = 250;
  private Tgx101MediaGridOverlay tgx101Overlay;
  private float tgx101PinchFeedback = 1f;
  private android.animation.ValueAnimator tgx101FeedbackAnimator;

  private void tgx101ApplyListScale () {
    if (recyclerView == null) return;
    float scale = tgx101PinchFeedback;
    recyclerView.setScaleX(scale);
    recyclerView.setScaleY(scale);
  }

  private void tgx101AnimateFeedback (float to) {
    if (tgx101FeedbackAnimator != null) tgx101FeedbackAnimator.cancel();
    tgx101FeedbackAnimator = android.animation.ValueAnimator.ofFloat(tgx101PinchFeedback, to);
    tgx101FeedbackAnimator.setDuration(200);
    tgx101FeedbackAnimator.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101FeedbackAnimator.addUpdateListener(a -> {
      tgx101PinchFeedback = (float) a.getAnimatedValue();
      tgx101ApplyListScale();
    });
    tgx101FeedbackAnimator.start();
  }

  /** The grid as it looks now, at half the size (a quarter of the memory; it's only seen while it fades) */
  private android.graphics.Bitmap tgx101TakePicture () {
    int width = recyclerView.getMeasuredWidth(), height = recyclerView.getMeasuredHeight();
    if (width <= 0 || height <= 0) return null;
    try {
      android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(Math.max(1, width / 2), Math.max(1, height / 2), android.graphics.Bitmap.Config.ARGB_8888);
      android.graphics.Canvas c = new android.graphics.Canvas(bitmap);
      c.scale(bitmap.getWidth() / (float) width, bitmap.getHeight() / (float) height);
      tgx101Overlay.setSkipDraw(true);
      try {
        recyclerView.draw(c);
      } finally {
        tgx101Overlay.setSkipDraw(false);
      }
      return bitmap;
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("media grid: no picture for the pinch (" + t.getClass().getSimpleName() + ")");
      return null;
    }
  }

  private void tgx101AttachPinch (MediaRecyclerView list) {
    final android.view.ScaleGestureDetector detector = new android.view.ScaleGestureDetector(list.getContext(), new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
      private float accumulated;

      @Override
      public boolean onScaleBegin (android.view.ScaleGestureDetector d) {
        accumulated = 1f;
        list.stopScroll();
        if (list.getParent() != null) list.getParent().requestDisallowInterceptTouchEvent(true);
        if (tgx101FeedbackAnimator != null) tgx101FeedbackAnimator.cancel();
        list.setPivotX(d.getFocusX());
        list.setPivotY(d.getFocusY());
        return true;
      }

      @Override
      public boolean onScale (android.view.ScaleGestureDetector d) {
        accumulated *= d.getScaleFactor();
        float feedback = Math.max(1f, Math.min(1.12f, accumulated)); // never smaller: a shrunk list showed empty edges (video 2026-11-29 09:27)
        tgx101PinchFeedback = feedback;
        tgx101ApplyListScale();
        int columns = Settings.instance().tgx101MediaColumns();
        if (accumulated > 1.22f && columns > Settings.TGX101_MEDIA_COLUMNS_MIN) {
          accumulated = 1f;
          tgx101PinchFeedback = 1f;
          tgx101ApplyColumns(columns - 1, list.getPivotX(), list.getPivotY(), feedback);
        } else if (accumulated < .82f && columns < Settings.TGX101_MEDIA_COLUMNS_MAX) {
          accumulated = 1f;
          tgx101PinchFeedback = 1f;
          tgx101ApplyColumns(columns + 1, list.getPivotX(), list.getPivotY(), feedback);
        }
        return true;
      }

      @Override
      public void onScaleEnd (android.view.ScaleGestureDetector d) {
        tgx101AnimateFeedback(1f);
      }
    });
    list.addOnItemTouchListener(new androidx.recyclerview.widget.RecyclerView.OnItemTouchListener() {
      @Override
      public boolean onInterceptTouchEvent (@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView rv, @androidx.annotation.NonNull MotionEvent e) {
        detector.onTouchEvent(e);
        return detector.isInProgress() || e.getPointerCount() > 1;
      }

      @Override
      public void onTouchEvent (@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView rv, @androidx.annotation.NonNull MotionEvent e) {
        detector.onTouchEvent(e);
      }

      @Override
      public void onRequestDisallowInterceptTouchEvent (boolean disallowIntercept) { }
    });
  }

  @Override
  protected void tgx101AddHeaderItems (ArrayList<ListItem> items) {
    if (tgx101MediaTab()) {
      items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE));
    }
  }

  private int tgx101FilterMode () {
    switch (provideSearchFilter().getConstructor()) {
      case TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR: return 1;
      case TdApi.SearchMessagesFilterVideo.CONSTRUCTOR: return 2;
    }
    return 0;
  }

  @Override
  protected SettingHolder tgx101InitCustom (android.view.ViewGroup parent) {
    // TGx101 (user 2026-11-29 «переделай под сегмент»): the row only keeps the room — the segment, the columns and the
    // calendar are drawn over it by Tgx101MediaGridOverlay (the same picture floats under the tabs when the row is gone)
    View row = new View(parent.getContext());
    row.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, tgx101FilterRowHeight()));
    return new SettingHolder(row);
  }

  @Override
  protected void tgx101SetCustom (ListItem item, SettingHolder holder) {
    holder.itemView.setBackgroundColor(org.thunderdog.challegram.theme.Theme.fillingColor());
  }

  private void tgx101OpenCalendar () {
    int mode = tgx101FilterMode();
    int first = mode == 1 ? R.string.Tgx101CalendarFirstPhoto : mode == 2 ? R.string.Tgx101CalendarFirstVideo : R.string.Tgx101CalendarFirstMedia;
    Tgx101DateCalendar.show(this, tdlib, chatId, topicId, 0, provideSearchFilter(), true, first, dayStart -> {
      tgx101ScrollToDate(dayStart == 0 ? 0 : dayStart + 24 * 60 * 60);
    });
  }

  @Override
  protected int tgx101DateOf (MediaItem item) {
    return item.getSourceDate();
  }

  private void tgx101SetFilterMode (int mode) {
    if (mode == tgx101FilterMode()) return;
    tgx101MediaTab(); // remember it's the «Media» tab before the filter changes
    switch (mode) {
      case 1: filter = new TdApi.SearchMessagesFilterPhoto(); break;
      case 2: filter = new TdApi.SearchMessagesFilterVideo(); break;
      default: filter = new TdApi.SearchMessagesFilterPhotoAndVideo(); break;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("media filter: " + mode);
    tgx101Reload();
    if (tgx101Overlay != null) tgx101Overlay.onFilterChanged();
  }

  private Tgx101MediaGridOverlay.Host tgx101OverlayHost () {
    return new Tgx101MediaGridOverlay.Host() {
      @Override
      public int filterMode () {
        return tgx101FilterMode();
      }

      @Override
      public void setFilterMode (int mode) {
        tgx101SetFilterMode(mode);
      }

      @Override
      public int columns () {
        return spanCount;
      }

      @Override
      public void openCalendar () {
        tgx101OpenCalendar();
      }

      @Override
      public int itemsBound () {
        return tgx101ItemsBound();
      }

      @Override
      public String monthAt (int position) {
        List<ListItem> items = adapter != null ? adapter.getItems() : null;
        if (items == null || position < 0) return null;
        for (int i = position; i < items.size() && i < position + 64; i++) {
          Object data = items.get(i).getData();
          if (data instanceof MediaItem) {
            return Lang.tgx101MonthYear(((MediaItem) data).getSourceDate());
          }
        }
        return null;
      }

      @Override
      public int stripBottom () {
        return parent != null ? parent.tgx101StripBottom() : 0;
      }

      @Override
      public void nextColumns () {
        int columns = Settings.instance().tgx101MediaColumns();
        int next = columns >= Settings.TGX101_MEDIA_COLUMNS_MAX ? Settings.TGX101_MEDIA_COLUMNS_MIN : columns + 1;
        if (recyclerView != null) {
          recyclerView.setPivotX(recyclerView.getMeasuredWidth() / 2f);
          recyclerView.setPivotY(recyclerView.getMeasuredHeight() / 2f);
        }
        org.thunderdog.challegram.Tgx101Diag.mark("media grid: the columns pill, " + columns + " → " + next);
        tgx101ApplyColumns(next, recyclerView != null ? recyclerView.getPivotX() : -1f, recyclerView != null ? recyclerView.getPivotY() : -1f, 1f);
      }

      @Override
      public void onArrowClick () {
        tgx101GoToKeptPlace();
      }

      @Override
      public void afterThumbScroll () {
        tgx101SyncParentScroll();
      }
    };
  }

  // TGx101 (user 2026-11-29 «При случайном выходе свайпом вправо-назад в чат позиция в галерее должна сохраняться…»,
  // then «оно не должно сохранять место. Профиль должен открываться как положено, но появляется стрелка, что ведёт на
  // место, где был в последний раз. Пусть стрелка хранит в памяти долго»): the place in «Media» — the filter and the media
  // at the top — is kept for every chat in the settings (no time limit); the profile opens as usual and, while «Media» is
  // at its top, a round arrow leads to that place
  static final class Tgx101Place {
    int mode;
    long messageId;
    int date, offset;
  }

  private Tgx101Place tgx101Kept;
  private boolean tgx101KeptLoaded;

  private String tgx101PlaceKey () {
    return "tgx101_media_place_" + tdlib.id() + "_" + chatId;
  }

  @Nullable
  private Tgx101Place tgx101KeptPlace () {
    if (!tgx101KeptLoaded && chatId != 0) {
      tgx101KeptLoaded = true;
      String value = Settings.instance().pmc().getString(tgx101PlaceKey(), null);
      if (value != null) {
        try {
          String[] parts = value.split(",");
          Tgx101Place place = new Tgx101Place();
          place.mode = Integer.parseInt(parts[0]);
          place.messageId = Long.parseLong(parts[1]);
          place.date = Integer.parseInt(parts[2]);
          place.offset = Integer.parseInt(parts[3]);
          tgx101Kept = place;
        } catch (Throwable ignored) { }
      }
    }
    return tgx101Kept;
  }

  /** Called when the list stops and when the profile closes: a place away from the top replaces the kept one */
  private void tgx101RememberPlace () {
    if (recyclerView == null || adapter == null || !tgx101MediaTab() || chatId == 0 || tgx101GoingToPlace) return;
    GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
    int first = manager.findFirstVisibleItemPosition();
    if (first == androidx.recyclerview.widget.RecyclerView.NO_POSITION || first == 0) return; // the top keeps the old place
    int bound = tgx101ItemsBound() + Screen.dp(Tgx101MediaGridOverlay.BAND_HEIGHT);
    List<ListItem> items = adapter.getItems();
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View child = recyclerView.getChildAt(i);
      int position = recyclerView.getChildAdapterPosition(child);
      if (position < 0 || position >= items.size() || child.getBottom() <= bound) continue;
      Object data = items.get(position).getData();
      if (data instanceof MediaItem) {
        MediaItem item = (MediaItem) data;
        Tgx101Place place = new Tgx101Place();
        place.mode = tgx101FilterMode();
        place.messageId = item.getSourceMessageId();
        place.date = item.getSourceDate();
        place.offset = child.getTop() - tgx101ItemsBound();
        Tgx101Place old = tgx101KeptPlace();
        if (old == null || old.messageId != place.messageId || old.mode != place.mode || old.offset != place.offset) {
          tgx101Kept = place;
          Settings.instance().pmc().putString(tgx101PlaceKey(), place.mode + "," + place.messageId + "," + place.date + "," + place.offset);
          org.thunderdog.challegram.Tgx101Diag.mark("media place: kept (filter " + place.mode + ", message " + place.messageId + " at " + place.offset + " px)");
        }
        break;
      }
    }
  }

  /** Called by the profile when it closes */
  void tgx101CommitPlace (boolean isCurrentTab) {
    tgx101RememberPlace();
  }

  boolean tgx101IsMediaTab () {
    return tgx101MediaTab();
  }

  /** The arrow is there while the list is at its top and a place is kept */
  private void tgx101CheckArrow () {
    if (tgx101Overlay == null || recyclerView == null) return;
    int first = ((GridLayoutManager) recyclerView.getLayoutManager()).findFirstVisibleItemPosition();
    boolean visible = !tgx101GoingToPlace && first == 0 && tgx101KeptPlace() != null && data != null && !data.isEmpty();
    if (visible != tgx101ArrowShown) {
      tgx101ArrowShown = visible;
      tgx101Overlay.setArrowVisible(visible);
      if (visible) org.thunderdog.challegram.Tgx101Diag.mark("media place: the arrow is shown");
    }
  }

  private boolean tgx101ArrowShown, tgx101GoingToPlace;

  private void tgx101GoToKeptPlace () {
    Tgx101Place place = tgx101KeptPlace();
    if (place == null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("media place: the arrow → filter " + place.mode + ", message " + place.messageId);
    tgx101GoingToPlace = true;
    tgx101ArrowShown = false;
    if (place.mode != tgx101FilterMode()) {
      tgx101SetFilterMode(place.mode);
    }
    tgx101ScrollToMessage(place.messageId, place.date, place.offset);
  }

  @Override
  protected void tgx101OnScrolledToTarget (boolean exact) {
    if (tgx101GoingToPlace) {
      tgx101GoingToPlace = false;
      org.thunderdog.challegram.Tgx101Diag.mark("media place: reached (" + (exact ? "the same media" : "by its date") + ")");
    }
  }

  private static int calculateSpanCount (int width, int height) {
    int minSide = Math.min(width, height);
    int minWidth = minSide / 3;
    if (UI.isPortrait() || minWidth == 0) {
      return 3;
    } else if (width > height) {
      return Math.max(5, width / minWidth);
    } else {
      return width / minWidth;
    }
  }

  @Override
  protected int calculateScrollY (int position) {
    if (position == 0 || recyclerView == null) {
      return 0;
    }

    int scrollY = 0;

    List<ListItem> items = adapter.getItems();
    final int itemCount = items.size();

    for (int i = 0; i < position && i < itemCount; i++) {
      ListItem item = items.get(i);
      switch (item.getViewType()) {
        case ListItem.TYPE_SMALL_MEDIA: {
          int width = recyclerView.getMeasuredWidth();
          int maxItemWidth = width / spanCount;
          int spacing = Screen.dp(3f);

          int remainCount = spanCount - 1;
          while (remainCount > 0 && i < position && i < itemCount) {
            item = items.get(i + 1);
            if (item.getViewType() != ListItem.TYPE_SMALL_MEDIA) {
              break;
            }
            i++;
            remainCount--;
          }

          scrollY += maxItemWidth;
          if (item.getViewType() == ListItem.TYPE_SMALL_MEDIA) { // bottom line
            scrollY -= spacing;
          }

          break;
        }
        case ListItem.TYPE_SHADOW_BOTTOM: {
          scrollY += Screen.dp(3f) + SettingHolder.measureHeightForType(ListItem.TYPE_SHADOW_BOTTOM);
          break;
        }
        case ListItem.TYPE_CUSTOM_SINGLE: { // TGx101: the media filter row
          scrollY += tgx101FilterRowHeight();
          break;
        }
        case ListItem.TYPE_SMART_EMPTY:
        case ListItem.TYPE_SMART_PROGRESS: {
          scrollY += measureBaseItemHeight(item.getViewType());
          break;
        }
        default: {
          scrollY += SettingHolder.measureHeightForType(item.getViewType());
          break;
        }
      }
    }

    return scrollY;
  }

  @Override
  protected boolean supportsMessageClearing (MessageWithProperties message) {
    return message.message.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR;
  }

  // Data

  private TdApi.SearchMessagesFilter filter;

  @Override
  protected TdApi.SearchMessagesFilter provideSearchFilter () {
    if (filter == null)
      filter = new TdApi.SearchMessagesFilterPhotoAndVideo();
    return filter;
  }

  @Override
  protected MediaItem parseObject (TdApi.Object object) {
    TdApi.Message message = (TdApi.Message) object;
    if (Td.isSecret(message.content)) {
      return null;
    }
    MediaItem item = MediaItem.valueOf(context(), tdlib, message);
    return item != null ? tgx101AsTile(item) : null;
  }

  @Override
  protected void tgx101ParseMessage (TdApi.Message message, List<MediaItem> out) {
    if (Td.isSecret(message.content)) return;
    for (MediaItem item : MediaItem.tgx101ValuesOf(context(), tdlib, message, provideSearchFilter())) {
      out.add(tgx101AsTile(item));
    }
  }

  @Override
  protected void tgx101WholePosts (TdApi.Message[] messages, Runnable after) {
    org.thunderdog.challegram.data.Tgx101RichMessage.complete(tdlib, messages, after);
  }

  private MediaItem tgx101AsTile (MediaItem item) {
    int constructor = provideSearchFilter().getConstructor();
    if (item.isVideo() && Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE && (constructor == TdApi.SearchMessagesFilterVideo.CONSTRUCTOR || constructor == TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR)) {
      item.getFileProgress().setHideDownloadedIcon(true);
      item.getFileProgress().setVideoStreaming(true);
    }

    item.setScaleType(ImageFile.CENTER_CROP);
    item.setSize(Screen.dp(124f, 3f));
    item.setNeedSquare(true);
    return item;
  }

  @Override
  protected int provideViewType () {
    return ListItem.TYPE_SMALL_MEDIA;
  }

  private int cachedTotalCount = -1;
  private int cachedPhotosCount, cachedVideosCount;

  @Override
  protected CharSequence buildTotalCount (ArrayList<MediaItem> data) {
    switch (provideSearchFilter().getConstructor()) {
      case TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR: {
        int photosCount, videosCount;
        if (cachedTotalCount != data.size()) {
          photosCount = 0;
          videosCount = 0;
          for (MediaItem item : data) {
            if (item.isVideo()) {
              videosCount++;
            } else {
              photosCount++;
            }
          }
          cachedPhotosCount = photosCount;
          cachedVideosCount = videosCount;
          cachedTotalCount = data.size();
        } else {
          photosCount = cachedPhotosCount;
          videosCount = cachedVideosCount;
        }
        return Lang.pluralPhotosAndVideos(photosCount, videosCount);
      }
      case TdApi.SearchMessagesFilterAnimation.CONSTRUCTOR:
        return Lang.pluralBold(R.string.xGIFs, data.size());
      case TdApi.SearchMessagesFilterVideoNote.CONSTRUCTOR:
        return Lang.pluralBold(R.string.xVideoMessages, data.size());
      case TdApi.SearchMessagesFilterVideo.CONSTRUCTOR:
        return Lang.pluralBold(R.string.xVideos, data.size());
      case TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR:
        return Lang.pluralBold(R.string.xPhotos, data.size());
    }
    throw new IllegalStateException("unsupported filter " + provideSearchFilter());
  }

  // Listeners

  @Override
  protected boolean probablyHasEmoji () {
    return false;
  }

  @Override
  protected boolean needsDefaultOnClick () {
    return false;
  }

  @Override
  protected boolean needsDefaultLongPress () {
    return false;
  }

  // Media viewer

  @Override
  protected MediaItem toMediaItem (int index, MediaItem item, @Nullable TdApi.SearchMessagesFilter filter) {
    return MediaItem.copyOf(item);
  }

  // Base touch events

  @Override
  public void onClick (View v) {
    throw new RuntimeException("Stub!");
  }

  @Override
  public boolean needClickAt (View view, float x, float y) {
    return true;
  }

  @Override
  public void onClickAt (View v, float x, float y) {
    ListItem item = (ListItem) v.getTag();
    if (item != null && item.getViewType() == ListItem.TYPE_SMALL_MEDIA) {
      if (adapter.isInSelectMode()) {
        toggleSelected(item);
        return;
      }

      MediaItem mediaItem = (MediaItem) item.getData();
      if (mediaItem.isVideo()) {
        if (mediaItem.isLoaded()) {
          MediaViewController.openFromMedia(this, mediaItem, null, false);
        } else {
          if (!mediaItem.performClick(v, x, y)) {
            MediaViewController.openFromMedia(this, mediaItem, null, false);
          }
        }
      } else if (mediaItem.getType() == MediaItem.TYPE_VIDEO_MESSAGE) {
        if (mediaItem.isLoaded()) {
          tdlib.context().player().playPauseMessage(tdlib, mediaItem.getMessage(), null);
        } else {
          mediaItem.performClick(v);
        }
      } else {
        MediaViewController.openFromMedia(this, mediaItem, filter, false);
      }
    }
  }

  @Override
  public boolean ignoreHapticFeedbackSettings (float x, float y) {
    return Config.FORCE_TOUCH_ENABLED && !adapter.isInSelectMode();
  }

  @Override
  public boolean forceEnableVibration () {
    return Settings.instance().useCustomVibrations();
  }

  @Override
  public boolean needLongPress (float x, float y) {
    return true;
  }

  @Override
  public long getLongPressDuration () {
    return adapter.isInSelectMode() ? ViewConfiguration.getLongPressTimeout() : 250l;
  }

  @Override
  public boolean onLongPressRequestedAt (View v, float x, float y) {
    if (!Config.FORCE_TOUCH_ENABLED || adapter.isInSelectMode()) {
      return super.onLongClick(v);
    }

    ListItem item = (ListItem) v.getTag();
    if (item != null && item.getViewType() == ListItem.TYPE_SMALL_MEDIA) {
      MediaItem mediaItem = (MediaItem) item.getData();
      TdApi.Message message = mediaItem.getMessage();
      if (message == null || Td.isVideoNote(message.content)) {
        return super.onLongClick(v);
      }

      MediaCellView cellView = new MediaCellView(context());
      ForceTouchView.ForceTouchContext context = new ForceTouchView.ForceTouchContext(tdlib, v, cellView, null);

      cellView.setBoundForceTouchContext(context);

      MediaItem mediaItemCopy = MediaItem.copyOf(mediaItem, false);
      if (!mediaItemCopy.isLoaded()) {
        mediaItemCopy.download(true);
      }

      cellView.setMedia(mediaItemCopy);
      // cellView.autoplayIfNeeded();

      IntList ids = new IntList(3);
      IntList icons = new IntList(3);
      StringList strings = new StringList(3);

      TdApi.MessageProperties properties = tdlib.getMessagePropertiesSync(message);

      if (properties.canBeDeletedOnlyForSelf || properties.canBeDeletedForAllUsers) {
        ids.append(R.id.btn_messageDelete);
        icons.append(R.drawable.baseline_delete_24);
        strings.append(R.string.Delete);
      }

      if (alternateParent == null || !alternateParent.inSearchMode()) {
        ids.append(R.id.btn_messageSelect);
        icons.append(R.drawable.baseline_playlist_add_check_24);
        strings.append(R.string.Select);
      }

      if (properties.canBeForwarded) {
        ids.append(R.id.btn_messageShare);
        icons.append(R.drawable.baseline_forward_24);
        strings.append(R.string.Share);
      }

      ids.append(R.id.btn_showInChat);
      icons.append(R.drawable.baseline_visibility_24);
      strings.append(R.string.ShowInChat);

      context.setButtons(this, item, ids.get(), icons.get(), strings.get());

      if (tdlib.isMultiChat(chatId)) {
        TdlibSender sender = new TdlibSender(tdlib, message.chatId, message.senderId);
        String title = sender.isSelf() ? Lang.getString(R.string.FromYou) : sender.getName();
        context.setHeader(title, Lang.getRelativeTimestamp(mediaItemCopy.getSourceDate(), TimeUnit.SECONDS));
        context.setHeaderAvatar(sender.toSender(), null);
      }
      if (parent != null) {
        context.setAllowFullscreen(!parent.inSearchMode());
      } else if (alternateParent != null) {
        context.setAllowFullscreen(!alternateParent.inSearchMode());
      }

      if (this.context.openForceTouch(context)) {
        getRecyclerView().requestDisallowInterceptTouchEvent(true);
        return true;
      } else {
        cellView.performDestroy();
      }
    }

    return false;
  }

  @Override
  public void onLongPressFinish (View view, float x, float y) {
    getRecyclerView().requestDisallowInterceptTouchEvent(false);
    context().closeForceTouch();
  }

  @Override
  public void onLongPressMove (View view, MotionEvent e, float x, float y, float startX, float startY) {
    context().processForceTouchMoveEvent(x, y, startX, startY);
  }

  @Override
  public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
    if (actionId == R.id.btn_messageDelete) {
      tdlib.ui().showDeleteOptions(this, ((MediaItem) ((ListItem) arg).getData()).getMessage());
    } else if (actionId == R.id.btn_messageSelect) {
      toggleSelected((ListItem) arg);
    } else if (actionId == R.id.btn_messageShare) {
      ShareController c = new ShareController(this.context, tdlib);
      c.setArguments(new ShareController.Args(((MediaItem) ((ListItem) arg).getData()).getMessage()).setAllowCopyLink(true));
      c.show();
    } else if (actionId == R.id.btn_showInChat) {
      TdApi.Message message = ((MediaItem) ((ListItem) arg).getData()).getMessage();
      tdlib.ui().openChat(this, message.chatId, new TdlibUi.ChatOpenParameters().highlightMessage(message).passcodeUnlocked());
    }
  }

  @Override
  public void onAfterForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) { }

  @Override
  protected boolean setThumbLocation (MediaViewThumbLocation location, View view, MediaItem mediaItem) {
    return true;
  }
}
