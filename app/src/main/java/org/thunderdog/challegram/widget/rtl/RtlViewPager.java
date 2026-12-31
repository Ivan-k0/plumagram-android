/*
 * Copyright 2015 Diego Gómez Olvera
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.thunderdog.challegram.widget.rtl;

import android.content.Context;
import android.database.DataSetObserver;
import android.os.Parcel;
import android.os.Parcelable;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.ArrayMap;
import androidx.viewpager.widget.PagerAdapter;

import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.RtlCheckListener;
import org.thunderdog.challegram.widget.ViewPager;

import java.util.Map;

/**
 * ViewPager that reverses the items order in RTL locales.
 */
public class RtlViewPager extends ViewPager implements RtlCheckListener {

  @NonNull
  private final Map<OnPageChangeListener, ReverseOnPageChangeListener> reverseOnPageChangeListeners;

  @Nullable
  private DataSetObserver dataSetObserver;

  private boolean suppressOnPageChangeListeners;
  private boolean disableRtl;

  /** TGx101: a gesture that goes before the pages (the first folder pulled right → Saved); true — the pager doesn't see it */
  public interface Tgx101EdgeGesture {
    boolean onTouch (android.view.MotionEvent e);
  }

  private Tgx101EdgeGesture tgx101EdgeGesture;

  public void setTgx101EdgeGesture (Tgx101EdgeGesture gesture) {
    this.tgx101EdgeGesture = gesture;
  }

  @Override
  public boolean dispatchTouchEvent (android.view.MotionEvent e) {
    if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
      tgx101FingerDown = true;
      tgx101CheckAligned("touch");
    } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
      tgx101FingerDown = false;
      tgx101UpAt = android.os.SystemClock.uptimeMillis();
      // a drag the finger has left but the pages never let go of (no settling after it)
      postDelayed(() -> {
        if (tgx101ScrollState == SCROLL_STATE_DRAGGING && !tgx101FingerDown) {
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) { // TEMPORARY log, drop with the cause found
            org.thunderdog.challegram.Tgx101Diag.mark("pager: still dragging 0.6 s after the finger left, at " + getScrollX() + " px, page " + super.getCurrentItem() + ", letting go");
          }
          tgx101LetGo();
        }
      }, 600);
    }
    if (tgx101EdgeGesture != null && tgx101EdgeGesture.onTouch(e)) {
      tgx101EdgeTook = true;
      tgx101TraceSwipe(e);
      return true;
    }
    tgx101TraceSwipe(e);
    return super.dispatchTouchEvent(e);
  }

  // TGx101 (4PDA 2026-11-02: a dozen sideways swipes on the chat list, none moved the folders and the pager said nothing):
  // a clearly sideways swipe the pages didn't follow gets a line — who took it, where the pages stood, the screen's place
  private float tgx101DownX, tgx101DownY;
  private boolean tgx101EdgeTook, tgx101Dragged;

  private void tgx101TraceSwipe (android.view.MotionEvent e) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    switch (e.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN:
        tgx101DownX = e.getRawX();
        tgx101DownY = e.getRawY();
        tgx101EdgeTook = false;
        tgx101Dragged = tgx101ScrollState != SCROLL_STATE_IDLE;
        break;
      case android.view.MotionEvent.ACTION_MOVE:
        if (tgx101ScrollState == SCROLL_STATE_DRAGGING) tgx101Dragged = true;
        break;
      case android.view.MotionEvent.ACTION_UP:
      case android.view.MotionEvent.ACTION_CANCEL: {
        float dx = e.getRawX() - tgx101DownX, dy = e.getRawY() - tgx101DownY;
        if (tgx101Dragged || Math.abs(dx) < org.thunderdog.challegram.tool.Screen.dp(40f) || Math.abs(dx) < Math.abs(dy) * 2f) break;
        if (!tgx101EdgeTook && !canScrollHorizontally(dx > 0 ? -1 : 1)) break; // the first / last folder: nothing to go to
        int count = getAdapter() != null ? getAdapter().getCount() : 0;
        String off = org.thunderdog.challegram.Tgx101DiagHooks.offPlace(this);
        org.thunderdog.challegram.Tgx101Diag.mark("pager: sideways swipe " + Math.round(dx / org.thunderdog.challegram.tool.Screen.density()) + "dp not followed" +
          (tgx101EdgeTook ? " — the Saved pull took it" : "") +
          (e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL ? " (cancelled)" : "") +
          ", page " + super.getCurrentItem() + " of " + count + ", at " + getScrollX() + " px, width " + getWidth() +
          ", enabled " + isEnabled() + ", state " + tgx101ScrollState + (off.isEmpty() ? "" : ", off place: " + off));
        break;
      }
    }
  }

  // TGx101 (4PDA 2026-10-29, screenshot: the chat list cut by the left edge, a strip free on the right; «помогает
  // перезапуск / открытие любого чата»): the pages stood still a few dozen px off their place. The cause is not known;
  // a pager at rest that is not on a page is put back on the nearest one — at a touch, when the window comes back and
  // when a scroll ends — and the diagnostics say when that happened
  private int tgx101ScrollState = SCROLL_STATE_IDLE;

  private boolean tgx101FingerDown;
  private long tgx101UpAt;

  // (user 2026-10-30 «чаты сдвигаются в левый край и обрезаются»): the pages stuck in the dragging state long after the
  // finger left — nothing was settling them and tgx101CheckAligned skips a pager that is not at rest. A cancel lets
  // ViewPager end its drag and settle on the page. Only when no finger is down; a normal gesture is long over by 0.6 s
  private void tgx101LetGo () {
    if (tgx101FingerDown || getWidth() == 0 || getAdapter() == null) return;
    long now = android.os.SystemClock.uptimeMillis();
    android.view.MotionEvent cancel = android.view.MotionEvent.obtain(now, now, android.view.MotionEvent.ACTION_CANCEL, 0f, 0f, 0);
    super.onTouchEvent(cancel);
    cancel.recycle();
  }

  private long tgx101PutBackAt;
  private int tgx101PutBackLoops;

  private void tgx101CheckAligned (String why) {
    if (tgx101ScrollState != SCROLL_STATE_IDLE || isFakeDragging() || getWidth() == 0 || getAdapter() == null || getAdapter().getCount() == 0) {
      return;
    }
    int pageWidth = getWidth() + getPageMargin();
    int off = getScrollX() - super.getCurrentItem() * pageWidth;
    if (Math.abs(off) <= 1) {
      return;
    }
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101PutBackAt < 1000) {
      // (user 2026-11-01 19:37 «даже свайпы между папками не работают»): the settle below left it where it was — the pager
      // stands right by its own page layout, which then isn't «page × width» (after the tabs changed) — and ending that
      // settle called this again, every frame (32 000 times a minute); no swipe got through. A second try in a row is
      // left alone
      if (tgx101PutBackLoops++ == 0) {
        org.thunderdog.challegram.Tgx101Diag.mark("pager: still " + off + " px off page " + super.getCurrentItem() + " at " + getScrollX() + " px after putting back — left alone");
      }
      return;
    }
    tgx101PutBackAt = now;
    tgx101PutBackLoops = 0;
    // TEMPORARY diagnostics (user 2026-10-30: drop once the cause of the shifted chat list is found)
    org.thunderdog.challegram.Tgx101Diag.mark("pager: stood " + off + " px off page " + super.getCurrentItem() + " at " + getScrollX() + " px (" + why + "), state " + tgx101ScrollState + ", " + (now - tgx101UpAt) + " ms after the finger, put back");
    if (beginFakeDrag()) {
      endFakeDrag(); // settles on the nearest page and tells the listeners (header, attached screens)
    }
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && w != oldw && oldw != 0) {
      org.thunderdog.challegram.Tgx101Diag.mark("pager: width " + oldw + " → " + w + ", at " + getScrollX() + " px, page " + super.getCurrentItem() + ", state " + tgx101ScrollState);
    }
  }

  @Override
  public void onWindowFocusChanged (boolean hasWindowFocus) {
    super.onWindowFocusChanged(hasWindowFocus);
    if (hasWindowFocus) {
      post(() -> tgx101CheckAligned("window back"));
    }
  }

  public RtlViewPager(Context context) {
    super(context);
    reverseOnPageChangeListeners = new ArrayMap<>(1);
    this.isRtl = Lang.rtl();
    super.addOnPageChangeListener(new SimpleOnPageChangeListener() {
      @Override
      public void onPageScrollStateChanged (int state) {
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
          // test builds: how each scroll of the pages starts and ends — to see what left them off their place
          org.thunderdog.challegram.Tgx101Diag.mark("pager: " + (state == SCROLL_STATE_DRAGGING ? "dragging" : state == SCROLL_STATE_SETTLING ? "settling" : "idle") + " at " + getScrollX() + " px, page " + RtlViewPager.super.getCurrentItem() + ", width " + getWidth());
          org.thunderdog.challegram.Tgx101LagBox.swipe(state == SCROLL_STATE_DRAGGING ? org.thunderdog.challegram.Tgx101LagBox.SWIPE : state == SCROLL_STATE_SETTLING ? org.thunderdog.challegram.Tgx101LagBox.SETTLE : org.thunderdog.challegram.Tgx101LagBox.STILL);
          if (state == SCROLL_STATE_DRAGGING) org.thunderdog.challegram.Tgx101Diag.watchMainFrames("pages swiped", 1200);
        }
        tgx101ScrollState = state;
        if (state == SCROLL_STATE_IDLE) {
          post(() -> tgx101CheckAligned("scroll ended"));
        }
      }
    });
  }

  public void setDisableRtl (boolean disableRtl) {
    if (this.disableRtl != disableRtl) {
      this.disableRtl = disableRtl;
      checkRtl();
    }
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    registerRtlDataSetObserver(super.getAdapter());
  }

  @Override
  protected void onDetachedFromWindow() {
    unregisterRtlDataSetObserver();
    super.onDetachedFromWindow();
  }

  private void registerRtlDataSetObserver(PagerAdapter adapter) {
    if (adapter instanceof ReverseAdapter && dataSetObserver == null) {
      dataSetObserver = new RevalidateIndicesOnContentChange((ReverseAdapter) adapter);
      adapter.registerDataSetObserver(dataSetObserver);
      ((ReverseAdapter) adapter).revalidateIndices(false);
    }
  }

  private void unregisterRtlDataSetObserver() {
    final PagerAdapter adapter = super.getAdapter();

    if (adapter instanceof ReverseAdapter && dataSetObserver != null) {
      adapter.unregisterDataSetObserver(dataSetObserver);
      dataSetObserver = null;
    }
  }

  @Override
  public void setCurrentItem(int item, boolean smoothScroll) {
    super.setCurrentItem(convert(item), smoothScroll);
  }

  @Override
  public void setCurrentItem(int item) {
    super.setCurrentItem(convert(item));
  }

  @Override
  public int getCurrentItem() {
    return convert(super.getCurrentItem());
  }

  private int convert(int position) {
    if (position >= 0 && isRtl()) {
      return getAdapter() == null ? 0 : getAdapter().getCount() - position - 1;
    } else {
      return position;
    }
  }

  @Nullable
  @Override
  public PagerAdapter getAdapter() {
    final PagerAdapter adapter = super.getAdapter();
    return adapter instanceof ReverseAdapter ? ((ReverseAdapter) adapter).getInnerAdapter() : adapter;
  }

  @Override
  public void fakeDragBy(float xOffset) {
    super.fakeDragBy(isRtl() ? xOffset : -xOffset);
  }

  @Override
  public void checkRtl () {
    boolean isRtl = !disableRtl && Lang.rtl();
    if (this.isRtl != isRtl) {
      PagerAdapter adapter = getAdapter();
      int position = adapter != null ? getCurrentItem() : PagerAdapter.POSITION_NONE;
      this.isRtl = isRtl;
      if (adapter != null) {
        setAdapter(adapter);
        setCurrentItem(position);
      }
    }
  }

  @Override
  public void setAdapter(@Nullable PagerAdapter adapter) {
    unregisterRtlDataSetObserver();

    final boolean rtlReady = adapter != null && isRtl();
    if (rtlReady) {
      adapter = new ReverseAdapter(adapter);
      registerRtlDataSetObserver(adapter);
    }
    super.setAdapter(adapter);
    if (rtlReady) {
      setCurrentItemWithoutNotification(0);
    }
  }

  private void setCurrentItemWithoutNotification(int index) {
    suppressOnPageChangeListeners = true;
    setCurrentItem(index, false);
    suppressOnPageChangeListeners = false;
  }

  private boolean isRtl;

  protected boolean isRtl() {
    return isRtl;
  }

  @Override
  public void addOnPageChangeListener(@NonNull OnPageChangeListener listener) {
    final ReverseOnPageChangeListener reverseListener = new ReverseOnPageChangeListener(listener);
    reverseOnPageChangeListeners.put(listener, reverseListener);
    listener = reverseListener;
    super.addOnPageChangeListener(listener);
  }

  @Override
  public void removeOnPageChangeListener(@NonNull OnPageChangeListener listener) {
    listener = reverseOnPageChangeListeners.remove(listener);
    super.removeOnPageChangeListener(listener);
  }

  @Override
  public Parcelable onSaveInstanceState() {
    return new SavedState(super.onSaveInstanceState(), getCurrentItem(), isRtl());
  }

  @Override
  public void onRestoreInstanceState(Parcelable state) {
    SavedState ss = (SavedState) state;
    super.onRestoreInstanceState(ss.superState);
    if (ss.isRTL != isRtl()) setCurrentItem(ss.position, false);
  }

  private class ReverseAdapter extends PagerAdapterWrapper {

    private int lastCount;

    public ReverseAdapter(@NonNull PagerAdapter adapter) {
      super(adapter);
      lastCount = adapter.getCount();
    }

    @Override
    public CharSequence getPageTitle(int position) {
      return super.getPageTitle(reverse(position));
    }

    @Override
    public float getPageWidth(int position) {
      return super.getPageWidth(reverse(position));
    }

    @Override
    public int getItemPosition(Object object) {
      final int itemPosition = super.getItemPosition(object);
      return itemPosition < 0 ? itemPosition : reverse(itemPosition);
    }

    @Override
    public Object instantiateItem(ViewGroup container, int position) {
      return super.instantiateItem(container, reverse(position));
    }

    @Override
    public void destroyItem(ViewGroup container, int position, Object object) {
      super.destroyItem(container, reverse(position), object);
    }

    @Override
    public void setPrimaryItem(ViewGroup container, int position, Object object) {
      super.setPrimaryItem(container, lastCount - position - 1, object);
    }

    private int reverse(int position) {
      return getCount() - position - 1;
    }

    private void revalidateIndices (boolean changed) {
      final int newCount = getCount();
      if (newCount != lastCount) {
        setCurrentItemWithoutNotification(getCurrentItem());
        lastCount = newCount;
      }
    }
  }

  private static class RevalidateIndicesOnContentChange extends DataSetObserver {
    @NonNull
    private final ReverseAdapter adapter;

    private RevalidateIndicesOnContentChange(@NonNull ReverseAdapter adapter) {
      this.adapter = adapter;
    }

    @Override
    public void onChanged() {
      super.onChanged();
      adapter.superNotifyDataSetChanged();
      adapter.revalidateIndices(true);
    }
  }

  private class ReverseOnPageChangeListener implements OnPageChangeListener {

    @NonNull
    private final OnPageChangeListener original;

    private int pagerPosition;

    private ReverseOnPageChangeListener(@NonNull OnPageChangeListener original) {
      this.original = original;
      pagerPosition = -1;
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
      positionOffset = ViewPager.clampPositionOffset(positionOffset);
      if (!suppressOnPageChangeListeners) {
        if (isRtl()) {
          if (positionOffset == 0f && positionOffsetPixels == 0) {
            pagerPosition = reverse(position);
          } else {
            pagerPosition = reverse(position + 1);
          }
          original.onPageScrolled(pagerPosition, positionOffset > 0 ? 1f - positionOffset : positionOffset, positionOffsetPixels);
        } else {
          original.onPageScrolled(pagerPosition = position, positionOffset, positionOffsetPixels);
        }
      }
    }

    @Override
    public void onPageSelected(int position) {
      if (!suppressOnPageChangeListeners) {
        if (isRtl()) {
          original.onPageSelected(reverse(position));
        } else {
          original.onPageSelected(position);
        }
      }
    }

    @Override
    public void onPageScrollStateChanged(int state) {
      if (!suppressOnPageChangeListeners) {
        original.onPageScrollStateChanged(state);
      }
    }

    private int reverse(int position) {
      final PagerAdapter adapter = getAdapter();
      return adapter == null ? position : adapter.getCount() - position - 1;
    }
  }

  public static class SavedState implements Parcelable {

    Parcelable superState;
    int position;
    boolean isRTL;

    public SavedState(Parcelable superState, int position, boolean isRTL) {
      super();
      this.superState = superState;
      this.position = position;
      this.isRTL = isRTL;
    }

    @SuppressWarnings("deprecation")
    SavedState(Parcel in, ClassLoader loader) {
      if (loader == null) {
        loader = getClass().getClassLoader();
      }
      superState = in.readParcelable(loader);
      position = in.readInt();
      isRTL = in.readByte() != 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
      out.writeParcelable(superState, flags);
      out.writeInt(position);
      out.writeByte(isRTL ? (byte) 1 : (byte) 0);
    }

    @Override
    public int describeContents() {
      return 0;
    }

    public static final ClassLoaderCreator<SavedState> CREATOR = new
      ClassLoaderCreator<SavedState>() {
        @Override
        public SavedState createFromParcel(Parcel source, ClassLoader loader) {
          return new SavedState(source, loader);
        }

        @Override
        public SavedState createFromParcel(Parcel source) {
          return new SavedState(source, null);
        }

        public SavedState[] newArray(int size) {
          return new SavedState[size];
        }
      };
  }
}