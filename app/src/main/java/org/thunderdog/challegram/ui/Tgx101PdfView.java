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
package org.thunderdog.challegram.ui;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-05 01:39 «грамотный просмотр и редактор пдф», 2026-12-06 «делай выделение текста и пдф»): a PDF
 * read right in the app. Pages one under another, fitted to the width; two fingers or a double tap zoom in, and once the
 * page stands its visible part is drawn again at the exact scale, so text stays sharp at any zoom. A long press on the
 * text selects a word (Android 15+, the system's PDF engine), the two handles take it further on that page; links open
 * by a tap.
 *
 * The renderer lives on its own thread: every call to it goes there, the pictures come back to be drawn.
 */
@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
public final class Tgx101PdfView extends View {
  public interface Listener {
    void onOpened (int pageCount);
    void onFailed (Throwable t);
    void onPageChanged (int page, int pageCount);
    /** the selection changed: {@code text} null — none; {@code anchorTop}/{@code anchorBottom} — where it is on screen */
    void onSelection (@Nullable String text, float anchorTop, float anchorBottom);
    void onLink (String url);
    void onNoTextHere ();
  }

  private static final float MAX_ZOOM = 6f;

  private final Listener listener;
  private final HandlerThread thread = new HandlerThread("tgx101-pdf");
  private final Handler worker;

  // touched on the worker only
  private ParcelFileDescriptor fd;
  private PdfRenderer renderer;

  // page sizes in points, set once on open
  private int pageCount;
  private int[] pageW, pageH;
  private volatile boolean closed;

  // layout, in px at zoom 1
  private float[] pageTop, pageScale; // pageScale: px per point at zoom 1
  private float pageWidth, contentHeight;
  private int laidOutWidth;

  private float zoom = 1f, scrollX, scrollY;
  private int currentPage = -1;

  private static final int PAGES_BYTES = 96 * 1024 * 1024;
  private int pagesBytes = PAGES_BYTES;
  private final LruCache<Integer, Bitmap> pages = new LruCache<Integer, Bitmap>(PAGES_BYTES) {
    @Override
    protected int sizeOf (Integer key, Bitmap value) {
      return value.getByteCount();
    }
  };
  private final java.util.Set<Integer> pending = new java.util.HashSet<>();

  // the sharp picture of what is seen, made once zoomed in and standing still
  private static final class Detail {
    int page;
    float zoom, left, top; // where it was made: page's place on screen
    Bitmap bitmap;
  }
  private final List<Detail> details = new ArrayList<>();
  private volatile int detailGeneration;

  private final Paint pagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final Paint plainPaint = new Paint();
  private final Paint shadowPaint = new Paint();
  private final Paint selectionPaint = new Paint();
  private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final Rect src = new Rect();

  private final OverScroller scroller;
  private final GestureDetector gestures;
  private final ScaleGestureDetector scaler;
  private boolean scaling;
  private ValueAnimator zoomAnimator;

  public Tgx101PdfView (Context context, Listener listener) {
    super(context);
    this.listener = listener;
    thread.start();
    worker = new Handler(thread.getLooper());
    scroller = new OverScroller(context);
    shadowPaint.setColor(0x22000000);
    plainPaint.setColor(Color.WHITE);
    gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
      @Override
      public boolean onDown (@NonNull MotionEvent e) {
        scroller.forceFinished(true);
        return true;
      }

      @Override
      public boolean onScroll (@Nullable MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
        if (dragging != DRAG_NONE) return true;
        scrollBy(dx, dy);
        return true;
      }

      @Override
      public boolean onFling (@Nullable MotionEvent e1, @NonNull MotionEvent e2, float vx, float vy) {
        if (dragging != DRAG_NONE || scaling) return false;
        scroller.fling((int) scrollX, (int) scrollY, (int) -vx, (int) -vy, 0, (int) maxScrollX(), 0, (int) maxScrollY());
        postInvalidateOnAnimation();
        return true;
      }

      @Override
      public boolean onDoubleTap (@NonNull MotionEvent e) {
        animateZoom(zoom > 1.2f ? 1f : 2.5f, e.getX(), e.getY());
        return true;
      }

      @Override
      public boolean onSingleTapConfirmed (@NonNull MotionEvent e) {
        if (hasSelection()) {
          clearSelection();
          return true;
        }
        tapLink(e.getX(), e.getY());
        return true;
      }

      @Override
      public void onLongPress (@NonNull MotionEvent e) {
        if (scaling) return;
        selectWordAt(e.getX(), e.getY());
      }
    });
    scaler = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
      @Override
      public boolean onScaleBegin (@NonNull ScaleGestureDetector d) {
        scaling = true;
        if (zoomAnimator != null) zoomAnimator.cancel();
        return true;
      }

      @Override
      public boolean onScale (@NonNull ScaleGestureDetector d) {
        setZoom(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY());
        return true;
      }

      @Override
      public void onScaleEnd (@NonNull ScaleGestureDetector d) {
        scaling = false;
        scheduleDetail();
      }
    });
    scaler.setQuickScaleEnabled(false);
  }

  // Opening

  public void open (File file) {
    worker.post(() -> {
      try {
        fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        renderer = new PdfRenderer(fd);
        int count = renderer.getPageCount();
        int[] w = new int[count], h = new int[count];
        for (int i = 0; i < count; i++) {
          try (PdfRenderer.Page page = renderer.openPage(i)) {
            w[i] = Math.max(1, page.getWidth());
            h[i] = Math.max(1, page.getHeight());
          }
        }
        Tgx101Diag.mark("pdf: opened, " + count + " page(s), " + file.length() / 1024 + " KB");
        UI.post(() -> {
          if (closed) return;
          pageCount = count;
          pageW = w;
          pageH = h;
          laidOutWidth = 0;
          requestLayout();
          invalidate();
          listener.onOpened(count);
        });
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: can't open — " + t.getClass().getSimpleName() + ": " + t.getMessage());
        closeOnWorker();
        UI.post(() -> {
          if (!closed) listener.onFailed(t);
        });
      }
    });
  }

  public void close () {
    closed = true;
    if (zoomAnimator != null) zoomAnimator.cancel();
    worker.removeCallbacksAndMessages(null);
    worker.post(() -> {
      closeOnWorker();
      thread.quitSafely();
    });
    pages.evictAll();
    details.clear();
  }

  private void closeOnWorker () {
    try {
      if (renderer != null) renderer.close();
    } catch (Throwable ignored) { }
    renderer = null;
    try {
      if (fd != null) fd.close();
    } catch (Throwable ignored) { }
    fd = null;
  }

  public int getPageCount () {
    return pageCount;
  }

  // Layout

  private float side () {
    return Screen.dp(8f);
  }

  private void layoutPages () {
    int width = getWidth();
    if (pageCount == 0 || width == 0 || width == laidOutWidth) return;
    laidOutWidth = width;
    float gap = Screen.dp(8f), top = gap;
    pageWidth = width - side() * 2;
    pageTop = new float[pageCount];
    pageScale = new float[pageCount];
    for (int i = 0; i < pageCount; i++) {
      pageScale[i] = pageWidth / effW(i);
      pageTop[i] = top;
      if (!isGone(i)) top += effH(i) * pageScale[i] + gap;
    }
    contentHeight = top;
    pages.evictAll(); // made for another width
    details.clear();
    if (pendingPage >= 0 && pendingPage < pageCount) { // TGx101: where the file was left (Tgx101FilePlace)
      scrollY = (pageTop[pendingPage] + pendingFraction * pageHeight(pendingPage)) * zoom;
      pendingPage = -1;
    }
    clampScroll();
    updateCurrentPage();
  }

  private int pendingPage = -1;
  private float pendingFraction;

  /** opens at page {@code page}, {@code fraction} of it above the top of the screen */
  public void setPlace (int page, float fraction) {
    pendingPage = page;
    pendingFraction = Math.max(0f, Math.min(1f, fraction));
  }

  /** {page, the part of it above the top of the screen}, or null before the pages are laid out */
  public float[] getPlace () {
    if (pageTop == null || pageCount == 0) return null;
    float top = scrollY / zoom;
    int page = 0;
    for (int i = 0; i < pageCount; i++) {
      if (pageTop[i] <= top) page = i;
      else break;
    }
    float fraction = Math.max(0f, Math.min(1f, (top - pageTop[page]) / Math.max(1f, pageHeight(page))));
    return new float[] {page, fraction};
  }

  private float pageHeight (int i) {
    return isGone(i) ? 0 : effH(i) * pageScale[i];
  }

  // TGx101 (user 2026-12-06 «лёгкий PDF»): pages turned by 90° steps or taken out, shown so right away; saved as a new
  // PDF of pictures (Tgx101PdfController). A turned page has no selection or links — its text points no longer match
  private int[] rotation; // quarter turns clockwise
  private boolean[] gone;

  private boolean isGone (int i) {
    return gone != null && gone[i];
  }

  private int turns (int i) {
    return rotation != null ? rotation[i] & 3 : 0;
  }

  private float effW (int i) {
    return turns(i) % 2 == 1 ? pageH[i] : pageW[i];
  }

  private float effH (int i) {
    return turns(i) % 2 == 1 ? pageW[i] : pageH[i];
  }

  private void relayout () {
    clearSelection();
    laidOutWidth = 0;
    pages.evictAll();
    details.clear();
    requestLayout();
    invalidate();
  }

  public int getCurrentPage () {
    return Math.max(0, currentPage);
  }

  public void rotatePage (int i) {
    if (i < 0 || i >= pageCount) return;
    if (rotation == null) rotation = new int[pageCount];
    rotation[i] = (rotation[i] + 1) & 3;
    relayout();
  }

  /** false: it's the last page left */
  public boolean removePage (int i) {
    if (i < 0 || i >= pageCount) return true;
    if (gone == null) gone = new boolean[pageCount];
    int left = 0;
    for (int k = 0; k < pageCount; k++) if (!gone[k]) left++;
    if (left <= 1) return false;
    gone[i] = true;
    relayout();
    return true;
  }

  public boolean hasPageEdits () {
    for (int i = 0; i < pageCount; i++) if (turns(i) != 0 || isGone(i)) return true;
    return false;
  }

  public void resetPageEdits () {
    rotation = null;
    gone = null;
    relayout();
  }

  public interface FilesCallback {
    void onFiles (@Nullable List<File> files);
  }

  /** draws page {@code i} turned as shown, {@code k} px per point, on white */
  private Bitmap renderTurned (int i, float k) {
    int w = Math.max(1, Math.round(pageW[i] * k)), h = Math.max(1, Math.round(pageH[i] * k));
    Bitmap natural = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    natural.eraseColor(Color.WHITE);
    try (PdfRenderer.Page page = renderer.openPage(i)) {
      page.render(natural, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
    }
    int t = turns(i);
    if (t == 0) return natural;
    Bitmap out = Bitmap.createBitmap(t % 2 == 1 ? h : w, t % 2 == 1 ? w : h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(out);
    c.drawBitmap(natural, turnMatrix(t, w, h, 1f), new Paint(Paint.FILTER_BITMAP_FLAG));
    natural.recycle();
    return out;
  }

  /** a w×h picture scaled by {@code s}, turned {@code t} quarters clockwise, its top-left at 0,0 */
  private static Matrix turnMatrix (int t, float w, float h, float s) {
    Matrix m = new Matrix();
    m.setScale(s, s);
    m.postRotate(t * 90f);
    if (t == 1) m.postTranslate(h * s, 0);
    else if (t == 2) m.postTranslate(w * s, h * s);
    else if (t == 3) m.postTranslate(0, w * s);
    return m;
  }

  private static float exportScale (float w, float h) {
    return Math.min(2.5f, 2480f / Math.max(w, h)); // ~180 dpi, at most 2480 px on the long side
  }

  /** every page left, as shown, to JPEG files «base - N.jpg» */
  public void exportImages (File dir, String base, FilesCallback callback) {
    worker.post(() -> {
      List<File> files = new ArrayList<>();
      try {
        int n = 0;
        for (int i = 0; renderer != null && i < pageCount; i++) {
          if (isGone(i)) continue;
          Bitmap b = renderTurned(i, exportScale(pageW[i], pageH[i]));
          File f = new File(dir, base + " - " + (++n) + ".jpg");
          try (java.io.OutputStream out = new java.io.FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.JPEG, 90, out);
          }
          b.recycle();
          files.add(f);
        }
        Tgx101Diag.mark("pdf: " + files.size() + " page(s) saved as pictures");
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: pictures failed — " + t.getClass().getSimpleName());
        files = null;
      }
      final List<File> result = files;
      UI.post(() -> {
        if (!closed) callback.onFiles(result);
      });
    });
  }

  /** a new PDF of the pages left, turned as shown — each page a picture */
  public void exportPdf (File file, FilesCallback callback) {
    worker.post(() -> {
      boolean ok = false;
      android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
      try {
        int n = 0;
        for (int i = 0; renderer != null && i < pageCount; i++) {
          if (isGone(i)) continue;
          float k = exportScale(pageW[i], pageH[i]);
          Bitmap b = renderTurned(i, k);
          int t = turns(i);
          int w = t % 2 == 1 ? pageH[i] : pageW[i], h = t % 2 == 1 ? pageW[i] : pageH[i];
          android.graphics.pdf.PdfDocument.Page page = doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(w, h, ++n).create());
          Canvas c = page.getCanvas();
          c.scale(1f / k, 1f / k);
          c.drawBitmap(b, 0, 0, new Paint(Paint.FILTER_BITMAP_FLAG));
          doc.finishPage(page);
          b.recycle();
        }
        try (java.io.OutputStream out = new java.io.FileOutputStream(file)) {
          doc.writeTo(out);
        }
        ok = true;
        Tgx101Diag.mark("pdf: saved with changes, " + n + " page(s), " + file.length() / 1024 + " KB");
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: saving with changes failed — " + t.getClass().getSimpleName());
      } finally {
        doc.close();
      }
      final boolean done = ok;
      UI.post(() -> {
        if (!closed) callback.onFiles(done ? java.util.Collections.singletonList(file) : null);
      });
    });
  }

  private float maxScrollX () {
    return Math.max(0f, getWidth() * zoom - getWidth());
  }

  private float maxScrollY () {
    return Math.max(0f, contentHeight * zoom - getHeight());
  }

  private void clampScroll () {
    scrollX = Math.max(0f, Math.min(maxScrollX(), scrollX));
    scrollY = Math.max(0f, Math.min(maxScrollY(), scrollY));
  }

  private void scrollBy (float dx, float dy) {
    scrollX += dx;
    scrollY += dy;
    clampScroll();
    onMoved();
  }

  private void setZoom (float newZoom, float focusX, float focusY) {
    newZoom = Math.max(1f, Math.min(MAX_ZOOM, newZoom));
    float cx = (scrollX + focusX) / zoom, cy = (scrollY + focusY) / zoom;
    zoom = newZoom;
    scrollX = cx * zoom - focusX;
    scrollY = cy * zoom - focusY;
    clampScroll();
    onMoved();
  }

  private void animateZoom (float to, float focusX, float focusY) {
    if (zoomAnimator != null) zoomAnimator.cancel();
    final float from = zoom;
    zoomAnimator = ValueAnimator.ofFloat(0f, 1f);
    zoomAnimator.setDuration(240);
    zoomAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
    zoomAnimator.addUpdateListener(a -> setZoom(from + (to - from) * (float) a.getAnimatedValue(), focusX, focusY));
    zoomAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        scheduleDetail();
      }
    });
    zoomAnimator.start();
  }

  private void onMoved () {
    detailGeneration++;
    if (detailRunnable != null) worker.removeCallbacks(detailRunnable);
    invalidate();
    updateCurrentPage();
    if (hasSelection()) notifySelection();
  }

  private void updateCurrentPage () {
    if (pageTop == null) return;
    float center = (scrollY + getHeight() / 2f) / zoom;
    int page = 0;
    for (int i = 0; i < pageCount; i++) {
      if (pageTop[i] <= center) page = i;
      else break;
    }
    if (page != currentPage) {
      currentPage = page;
      listener.onPageChanged(page, pageCount);
    }
  }

  @Override
  public void computeScroll () {
    if (scroller.computeScrollOffset()) {
      scrollX = scroller.getCurrX();
      scrollY = scroller.getCurrY();
      clampScroll();
      onMoved();
      if (scroller.isFinished()) scheduleDetail();
      else postInvalidateOnAnimation();
    }
  }

  // Touch

  private static final int DRAG_NONE = 0, DRAG_START = 1, DRAG_END = 2;
  private int dragging = DRAG_NONE;

  @SuppressLint("ClickableViewAccessibility")
  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (pageTop == null) return true;
    int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN && hasSelection()) {
      dragging = handleAt(e.getX(), e.getY());
      if (dragging != DRAG_NONE) getParent().requestDisallowInterceptTouchEvent(true);
    }
    if (dragging != DRAG_NONE) {
      if (action == MotionEvent.ACTION_MOVE) {
        dragHandle(e.getX(), e.getY());
      } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
        dragging = DRAG_NONE;
        notifySelection();
      }
      return true;
    }
    scaler.onTouchEvent(e);
    gestures.onTouchEvent(e);
    if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && scroller.isFinished() && !scaling) {
      scheduleDetail();
    }
    return true;
  }

  /** the page under a point on screen, or -1 */
  private int pageAt (float x, float y) {
    if (pageTop == null) return -1;
    for (int i = 0; i < pageCount; i++) {
      float left = side() * zoom - scrollX, top = pageTop[i] * zoom - scrollY;
      if (y >= top && y <= top + pageHeight(i) * zoom && x >= left && x <= left + pageWidth * zoom) return i;
    }
    return -1;
  }

  private float pageLeft () {
    return side() * zoom - scrollX;
  }

  private float pageTopOnScreen (int i) {
    return pageTop[i] * zoom - scrollY;
  }

  /** screen → page points */
  private Point toPage (int page, float x, float y) {
    float s = pageScale[page] * zoom;
    int px = Math.round((x - pageLeft()) / s), py = Math.round((y - pageTopOnScreen(page)) / s);
    return new Point(Math.max(0, Math.min(pageW[page], px)), Math.max(0, Math.min(pageH[page], py)));
  }

  // Rendering

  private Runnable detailRunnable;

  private void scheduleDetail () {
    if (detailRunnable != null) worker.removeCallbacks(detailRunnable);
    detailRunnable = null;
    if (zoom <= 1.05f || closed || pageTop == null) return;
    final int generation = detailGeneration, viewW = getWidth(), viewH = getHeight();
    final float z = zoom, sx = scrollX, sy = scrollY;
    detailRunnable = () -> renderDetail(generation, z, sx, sy, viewW, viewH);
    worker.postDelayed(detailRunnable, 120);
  }

  private long pageBytes (int i) {
    return 4L * Math.max(1, Math.round(pageW[i] * pageScale[i])) * Math.max(1, Math.round(pageH[i] * pageScale[i]));
  }

  /**
   * Asks for the pages on screen and, when they fit beside them, for the ones a screen ahead and behind. Three pages of a wide
   * 1440p screen take 170 MB: with 96 MB for all, each page pushed another out, that one was asked for again, and an open
   * document was drawn anew without end.
   */
  private void requestPages (int viewH) {
    long need = 0;
    for (int i = 0; i < pageCount; i++) {
      float top = pageTopOnScreen(i);
      if (!isGone(i) && top + pageHeight(i) * zoom > 0 && top < viewH) need += pageBytes(i);
    }
    int limit = (int) Math.min(Integer.MAX_VALUE, Math.max(PAGES_BYTES, need));
    if (limit != pagesBytes && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) { // there are no PDFs before it
      pagesBytes = limit;
      pages.resize(limit);
    }
    long room = pagesBytes - need;
    for (int pass = 0; pass < 3; pass++) { // on screen, below, above
      for (int i = 0; i < pageCount; i++) {
        if (isGone(i)) continue;
        float top = pageTopOnScreen(i), bottom = top + pageHeight(i) * zoom;
        if (bottom < -viewH || top > viewH * 2) continue;
        int where = bottom <= 0 ? 2 : top >= viewH ? 1 : 0;
        if (where != pass) continue;
        if (pass != 0) {
          long bytes = pageBytes(i);
          if (bytes > room) continue;
          room -= bytes;
        }
        if (pages.get(i) == null) requestPage(i);
      }
    }
  }

  private void requestPage (int i) {
    if (pending.contains(i) || closed) return;
    pending.add(i);
    final int width = Math.max(1, Math.round(pageW[i] * pageScale[i])); // the page upright; drawn turned (onDraw)
    final int height = Math.max(1, Math.round(pageH[i] * pageScale[i]));
    final int generation = laidOutWidth;
    worker.post(() -> {
      Bitmap bitmap = null;
      try {
        if (renderer != null) {
          try (PdfRenderer.Page page = renderer.openPage(i)) {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
          }
        }
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: page " + (i + 1) + " not drawn — " + t.getClass().getSimpleName());
      }
      final Bitmap result = bitmap;
      UI.post(() -> {
        pending.remove(i);
        if (closed) return;
        if (generation != laidOutWidth) { // turned meanwhile: asked for again at the new size
          invalidate();
          return;
        }
        if (result == null) return;
        pages.put(i, result);
        invalidate();
      });
    });
  }

  /** on the worker: the part of each page that is seen, at the exact scale */
  private void renderDetail (int generation, float z, float sx, float sy, int viewW, int viewH) {
    if (renderer == null) return;
    List<Detail> made = new ArrayList<>();
    for (int i = 0; i < pageCount; i++) {
      if (isGone(i) || turns(i) != 0) continue; // a turned page stays at its plain picture
      float left = side() * z - sx, top = pageTop[i] * z - sy;
      float right = left + pageWidth * z, bottom = top + pageHeight(i) * z;
      if (bottom <= 0 || top >= viewH) continue;
      float visLeft = Math.max(0, left), visTop = Math.max(0, top), visRight = Math.min(viewW, right), visBottom = Math.min(viewH, bottom);
      int w = Math.round(visRight - visLeft), h = Math.round(visBottom - visTop);
      if (w <= 0 || h <= 0) continue;
      if (generation != detailGeneration) return; // moved meanwhile
      try (PdfRenderer.Page page = renderer.openPage(i)) {
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        Matrix m = new Matrix();
        float s = pageScale[i] * z;
        m.setScale(s, s);
        m.postTranslate(left - visLeft, top - visTop);
        page.render(bitmap, null, m, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        Detail d = new Detail();
        d.page = i;
        d.zoom = z;
        d.left = visLeft + sx; // in zoomed content coordinates
        d.top = visTop + sy;
        d.bitmap = bitmap;
        made.add(d);
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: sharp part of page " + (i + 1) + " not drawn — " + t.getClass().getSimpleName());
      }
    }
    UI.post(() -> {
      if (closed || generation != detailGeneration) return;
      details.clear();
      details.addAll(made);
      invalidate();
    });
  }

  // TGx101 (user 2026-12-06 «нужен тёмный режим для пдф»): the pages drawn with their brightness turned over — white
  // paper goes dark grey, black text light grey, colours keep their hue; pictures turn over too, as in other readers
  private boolean dark;
  private static final android.graphics.ColorMatrixColorFilter DARK_FILTER;
  static {
    float k = (220f - 28f) / 255f; // white → 28, black → 220
    float r = 0.299f * 2, g = 0.587f * 2, b = 0.114f * 2;
    DARK_FILTER = new android.graphics.ColorMatrixColorFilter(new float[] {
      (1 - r) * k, -g * k, -b * k, 0, 255 * k + 28,
      -r * k, (1 - g) * k, -b * k, 0, 255 * k + 28,
      -r * k, -g * k, (1 - b) * k, 0, 255 * k + 28,
      0, 0, 0, 1, 0
    });
  }
  private final Paint detailPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

  public void setDark (boolean dark) {
    if (this.dark == dark) return;
    this.dark = dark;
    pagePaint.setColorFilter(dark ? DARK_FILTER : null);
    detailPaint.setColorFilter(dark ? DARK_FILTER : null);
    plainPaint.setColor(dark ? 0xff1c1c1c : Color.WHITE);
    invalidate();
  }

  public boolean isDark () {
    return dark;
  }

  @Override
  protected void onDraw (@NonNull Canvas c) {
    c.drawColor(dark ? 0xff0e0e0e : Theme.getColor(ColorId.background)); // dark pages: the gaps between them dark too
    if (pageCount == 0) return;
    layoutPages();
    int viewH = getHeight();
    float left = pageLeft();
    requestPages(viewH);
    for (int i = 0; i < pageCount; i++) {
      float top = pageTopOnScreen(i), h = pageHeight(i) * zoom, w = pageWidth * zoom;
      if (isGone(i)) continue;
      if (top + h <= 0 || top >= viewH) continue;
      Bitmap bitmap = pages.get(i);
      rect.set(left - 1, top - 1, left + w + 1, top + h + 2);
      c.drawRect(rect, shadowPaint);
      rect.set(left, top, left + w, top + h);
      if (bitmap != null && turns(i) != 0) {
        int t = turns(i);
        Matrix m = turnMatrix(t, bitmap.getWidth(), bitmap.getHeight(), w / (t % 2 == 1 ? bitmap.getHeight() : bitmap.getWidth()));
        m.postTranslate(left, top);
        c.drawBitmap(bitmap, m, pagePaint);
      } else if (bitmap != null) {
        src.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
        c.drawBitmap(bitmap, src, rect, pagePaint);
      } else {
        c.drawRect(rect, plainPaint);
      }
    }
    for (Detail d : details) {
      if (d.zoom != zoom) continue;
      c.drawBitmap(d.bitmap, d.left - scrollX, d.top - scrollY, detailPaint);
    }
    drawSelection(c);
  }

  // Links

  private void tapLink (float x, float y) {
    if (Build.VERSION.SDK_INT < 35) return;
    int page = pageAt(x, y);
    if (page < 0 || turns(page) != 0) return;
    Point p = toPage(page, x, y);
    worker.post(() -> {
      if (renderer == null) return;
      try (PdfRenderer.Page pg = renderer.openPage(page)) {
        for (android.graphics.pdf.content.PdfPageLinkContent link : pg.getLinkContents()) {
          for (RectF b : link.getBounds()) {
            if (b.contains(p.x, p.y)) {
              String url = link.getUri().toString();
              UI.post(() -> {
                if (!closed) listener.onLink(url);
              });
              return;
            }
          }
        }
      } catch (Throwable ignored) { }
    });
  }

  // Selection (Android 15+)

  private int selPage = -1;
  private Point selStart, selEnd; // page points
  private final List<RectF> selRects = new ArrayList<>(); // page points
  private String selText;
  private int selRequest;

  public boolean hasSelection () {
    return selPage >= 0 && !selRects.isEmpty();
  }

  public @Nullable String selectedText () {
    return hasSelection() ? selText : null;
  }

  public void clearSelection () {
    boolean had = selPage >= 0;
    selPage = -1;
    selRects.clear();
    selText = null;
    selRequest++;
    invalidate();
    if (had) listener.onSelection(null, 0, 0);
  }

  private void selectWordAt (float x, float y) {
    int page = pageAt(x, y);
    if (page < 0 || turns(page) != 0) return;
    if (Build.VERSION.SDK_INT < 35) {
      listener.onNoTextHere();
      return;
    }
    Point p = toPage(page, x, y);
    org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, HapticFeedbackConstants.LONG_PRESS);
    select(page, p, p, true);
  }

  public void selectAllOnPage () {
    int page = selPage >= 0 ? selPage : currentPage;
    if (page < 0 || Build.VERSION.SDK_INT < 35) return;
    final int request = ++selRequest;
    worker.post(() -> {
      if (renderer == null) return;
      try (PdfRenderer.Page pg = renderer.openPage(page)) {
        int length = 0;
        for (android.graphics.pdf.content.PdfPageTextContent t : pg.getTextContents()) length += t.getText().length();
        android.graphics.pdf.models.selection.PageSelection s = length == 0 ? null : pg.selectContent(
          new android.graphics.pdf.models.selection.SelectionBoundary(0), new android.graphics.pdf.models.selection.SelectionBoundary(length));
        postSelection(request, page, s, null, null, true);
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: select all failed — " + t.getClass().getSimpleName());
      }
    });
  }

  @RequiresApi(35)
  private void select (int page, Point start, Point end, boolean word) {
    final int request = ++selRequest;
    worker.post(() -> {
      if (renderer == null || request != selRequest) return;
      try (PdfRenderer.Page pg = renderer.openPage(page)) {
        android.graphics.pdf.models.selection.PageSelection s = pg.selectContent(
          new android.graphics.pdf.models.selection.SelectionBoundary(start), new android.graphics.pdf.models.selection.SelectionBoundary(end));
        if (word && !hasText(s)) {
          // (user 2026-12-06 «если я нажимаю между строк, то он это тоже считает как картинку»): a hold in the gap between
          // lines or beside them takes the nearest word of the page; «no text» only when the page has no text at all
          // (vivo video 21:50: still «no text» — the nearest point fell on a space between words, which selects nothing):
          // the line's points are tried from the finger's x outwards until one holds a word
          RectF line = nearestText(pg, start);
          if (line != null) {
            int y = Math.round(line.centerY());
            float step = Math.max(2f, line.height() / 3f);
            float x0 = Math.max(line.left + 1, Math.min(line.right - 1, start.x));
            for (int i = 0; i < 40; i++) {
              float x = x0 + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * step;
              if (x < line.left || x > line.right) continue;
              Point near = new Point(Math.round(x), y);
              android.graphics.pdf.models.selection.PageSelection t = pg.selectContent(new android.graphics.pdf.models.selection.SelectionBoundary(near), new android.graphics.pdf.models.selection.SelectionBoundary(near));
              if (hasText(t)) {
                s = t;
                break;
              }
            }
            Tgx101Diag.mark("pdf: hold beside the text → " + (hasText(s) ? "the nearest word" : "no word found on the nearest line"));
          } else {
            Tgx101Diag.mark("pdf: hold — the page has no text");
          }
        }
        postSelection(request, page, s, word ? null : start, word ? null : end, word);
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: selection failed — " + t.getClass().getSimpleName() + ": " + t.getMessage());
      }
    });
  }

  @RequiresApi(35)
  private static boolean hasText (@Nullable android.graphics.pdf.models.selection.PageSelection s) {
    if (s == null) return false;
    for (android.graphics.pdf.content.PdfPageTextContent t : s.getSelectedTextContents()) {
      if (!t.getText().trim().isEmpty() && !t.getBounds().isEmpty()) return true;
    }
    return false;
  }

  /** the text box nearest to {@code p} (page points), null when the page has no text */
  @RequiresApi(35)
  private static @Nullable RectF nearestText (PdfRenderer.Page pg, Point p) {
    RectF best = null;
    float bestDistance = Float.MAX_VALUE;
    for (android.graphics.pdf.content.PdfPageTextContent t : pg.getTextContents()) {
      for (RectF r : t.getBounds()) {
        if (r.width() <= 0 || r.height() <= 0) continue;
        float dx = p.x < r.left ? r.left - p.x : p.x > r.right ? p.x - r.right : 0;
        float dy = p.y < r.top ? r.top - p.y : p.y > r.bottom ? p.y - r.bottom : 0;
        float d = dx * dx + dy * dy * 4f; // a line above or below counts farther than a word beside
        if (d < bestDistance) {
          bestDistance = d;
          best = r;
        }
      }
    }
    return best;
  }

  @RequiresApi(35)
  private void postSelection (int request, int page, @Nullable android.graphics.pdf.models.selection.PageSelection s, @Nullable Point start, @Nullable Point end, boolean fresh) {
    List<RectF> rects = new ArrayList<>();
    StringBuilder text = new StringBuilder();
    if (s != null) {
      for (android.graphics.pdf.content.PdfPageTextContent t : s.getSelectedTextContents()) {
        text.append(t.getText());
        rects.addAll(t.getBounds());
      }
    }
    UI.post(() -> {
      if (closed || request != selRequest) return;
      if (rects.isEmpty() || text.toString().trim().isEmpty()) {
        if (fresh) {
          clearSelection();
          listener.onNoTextHere();
        }
        return;
      }
      selPage = page;
      selRects.clear();
      selRects.addAll(rects);
      selText = text.toString();
      RectF first = rects.get(0), last = rects.get(rects.size() - 1);
      selStart = start != null ? start : new Point(Math.round(first.left), Math.round(first.centerY()));
      selEnd = end != null ? end : new Point(Math.round(last.right), Math.round(last.centerY()));
      invalidate();
      if (dragging == DRAG_NONE) notifySelection();
    });
  }

  private void notifySelection () {
    if (!hasSelection()) return;
    float s = pageScale[selPage] * zoom, top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
    float pageTopY = pageTopOnScreen(selPage);
    for (RectF r : selRects) {
      top = Math.min(top, pageTopY + r.top * s);
      bottom = Math.max(bottom, pageTopY + r.bottom * s);
    }
    listener.onSelection(selText, top, bottom);
  }

  private float handleRadius () {
    return Screen.dp(11f);
  }

  /** the end of the selection on screen: {x, y of the line's bottom} */
  private float[] handlePoint (boolean start) {
    float s = pageScale[selPage] * zoom;
    RectF r = start ? selRects.get(0) : selRects.get(selRects.size() - 1);
    float x = pageLeft() + (start ? r.left : r.right) * s;
    float y = pageTopOnScreen(selPage) + r.bottom * s;
    return new float[] {x, y};
  }

  private int handleAt (float x, float y) {
    if (!hasSelection()) return DRAG_NONE;
    float touch = Screen.dp(28f);
    float[] a = handlePoint(true), b = handlePoint(false);
    float da = (float) Math.hypot(x - a[0], y - (a[1] + handleRadius())), db = (float) Math.hypot(x - b[0], y - (b[1] + handleRadius()));
    if (Math.min(da, db) > touch) return DRAG_NONE;
    return da <= db ? DRAG_START : DRAG_END;
  }

  private void dragHandle (float x, float y) {
    if (!hasSelection() || Build.VERSION.SDK_INT < 35) return;
    // the finger is under the line: the point is taken a little above it
    Point p = toPage(selPage, x, y - handleRadius() * 2.5f);
    if (dragging == DRAG_START) selStart = p;
    else selEnd = p;
    select(selPage, selStart, selEnd, false);
  }

  private void drawSelection (Canvas c) {
    if (!hasSelection()) return;
    selectionPaint.setColor(ColorUtils.alphaColor(.28f, Theme.getColor(ColorId.textLink))); // as in a message bubble
    float s = pageScale[selPage] * zoom, left = pageLeft(), top = pageTopOnScreen(selPage);
    for (RectF r : selRects) {
      rect.set(left + r.left * s, top + r.top * s, left + r.right * s, top + r.bottom * s);
      c.drawRect(rect, selectionPaint);
    }
    // (user 2026-12-06 «ручки есть, но их не видно»): with the app's dark theme they took its text colour — near white,
    // on a white page. They're blue now, darker on a light page and lighter on a dark one
    handlePaint.setColor(dark ? 0xff64b5f6 : 0xff1e88e5);
    float radius = handleRadius();
    for (int i = 0; i < 2; i++) {
      float[] p = handlePoint(i == 0);
      c.drawCircle(p[0], p[1] + radius, radius, handlePaint);
      rect.set(i == 0 ? p[0] : p[0] - radius, p[1], i == 0 ? p[0] + radius : p[0], p[1] + radius);
      c.drawRect(rect, handlePaint); // a drop: square on the side the text is
    }
  }

  // Whole text (Android 15+)

  public interface TextCallback {
    void onText (@Nullable String text);
  }

  public void loadAllText (TextCallback callback) {
    if (Build.VERSION.SDK_INT < 35) {
      callback.onText(null);
      return;
    }
    worker.post(() -> {
      StringBuilder b = new StringBuilder();
      try {
        for (int i = 0; renderer != null && i < pageCount; i++) {
          try (PdfRenderer.Page pg = renderer.openPage(i)) {
            for (android.graphics.pdf.content.PdfPageTextContent t : pg.getTextContents()) b.append(t.getText());
          }
          b.append("\n\n");
        }
      } catch (Throwable t) {
        Tgx101Diag.mark("pdf: whole text failed — " + t.getClass().getSimpleName());
      }
      String text = b.toString().trim();
      UI.post(() -> callback.onText(text.isEmpty() ? null : text));
    });
  }
}
