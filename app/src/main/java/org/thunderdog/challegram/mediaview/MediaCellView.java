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
 * File created on 01/09/2015 at 03:14
 */
package org.thunderdog.challegram.mediaview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.CancellationSignal;
import androidx.core.view.GestureDetectorCompat;
import androidx.media3.common.PlaybackException;

import com.davemorrissey.labs.subscaleview.ImageSource;
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageFileLocal;
import org.thunderdog.challegram.loader.ImageFileRemote;
import org.thunderdog.challegram.loader.ImageLoader;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.gif.GifActor;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.mediaview.crop.CropState;
import org.thunderdog.challegram.mediaview.crop.CroppedLayout;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.gl.EGLEditorView;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.widget.FileProgressComponent;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.SparseDrawableView;

import java.io.File;
import java.util.Collections;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Destroyable;
import tgx.player.SoftwareVideo;
import tgx.player.VideoDecoderOption;
import tgx.player.VideoFailure;
import tgx.td.Td;

public class MediaCellView extends ViewGroup implements
  MediaCellViewDetector.Callback,
  Runnable,
  ImageFile.RotationListener,
  FileProgressComponent.SimpleListener,
  VideoPlayerView.Callback,
  Destroyable,
  ForceTouchView.StateListener,
  FactorAnimator.Target {
  private static final float SCALE_FACTOR = .25f;
  // TGx101 (user video 2026-10-24 15:32 «анимацию по нашему стандарту»): a double tap zoomed in 140 ms (70 at the
  // phone's ×0.5) — 2 frames, it read as a jump. Like the official app: ~260 ms, fast start, soft stop
  public static final int ZOOM_DURATION = 260;

  private @Nullable MediaItem media;
  private float factor; // 0f - normal, 1f - out of screen, -1f - fade out

  private final ImageReceiver imageReceiver;
  private final GifReceiver gifReceiver;
  private final AvatarReceiver avatarReceiver;
  private final ImageReceiver imagePreviewReceiver;
  private final ImageReceiver miniThumbnail;
  private Receiver preview;
  private Receiver receiver;

  private MediaCellViewDetector detector;

  private ForegroundView overlayView;
  private CellImageView imageView;
  private @Nullable VideoPlayerView playerView;

  /** TGx101 (user 2026-11-20 «chromecast»): the player to cast from, when a video is shown */
  public @Nullable org.thunderdog.challegram.player.Tgx101Cast.Source tgx101CastSource () {
    return playerView != null && media != null && media.isVideo() && !media.isGifType() && !media.isSecret() ? playerView.tgx101CastSource : null;
  }
  private CellButtonView buttonView;
  private CellVideoView videoParentView;
  private BufferingProgressBarWrap bufferingProgressView;

  private final ClippingSubsamplingImageView subsamplingImageView;

  private class ForegroundView extends View {
    public ForegroundView (Context context) {
      super(context);
    }

    private float backgroundAlpha;

    public void setBackgroundAlpha (float alpha) {
      if (this.backgroundAlpha != alpha) {
        this.backgroundAlpha = alpha;
        invalidate();
      }
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      if (receiver != null && imageAlpha != 0f && revealFactor != 0f) {
        c.drawRect(receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom(), Paints.fillingPaint(ColorUtils.color((int) (255f * backgroundAlpha), forceTouchMode ? 0xffffffff : 0)));
      }
    }
  }

  private Runnable resetZoomRunnable;

  public MediaCellView (Context context) {
    super(context);

    this.detector = new MediaCellViewDetector(context, this, this);

    this.imageView = new CellImageView(context);
    this.imageView.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Config.USE_HARDWARE_PHOTO_VIEWER_CONFIG) {
      SubsamplingScaleImageView.setPreferredBitmapConfig(Bitmap.Config.HARDWARE);
    } else {
      SubsamplingScaleImageView.setPreferredBitmapConfig(Bitmap.Config.ARGB_8888);
    }
    this.subsamplingImageView = new ClippingSubsamplingImageView(context) {
      @SuppressWarnings("ClickableViewAccessibility")
      @Override
      public boolean onTouchEvent (@NonNull MotionEvent event) {
        if (!subsamplingModeEnabled || !isReady()) {
          return false;
        }
        ViewParent parent = MediaCellView.this.getParent();
        if (!(parent instanceof MediaView)) {
          return false;
        }
        MediaView mediaView = (MediaView) parent;
        mediaView.setIgnoreDisallowInterceptTouchEvent(true);
        tgx101OnTouch(event);
        boolean res = tgx101TouchWithGlide(event, super::onTouchEvent);
        mediaView.setIgnoreDisallowInterceptTouchEvent(false);
        return res;
      }
    };
    this.subsamplingImageView.setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE);
    this.subsamplingImageView.setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE);
    this.subsamplingImageView.setOrientation(SubsamplingScaleImageView.ORIENTATION_USE_EXIF);
    this.subsamplingImageView.setMaxScale(Float.MAX_VALUE);
    this.subsamplingImageView.setEagerLoadingEnabled(false);
    this.subsamplingImageView.setDoubleTapZoomScale(1f);
    this.subsamplingImageView.setDoubleTapZoomDuration(subsamplingZoomDuration());
    final GestureDetectorCompat gestureDetector = new GestureDetectorCompat(context, new GestureDetector.SimpleOnGestureListener() {
      @Override
      public boolean onSingleTapConfirmed(MotionEvent e) {
        if (subsamplingModeEnabled && subsamplingImageView.isReady() && canTouch(false)) {
          subsamplingImageView.performClick();
          ViewParent parent = getParent();
          if (parent instanceof MediaView) {
            ((MediaView) parent).onMediaClick(e.getX(), e.getY());
            return true;
          }
        }
        return false;
      }
    });
    //noinspection ClickableViewAccessibility
    this.subsamplingImageView.setOnTouchListener((view, event) -> gestureDetector.onTouchEvent(event));
    this.subsamplingImageView.setOnStateChangedListener(new SubsamplingScaleImageView.DefaultOnStateChangedListener() {
      @Override
      public void onScaleChanged (float newScale, int origin) {
        if (origin == SubsamplingScaleImageView.ORIGIN_DOUBLE_TAP_ZOOM || origin == SubsamplingScaleImageView.ORIGIN_ANIM) {
          if (resetZoomRunnable != null) {
            UI.removePendingRunnable(resetZoomRunnable);
          } else {
            resetZoomRunnable = () -> {
              if (subsamplingImageView.isReady() && subsamplingImageView.getScale() != subsamplingImageView.getMinScale()) {
                float difference = subsamplingImageView.getScale() - subsamplingImageView.getMinScale();
                int widthDiff = (int) (subsamplingImageView.getSWidth() * difference);
                int heightDiff = (int) (subsamplingImageView.getSHeight() * difference);
                if (widthDiff == 0 && heightDiff == 0) {
                  subsamplingImageView.resetScaleAndCenter();
                }
              }
            };
          }
          UI.post(resetZoomRunnable, 280l);
        } else {
          if (resetZoomRunnable != null) {
            UI.removePendingRunnable(resetZoomRunnable);
          }
        }
      }
    });
    this.subsamplingImageView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    this.subsamplingImageView.setAlpha(0f);
    this.subsamplingImageView.setOnImageEventListener(new SubsamplingScaleImageView.DefaultOnImageEventListener() {
      @Override
      public void onReady () {
        float maxScale = Math.max(subsamplingImageView.getMinScale() * 2f, Math.max(1f, Screen.density()) * 3f);
        subsamplingImageView.setMaxScale(maxScale);
        subsamplingImageView.setDoubleTapZoomScale(Math.min(maxScale, Math.max(1f, subsamplingImageView.getMinScale() * 2.5f)));
        if (subsamplingModeEnabled) {
          setSubsamplingImageLoaded(true);
        }
      }
    });

    this.imageReceiver = new ImageReceiver(imageView, 0);
    this.imageReceiver.prepareToBeCropped();
    this.gifReceiver = new GifReceiver(imageView);
    this.avatarReceiver = new AvatarReceiver(imageView);
    this.avatarReceiver.setDisplayFullSizeOnlyInFullScreen(true);
    this.avatarReceiver.setScaleMode(AvatarReceiver.ScaleMode.FIT_CENTER);
    this.avatarReceiver.setFullScreen(true, false);
    this.imagePreviewReceiver = new ImageReceiver(imageView, 0);
    this.imagePreviewReceiver.prepareToBeCropped();
    this.miniThumbnail = new ImageReceiver(imageView, 0);
    this.miniThumbnail.prepareToBeCropped();

    FrameLayoutFix imageViewParent = new FrameLayoutFix(context);
    imageViewParent.setLayoutParams(FrameLayoutFix.newParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    imageViewParent.addView(imageView);
    imageViewParent.addView(subsamplingImageView);

    this.receiver = imageReceiver;
    this.preview = imagePreviewReceiver;

    addView(imageViewParent);

    this.overlayView = new ForegroundView(context);
    this.overlayView.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addView(overlayView);

    this.buttonView = new CellButtonView(context);
    this.buttonView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    addView(buttonView);

    this.bufferingProgressView = new BufferingProgressBarWrap(context);
    this.bufferingProgressView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    addView(bufferingProgressView);
  }

  private boolean subsamplingModeEnabled, subsamplingImageLoaded;

  private static void recycle (SubsamplingScaleImageView imageView) {
    imageView.recycle();
    imageView.setMaxScale(Float.MAX_VALUE);
    imageView.setDoubleTapZoomScale(1f);
  }

  private void setSubsamplingModeEnabled (boolean isEnabled) {
    if (this.subsamplingModeEnabled != isEnabled) {
      this.subsamplingModeEnabled = isEnabled;
      if (!isEnabled) {
        setSubsamplingImageLoaded(false);
        recycle(subsamplingImageView);
        if (subsamplingLoadSignal != null) {
          subsamplingLoadSignal.cancel();
          subsamplingLoadSignal = null;
        }
      }
    }
  }

  private void setSubsamplingImageLoaded (boolean isLoaded) {
    if (this.subsamplingImageLoaded != isLoaded) {
      this.subsamplingImageLoaded = isLoaded;
      subsamplingImageView.setAlpha(isLoaded || forceTouchMode ? 1f : 0f);
      if (isLoaded) {
        imageView.invalidate();
      }
    }
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    final int childCount = getChildCount();

    final int parentWidth = getMeasuredWidth();
    final int parentHeight = getMeasuredHeight();

    final int availWidth = fullWidth - paddingHorizontal * 2;
    final int availHeight = fullHeight - offsetTop - offsetBottom; // TGx101 (user 2026-10-19 «редактор фото не исправлен»): the editor's top row counts — the drawing layer fitted the photo to the whole height and its black mask cut the bottom off
    int imageWidth, imageHeight;
    int imageWidthCropped, imageHeightCropped;
    if (media != null) {
      if (media.isVideo() && media.isRotated()) {
        imageWidth = media.getHeight();
        imageHeight = media.getWidth();
      } else {
        imageWidth = media.getWidth();
        imageHeight = media.getHeight();
      }
    } else {
      imageWidth = imageHeight = 0;
    }
    if (imageWidth == 0 || imageHeight == 0) {
      imageWidth = availWidth;
      imageHeight = availHeight;
      imageWidthCropped = availWidth;
      imageHeightCropped = availHeight;
    } else {
      float ratio;

      CropState cropState = media.getCropState();
      if (cropState != null && !cropState.isRegionEmpty()) {
        imageWidthCropped = (int) ((double) imageWidth * cropState.getRegionWidth());
        imageHeightCropped = (int) ((double) imageHeight * cropState.getRegionHeight());
      } else {
        imageWidthCropped = imageWidth;
        imageHeightCropped = imageHeight;
      }

      ratio = Math.min((float) availWidth / (float) imageWidth, (float) availHeight / (float) imageHeight);
      imageWidth *= ratio;
      imageHeight *= ratio;

      ratio = Math.min((float) availWidth / (float) imageWidthCropped, (float) availHeight / (float) imageHeightCropped);
      imageWidthCropped *= ratio;
      imageHeightCropped *= ratio;
    }


    int centerX = paddingHorizontal + availWidth / 2;
    int centerY = offsetTop + availHeight / 2;

    int exactLeft = centerX - imageWidth / 2;
    int exactRight = centerX + imageWidth / 2;
    int exactTop = centerY - imageHeight / 2;
    int exactBottom = centerY + imageHeight / 2;

    int exactLeftCropped = centerX - imageWidthCropped / 2;
    int exactRightCropped = centerX + imageWidthCropped / 2;
    int exactTopCropped = centerY - imageHeightCropped / 2;
    int exactBottomCropped = centerY + imageHeightCropped / 2;

    for (int i = 0; i < childCount; i++) {
      View view = getChildAt(i);
      ViewGroup.LayoutParams params = view.getLayoutParams();
      if (view instanceof EGLEditorView) {
        ((EGLEditorView) view).setCenter(centerX, centerY);
        view.layout(0, 0, parentWidth, parentHeight);
      } else if (params != null && params.width == LayoutParams.WRAP_CONTENT && params.height == LayoutParams.WRAP_CONTENT && !forceTouchMode) {
        view.layout(exactLeft, exactTop, exactRight, exactBottom);
      } else {
        view.layout(0, 0, parentWidth, parentHeight);
      }
    }

    zoomComponents();
    checkPostRotation(false);
  }

  private boolean forceTouchMode;
  private ForceTouchView.ForceTouchContext forceTouchContext;

  public void setBoundForceTouchContext (ForceTouchView.ForceTouchContext context) {
    this.forceTouchMode = true;
    this.forceTouchContext = context;
    this.subsamplingImageView.setAlpha(1f);
  }

  private boolean enableEarlyLoad;

  public void setEnableEarlyLoad () {
    enableEarlyLoad = true;
  }

  @Override
  public void onPrepareToEnterForceTouch (ForceTouchView.ForceTouchContext context) {
    if (enableEarlyLoad) {
      loadMedia(false, 1f);
    }
  }

  @Override
  public void onPrepareToExitForceTouch (ForceTouchView.ForceTouchContext context) {
    pauseIfPlaying();
  }

  @Override
  public void onCompletelyShownForceTouch (ForceTouchView.ForceTouchContext context) {
    if (!enableEarlyLoad) {
      loadMedia(false, 1f);
    }
    autoplayIfNeeded(false);
  }

  @Override
  public void onDestroyForceTouch (ForceTouchView.ForceTouchContext context) { }

  /*@Override
  public int getOffsetHorizontal () {
    return offsetHorizontal;
  }

  @Override
  public int getOffsetTop () {
    return offsetTop;
  }

  @Override
  public int getOffsetBottom () {
    return offsetBottom;
  }*/

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    if (forceTouchMode && media != null) {
      final int maxWidth = MeasureSpec.getSize(widthMeasureSpec);
      final int maxHeight = MeasureSpec.getSize(heightMeasureSpec) - (forceTouchContext.hasFooter() ? Screen.dp(56f) : 0)/* - (forceTouchContext.hasHeader() ? Screen.dp(56f) : 0)*/;
      final int minWidth = forceTouchContext.getMinimumWidth();

      int photoWidth = media.getWidth();
      int photoHeight = media.getHeight();

      float ratio = Math.min((float) maxWidth / (float) photoWidth, (float) maxHeight / (float) photoHeight);
      photoWidth *= ratio;
      photoHeight *= ratio;

      widthMeasureSpec = MeasureSpec.makeMeasureSpec(Math.max(minWidth, photoWidth), MeasureSpec.EXACTLY);
      heightMeasureSpec = MeasureSpec.makeMeasureSpec(photoHeight, MeasureSpec.EXACTLY);

      setMeasuredDimension(widthMeasureSpec, heightMeasureSpec);
      layoutReceivers();
      measureChildren(widthMeasureSpec, heightMeasureSpec);
      checkRotationAndScale();
      return;
    }

    setMeasuredDimension(widthMeasureSpec, heightMeasureSpec);

    final int childCount = getChildCount();

    final int availWidth = fullWidth - paddingHorizontal * 2;
    final int availHeight = fullHeight - offsetTop - offsetBottom; // TGx101: as in onLayout
    int imageWidth, imageHeight;
    int imageWidthCropped, imageHeightCropped;
    if (media != null) {
      if (media.isVideoRenderRotated(true)) {
        imageWidth = media.getHeight();
        imageHeight = media.getWidth();
      } else {
        imageWidth = media.getWidth();
        imageHeight = media.getHeight();
      }
    } else {
      imageWidth = imageHeight = 0;
    }
    if (imageWidth == 0 || imageHeight == 0) {
      imageWidth = availWidth;
      imageHeight = availHeight;
      imageWidthCropped = availWidth;
      imageHeightCropped = availHeight;
    } else {
      float ratio;

      CropState cropState = media.getCropState();
      if (cropState != null && !cropState.isRegionEmpty()) {
        double width = cropState.getRight() - cropState.getLeft();
        double height = cropState.getBottom() - cropState.getTop();
        imageWidthCropped = (int) ((double) imageWidth * width);
        imageHeightCropped = (int) ((double) imageHeight * height);
      } else {
        imageWidthCropped = imageWidth;
        imageHeightCropped = imageHeight;
      }

      ratio = Math.min((float) availWidth / (float) imageWidth, (float) availHeight / (float) imageHeight);
      imageWidth *= ratio;
      imageHeight *= ratio;

      ratio = Math.min((float) availWidth / (float) imageWidthCropped, (float) availHeight / (float) imageHeightCropped);
      imageWidthCropped *= ratio;
      imageHeightCropped *= ratio;
    }

    for (int i = 0; i < childCount; i++) {
      View view = getChildAt(i);
      if (view instanceof EGLEditorView) {
        ((EGLEditorView) view).setViewSizes(imageWidth, imageHeight, imageWidthCropped, imageHeightCropped);
        measureChild(view, widthMeasureSpec, heightMeasureSpec);
      } else {
        LayoutParams params = view.getLayoutParams();
        if (params != null && params.width == LayoutParams.WRAP_CONTENT && params.height == LayoutParams.WRAP_CONTENT) {
          measureChild(view,
            MeasureSpec.makeMeasureSpec(imageWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(imageHeight, MeasureSpec.EXACTLY)
          );
        } else {
          measureChild(view, widthMeasureSpec, heightMeasureSpec);
        }
      }
    }

    zoomComponents();
    checkPostRotation(false);
  }

  private class CellVideoView extends ViewGroup {
    public CellVideoView (Context context) {
      super(context);
    }

    // TGx101 (user 2026-11-13 «сделай как на ютубе… не мелькает лишнего»): a glow behind the video, the way that site does
    // it — not a mirror, the frame shrunk to a few dozen pixels, stretched over the whole screen, blurred and dimmed. A new
    // frame is taken every 1.5 s while playing and the glow flows into it over a second, so cuts in the video never flash.
    // Cost: one readback of a 32-pixel picture per 1.5 s and a few draw calls; the blur is the GPU's (Android 12+), older
    // phones get the bare stretched picture, already soft at that size.
    // (user 2026-12-07, variant 3 of the mockup, the way the sample app does it): the glow is the video's own edges carried
    // into the bars, rebuilt as often as the video changes — every frame while playing, a few times a second when paused (a seek
    // still shows). See Tgx101EdgeGlow. Cost: one readback of a 48-px picture and ~3k points of arithmetic per frame.
    private final Tgx101EdgeGlow tgx101Edge = new Tgx101EdgeGlow();
    private final android.graphics.Paint tgx101Dim = new android.graphics.Paint();
    private float tgx101GlowShown; // 0…1, the glow's own fade in and out
    private long tgx101GlowShownAt;
    private boolean tgx101GlowGrabPosted, tgx101GlowMarked;
    private long tgx101GlowBuildNs, tgx101GlowGrabNs; private int tgx101GlowBuilds;
    private static final long TGX101_GLOW_PLAYING = 33, TGX101_GLOW_PAUSED = 300, TGX101_GLOW_FADE = 350;

    private boolean tgx101MirrorWanted () {
      // (Lenovo S820, Android 4.2, journal 2026-12-30: 72 stalls, 30 s of one minute with a video open, up to 0.9 s each):
      // reading the frame back waits for the GPU on the main thread there — old systems keep the plain black bars
      if (android.os.Build.VERSION.SDK_INT < 21) return false;
      org.thunderdog.challegram.unsorted.Settings st = org.thunderdog.challegram.unsorted.Settings.instance();
      boolean portrait = getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE;
      return st.tgx101PlayerMirror() && (!portrait || st.tgx101PlayerAmbientPortrait()) && media != null && (media.isVideo() || media.isGif())
        && hideStaticView && videoReady && revealFactor >= 1f && !disappearing && factor == 0f && !tgx101Closing && !isZoomed() && !forceTouchMode;
    }

    private final Runnable tgx101GlowGrab = () -> {
      tgx101GlowGrabPosted = false;
      if (tgx101MirrorWanted() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerAmbient() == org.thunderdog.challegram.unsorted.Settings.AMBIENT_GLOW) {
        tgx101GrabGlow();
        tgx101ScheduleGlowGrab();
      }
    };

    private void tgx101ScheduleGlowGrab () {
      if (!tgx101GlowGrabPosted) {
        tgx101GlowGrabPosted = true;
        postDelayed(tgx101GlowGrab, isPlaying ? TGX101_GLOW_PLAYING : TGX101_GLOW_PAUSED);
      }
    }

    private volatile boolean tgx101GlowCopyPending;
    private long tgx101GlowSlowAt;

    private void tgx101GrabGlow () {
      if (playerView == null || getChildCount() == 0 || tgx101GlowCopyPending) return;
      View v = getChildAt(0);
      float ratio = playerView.tgx101FrameRatio();
      if (ratio <= 0f || v.getWidth() <= 0) return;
      if (playerView.tgx101CanCopyAsync()) {
        // the GPU copies the frame, the main thread goes on; the glow is built when it's there
        // (Xiaomi: building took 1.6–3 ms of the main thread on every frame) the copy lands on the glow's own thread and the
        // field is built there; the main thread only swaps the finished picture in
        android.graphics.Bitmap into = tgx101Edge.sampleFor(ratio, playerView.tgx101Rotation());
        if (into == null) return;
        final long g0 = System.nanoTime();
        final int w = getWidth(), h = getHeight(), l = v.getLeft(), t = v.getTop(), r = v.getRight(), b = v.getBottom();
        tgx101GlowCopyPending = playerView.tgx101CopyAsync(into, tgx101GlowHandler(), ok -> {
          long t0 = System.nanoTime();
          boolean built = ok && tgx101Edge.build(w, h, l, t, r, b);
          long buildNs = System.nanoTime() - t0;
          post(() -> {
            tgx101GlowCopyPending = false;
            if (built) {
              tgx101Edge.show();
              tgx101CountGlow(v, into, t0 - g0, buildNs);
            }
          });
        });
        if (tgx101GlowCopyPending) return;
      }
      // the slow read (no GPU copy here): on the main thread, so a few times a second at most
      long now = android.os.SystemClock.uptimeMillis();
      if (tgx101Edge.hasGlow() && now - tgx101GlowSlowAt < TGX101_GLOW_PAUSED) return;
      tgx101GlowSlowAt = now;
      android.graphics.Bitmap into = tgx101Edge.sampleFor(ratio, 0);
      long g0 = System.nanoTime();
      if (into == null || !playerView.tgx101GrabInto(into)) return;
      tgx101BuildGlow(v, into, System.nanoTime() - g0);
    }

    private void tgx101BuildGlow (View v, android.graphics.Bitmap into, long readNs) {
      long t0 = System.nanoTime();
      if (!tgx101Edge.build(getWidth(), getHeight(), v.getLeft(), v.getTop(), v.getRight(), v.getBottom())) return;
      tgx101Edge.show();
      tgx101CountGlow(v, into, readNs, System.nanoTime() - t0);
    }

    private void tgx101CountGlow (View v, android.graphics.Bitmap into, long readNs, long buildNs) {
      tgx101GlowGrabNs += readNs;
      tgx101GlowBuildNs += buildNs;
      if (++tgx101GlowBuilds == 100 || !tgx101GlowMarked) {
        org.thunderdog.challegram.Tgx101Diag.mark("glow: from the video's edges, sample " + into.getWidth() + "×" + into.getHeight() + (playerView != null && playerView.tgx101CanCopyAsync() ? " (GPU copy, turned " + playerView.tgx101Rotation() + "°)" : " (slow read)") + ", video " + v.getLeft() + "…" + v.getRight() + " × " + v.getTop() + "…" + v.getBottom() + " in " + getWidth() + "×" + getHeight() + ", frame read " + (tgx101GlowGrabNs / Math.max(1, tgx101GlowBuilds) / 1000) + " µs, built " + (tgx101GlowBuildNs / Math.max(1, tgx101GlowBuilds) / 1000) + " µs avg over " + tgx101GlowBuilds + ", scene cuts " + tgx101Edge.cuts);
        tgx101GlowMarked = true;
        if (tgx101GlowBuilds >= 100) { tgx101GlowBuilds = 0; tgx101GlowBuildNs = 0; tgx101GlowGrabNs = 0; }
      }
      invalidate();
    }

    void tgx101ResetGlow () {
      tgx101Edge.reset();
      tgx101GlowMarked = false;
      tgx101GlowShown = 0f;
      tgx101GlowShownAt = 0;
      invalidate();
    }


    @Override
    protected void dispatchDraw (Canvas c) {
      View v = getChildCount() > 0 ? getChildAt(0) : null;
      boolean wanted = v != null && v.getVisibility() == View.VISIBLE && v.getWidth() > 0 && tgx101MirrorWanted();
      long now = android.os.SystemClock.uptimeMillis();
      if (wanted && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerAmbient() == org.thunderdog.challegram.unsorted.Settings.AMBIENT_MIRROR) {
        tgx101GlowShown = 0f;
        tgx101DrawMirror(c, v);
        return;
      }
      if (wanted) {
        if (!tgx101Edge.hasGlow()) tgx101GrabGlow();
        tgx101ScheduleGlowGrab();
      }
      // fades in when it comes, out when zoomed; gone at once when the viewer closes or the setting is off
      boolean softOut = !disappearing && !tgx101Closing && factor == 0f && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerMirror();
      float target = wanted && tgx101Edge.hasGlow() ? 1f : 0f;
      if (target == 0f && !softOut) {
        tgx101GlowShown = 0f;
      } else if (tgx101GlowShown != target) {
        long dt = tgx101GlowShownAt != 0 ? Math.min(100, now - tgx101GlowShownAt) : 16;
        float step = dt / (float) TGX101_GLOW_FADE;
        tgx101GlowShown = target > tgx101GlowShown ? Math.min(target, tgx101GlowShown + step) : Math.max(target, tgx101GlowShown - step);
      }
      tgx101GlowShownAt = tgx101GlowShown != target ? now : 0;
      boolean animating = tgx101GlowShown != target;
      if (tgx101GlowShown > 0f && tgx101Edge.hasGlow()) {
        // already soft (Tgx101EdgeGlow.softenField): no GPU blur here, it ran on every video frame
        tgx101Edge.draw(c, getWidth(), getHeight(), (int) (255 * tgx101GlowShown));
      }
      if (animating) postInvalidateOnAnimation();
      super.dispatchDraw(c);
    }

    // The mirror (kept as a choice, user 2026-11-13 «не удаляй код нашего зеркала… оставить два на выбор»): the video's own
    // layer drawn a second time, mirrored at its edges, into the bars — live every frame, the GPU reuses the layer; blurred
    // in a layer of its own on Android 12+, under the video
    private Object tgx101MirrorNode;

    private void tgx101DrawMirror (Canvas c, View v) {
      if (Build.VERSION.SDK_INT >= 31 && c.isHardwareAccelerated()) {
        if (tgx101MirrorNode == null) tgx101MirrorNode = Tgx101Blur.create(Screen.dp(22f));
        android.graphics.Canvas rc = Tgx101Blur.begin(tgx101MirrorNode, getWidth(), getHeight());
        tgx101DrawBars(rc, v);
        Tgx101Blur.end(tgx101MirrorNode, c);
        super.dispatchDraw(c);
        return;
      }
      super.dispatchDraw(c);
      tgx101DrawBars(c, v);
    }

    private void tgx101DrawBars (Canvas c, View v) {
      int w = getWidth(), h = getHeight();
      float l = v.getLeft(), t = v.getTop(), r = v.getRight(), b = v.getBottom();
      float edge = Screen.dp(1f);
      tgx101Dim.setColor(0x73000000); // 45 %
      long time = getDrawingTime();
      if (l > edge) tgx101DrawMirrored(c, v, time, 0, 0, l, h, -1f, 1f, l, 0);
      if (r < w - edge) tgx101DrawMirrored(c, v, time, r, 0, w, h, -1f, 1f, r, 0);
      if (t > edge) tgx101DrawMirrored(c, v, time, 0, 0, w, t, 1f, -1f, 0, t);
      if (b < h - edge) tgx101DrawMirrored(c, v, time, 0, b, w, h, 1f, -1f, 0, b);
    }

    private void tgx101DrawMirrored (Canvas c, View v, long time, float l, float t, float r, float b, float sx, float sy, float px, float py) {
      c.save();
      c.clipRect(l, t, r, b);
      c.save();
      c.scale(sx, sy, px, py);
      drawChild(c, v, time);
      c.restore();
      c.drawRect(l, t, r, b, tgx101Dim);
      c.restore();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      setMeasuredDimension(widthMeasureSpec, heightMeasureSpec);

      final int childCount = getChildCount();

      final int availWidth = fullWidth - paddingHorizontal * 2;
      final int availHeight = fullHeight - offsetTop - offsetBottom;
      int imageWidth, imageHeight;
      int imageWidthOriginal, imageHeightOriginal;
      if (media != null) {
        imageWidthOriginal = media.getWidth(false);
        imageHeightOriginal = media.getHeight(false);

        imageWidth = imageWidthOriginal;
        imageHeight = imageHeightOriginal;
        CropState cropState = media.getCropState();
        if (cropState != null) {
          if (U.isRotated(cropState.getRotateBy())) {
            int temp = imageWidth;
            imageWidth = imageHeight;
            imageHeight = temp;
          }
          if (!cropState.isRegionEmpty()) {
            imageWidth *= cropState.getRegionWidth();
            imageHeight *= cropState.getRegionHeight();
          }
        }
      } else {
        imageWidth = imageHeight = 0;
        imageWidthOriginal = imageHeightOriginal = 0;
      }
      if (imageWidth == 0 || imageHeight == 0) {
        imageWidth = availWidth;
        imageHeight = availHeight;
        imageWidthOriginal = availWidth;
        imageHeightOriginal = availHeight;
      } else {
        float ratio;

        ratio = Math.min(
          (float) availWidth / (float) imageWidth,
          (float) availHeight / (float) imageHeight
        );
        imageWidth *= ratio;
        imageHeight *= ratio;

        ratio = Math.min(
          (float) availWidth / (float) imageWidthOriginal,
          (float) availHeight / (float) imageHeightOriginal
        );
        imageWidthOriginal *= ratio;
        imageHeightOriginal *= ratio;
      }

      for (int i = 0; i < childCount; i++) {
        View view = getChildAt(i);
        LayoutParams params = view.getLayoutParams();
        Log.i("videoCell #%d: %dx%d, original: %dx%d, crop: %s, rotated: %s", i + 1,
          imageWidth, imageHeight,
          imageWidthOriginal, imageHeightOriginal,
          media != null ? media.getCropState() : null,
          media != null ? media.isVideoRenderRotated(false) : null
        );
        if (params != null && params.width == LayoutParams.WRAP_CONTENT && params.height == LayoutParams.WRAP_CONTENT) {
          if (view instanceof CroppedLayout) {
            ((CroppedLayout) view).onPreMeasure(
              getMeasuredWidth(),
              getMeasuredHeight(),
              imageWidth, imageHeight,
              imageWidthOriginal, imageHeightOriginal
            );
          }
          view.measure(
            MeasureSpec.makeMeasureSpec(imageWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(imageHeight, MeasureSpec.EXACTLY)
          );
        } else {
          measureChild(view, widthMeasureSpec, heightMeasureSpec);
        }
      }
    }

    @Override
    protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
      final int childCount = getChildCount();

      final int parentWidth = getMeasuredWidth();
      final int parentHeight = getMeasuredHeight();

      final int availWidth = fullWidth - paddingHorizontal * 2;
      final int availHeight = fullHeight - offsetTop - offsetBottom;
      final int centerX = paddingHorizontal + availWidth / 2;
      final int centerY = offsetTop + availHeight / 2;

      for (int i = 0; i < childCount; i++) {
        View view = getChildAt(i);
        int imageWidth = view.getMeasuredWidth();
        int imageHeight = view.getMeasuredHeight();
        int exactLeft = centerX - imageWidth / 2;
        int exactRight = centerX + imageWidth / 2;
        int exactTop = centerY - imageHeight / 2;
        int exactBottom = centerY + imageHeight / 2;
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.width == LayoutParams.WRAP_CONTENT && params.height == LayoutParams.WRAP_CONTENT && !forceTouchMode) {
          view.layout(exactLeft, exactTop, exactRight, exactBottom);
        } else {
          view.layout(0, 0, parentWidth, parentHeight);
        }
      }

      if (scheduledAnimation) {
        scheduledAnimation = false;
        rotationAnimator.animateTo(0f);
      }
    }
  }

  private boolean destroyed;

  public void destroy () {
    setMedia(null);
    setSubsamplingModeEnabled(false);
    recycle(subsamplingImageView);
    clearImage();
    bufferingProgressView.performDestroy();
    imageReceiver.destroy();
    gifReceiver.destroy();
    imagePreviewReceiver.destroy();
    miniThumbnail.destroy();
    avatarReceiver.destroy();
    if (playerView != null) {
      playerView.destroy();
    }
    destroyed = true;
  }

  public void checkCrop () {
    if (media != null && media.isVideo()) {
      if (playerView != null) {
        playerView.checkCrop();
      }
      requestLayout();
      invalidate();
    }
  }

  public void checkTrim (boolean invalidateFrame) {
    if (playerView != null && playerView.checkTrim()) {
      timeNow = timeTotal = -1;
    }
    if (invalidateFrame) {
      invalidateVideoFrame();
    }
  }

  public void invalidateVideoFrame () {
    if (media != null && media.isVideo() && !media.isGifType()) {
      final MediaItem mediaItem = media;
      ImageFile file = mediaItem.getTargetImageFile(true);
      ImageLoader.instance().loadFile(file, (success, result) -> UI.post(() -> {
        if (media == mediaItem) {
          imagePreviewReceiver.requestFile(media.getPreviewImageFile());
          requestImage(media, file);
        }
      }));
    }
  }

  public void onCellActivityResume () {
    if (playerView != null) {
      playerView.attach();
    }
  }

  public void onCellActivityPause () {
    if (playerView != null) {
      playerView.detach();
    }
  }

  // Thumb animation stuff

  private MediaViewThumbLocation thumb;

  public void setTargetLocation (MediaViewThumbLocation thumb) {
    this.thumb = thumb;
  }

  private FactorAnimator targetAnimator;

  // (user 2026-12-22 «меняй все, чтобы добиться эталонного открытия», vivo, recorded next to the reference: 0.19 s from the
  // touch to the first move here, about half of that there): the viewer waited for the whole photo to be decoded, 134 ms at most. The
  // post's own picture is in memory already — the photo takes off with it at once, the whole one steps in once it has landed
  private @Nullable ImageFile tgx101StandIn;

  private boolean tgx101TakeStandIn () {
    ImageFile shown = thumb != null ? thumb.tgx101ShownFile : null;
    if (shown == null || shown.getClass() != ImageFile.class || media == null || media.isVideo() || media.isGif() || media.isAvatar() || receiver != imageReceiver) return false;
    ImageFile file = new ImageFile(shown.tdlib(), shown.getFile());
    file.setScaleType(ImageFile.FIT_CENTER);
    file.setSize(shown.getSize());
    file.setNoBlur();
    if (shown.isWebp()) file.setWebp();
    if (!file.toString().equals(shown.toString())) return false; // another picture in the cache
    android.graphics.Bitmap bitmap = org.thunderdog.challegram.loader.ImageCache.instance().getBitmap(file);
    if (bitmap == null || bitmap.isRecycled()) return false;
    imagePreviewReceiver.requestFile(file);
    if (!imagePreviewReceiver.isLoaded()) return false;
    tgx101StandIn = file;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: takes off with the post's picture " + bitmap.getWidth() + "×" + bitmap.getHeight());
    return true;
  }

  private boolean tgx101StandInDrawn () {
    return tgx101StandIn != null && revealFactor < 1f && !disappearing && preview == imagePreviewReceiver && imagePreviewReceiver.isLoaded();
  }

  public void setTargetAnimator (FactorAnimator animator) {
    if (!receiver.needPlaceholder() || tgx101StartFrame != null || tgx101TakeStandIn()) {
      targetAnimator = null;
      animator.animateTo(1f);
    } else {
      targetAnimator = animator;
      UI.post(this, 134l);
    }
  }

  @Override
  public void run () {
    if (targetAnimator != null) {
      targetAnimator.animateTo(1f);
      targetAnimator = null;
    }
  }

  private float revealFactor = 1f;

  public void setRevealFactor (float revealFactor) {
    if (this.revealFactor != revealFactor) {
      this.revealFactor = revealFactor;
      if (media != null) {
        float alpha = MathUtils.clamp(revealFactor);
        if ((media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && media.isVideo() && media.isRemoteVideo()) {
          if (disappearing && tgx101Frame != null) {
            // (user video 2026-11-01 13:55 «кнопка плей летит за видео»): the frame flies back without the play button —
            // it shows up only when the picture has landed in the chat
            media.setComponentsAlpha(alpha <= .02f ? 1f : 0f);
          } else if (disappearing) {
            float diff = 1f - fromComponentsAlpha;
            media.setComponentsAlpha(fromComponentsAlpha + diff * (1f - alpha));
          } else {
            media.setComponentsAlpha(1f - alpha);
          }
        } else {
          media.setComponentsAlpha(alpha);
        }
      }
      layoutReceivers();
      if (disappearing && media != null && MediaItem.isGalleryType(media.getType())) {
        receiver.setAlpha(Math.max(0f, Math.min(1f, revealFactor)));
      }
      invalidateImage();
    }
  }

  @Override
  public void performDestroy () {
    destroy();
  }

  public void setDisableAnimations (boolean disable) {
    receiver.setAnimationDisabled(disable);
    preview.setAnimationDisabled(disable);
    miniThumbnail.setAnimationDisabled(disable);
  }

  private boolean disappearing;
  private float fromComponentsAlpha;

  public boolean isPlaying () {
    return isPlaying;
  }

  // TGx101 (user video 2026-11-01 13:43, «смотри, как видео уходит»): closing a video watched past its start flew back
  // as its first frame (the cover) — the picture jumped. The frame on screen at that moment flies back instead
  private @Nullable android.graphics.Bitmap tgx101Frame;

  // (user video 2026-11-10 11:18 «обложка мелькает в начале»): a video opened from where it plays by itself in the feed
  // showed the post's cover (a different picture) until the player's first frame; the feed's frame stands in instead
  private @Nullable android.graphics.Bitmap tgx101StartFrame;
  private boolean tgx101FadeToCover;

  /** fitted the way the receiver fits its picture (FIT_CENTER), so it stands exactly where the cover would */
  private void tgx101DrawFitted (android.graphics.Canvas c, android.graphics.Bitmap frame) {
    tgx101DrawFitted(c, frame, 1f);
  }

  private void tgx101DrawFitted (android.graphics.Canvas c, android.graphics.Bitmap frame, float alpha) {
    // (user video 2026-11-01 21:18 «ужас убирания видео свайпом»): stretched over the receiver's whole bounds — the
    // full-screen height — the clip into the post cut a blown-up face out of it
    android.graphics.Rect dst = Paints.getRect();
    float boxW = receiver.getWidth(), boxH = receiver.getHeight();
    float fit = Math.min(boxW / frame.getWidth(), boxH / frame.getHeight());
    float frameW = frame.getWidth() * fit, frameH = frame.getHeight() * fit;
    dst.set(Math.round(receiver.centerX() - frameW / 2f), Math.round(receiver.centerY() - frameH / 2f), Math.round(receiver.centerX() + frameW / 2f), Math.round(receiver.centerY() + frameH / 2f));
    android.graphics.Paint paint = Paints.getBitmapPaint();
    int was = paint.getAlpha();
    // (user 2026-12-25 «первый раз при сворачивании подскакивает первый кадр»): the frame took the cover's own alpha, and
    // that is 0 while the cover isn't loaded — a video opened for the first time flew back unseen, its preview showing
    // instead. Only a device's gallery fades the picture itself on closing (setRevealFactor)
    boolean fades = disappearing && media != null && MediaItem.isGalleryType(media.getType());
    float pictureAlpha = fades ? receiver.getAlpha() * receiver.getPaintAlpha() : 1f;
    paint.setAlpha(Math.round(255 * MathUtils.clamp(pictureAlpha * alpha)));
    c.drawBitmap(frame, null, dst, paint);
    paint.setAlpha(was);
  }

  private boolean tgx101Veil, tgx101VeilFading, tgx101VeilOnClose;
  private int tgx101LoggedState = -1;

  private static int tgx101VeilColor () {
    // (user 2026-12-14 «покрасить в черный… как-то более выглядит нормально»): the viewer's own black — the video comes out
    // of the dark, in both themes
    return 0xff000000;
  }

  /** the veil in the video's own shape, where its picture will be */
  private void tgx101DrawVeil (android.graphics.Canvas c) {
    float boxW = receiver.getWidth(), boxH = receiver.getHeight();
    int vw = media != null ? media.getWidth() : 0, vh = media != null ? media.getHeight() : 0;
    float w = boxW, h = boxH;
    if (vw > 0 && vh > 0) {
      float fit = Math.min(boxW / vw, boxH / vh);
      w = vw * fit;
      h = vh * fit;
    }
    int color = tgx101VeilColor();
    float a = receiver.getAlpha() * receiver.getPaintAlpha();
    if (a < 1f) color = me.vkryl.core.ColorUtils.alphaColor(Math.max(0f, a), color);
    c.drawRect(receiver.centerX() - w / 2f, receiver.centerY() - h / 2f, receiver.centerX() + w / 2f, receiver.centerY() + h / 2f, Paints.fillingPaint(color));
  }

  /** the player's picture comes out of the veil: 180 ms, then the veil is gone */
  private void tgx101FadeInOverVeil () {
    View target = playerView != null ? playerView.getTargetView() : null;
    if (target == null) {
      tgx101Veil = false;
      return;
    }
    tgx101VeilFading = true;
    target.animate().cancel();
    target.setAlpha(0f);
    boolean overFrame = !tgx101Veil;
    target.animate().alpha(1f).setDuration(overFrame ? 120 : 180).setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(() -> {
      tgx101VeilFading = false;
      tgx101Veil = false;
      if (hideStaticView && videoReady) tgx101StartFrame = null;
      invalidateImageComponents();
    }).start();
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: the video fades in over " + (overFrame ? (tgx101StartFrame != null ? "the handed frame" : "the cover") : "the veil"));
  }

  /** the frame on screen now (the player's, or the one standing in for it), for the place the viewer closes into */
  public @Nullable android.graphics.Bitmap tgx101FrameNow () {
    if (tgx101Frame != null && !tgx101Frame.isRecycled()) return tgx101Frame;
    if (hideStaticView && videoReady && playerView != null) return playerView.tgx101CurrentFrame();
    return tgx101StartFrame;
  }

  public void setDisappearing (boolean disappearing) {
    this.disappearing = disappearing;
    if (!disappearing) {
      tgx101Frame = null;
      tgx101FadeToCover = false;
    }
    if (disappearing && hideStaticView && videoReady && playerView != null && media != null && media.isVideo()) {
      tgx101Frame = playerView.tgx101CurrentFrame();
    }
    if (disappearing && media != null && media.isVideo() && (tgx101Frame == null || tgx101Frame.isRecycled()) && tgx101StartFrame != null && !tgx101StartFrame.isRecycled()) {
      // (user video 2026-12-13 15:29 «если видео не прогружено полностью, то ещё и когда сворачиваешь мелькает»): a streamed
      // video closed before the player's frame could be taken — the frame it opened on was handed back to the post, but the
      // flight itself drew only the cover (another picture). The flight draws the same frame it hands back
      tgx101Frame = tgx101StartFrame;
    }
    // (user 2026-12-14 «если удаляешь из кэша — и закрытие, и раскрытие с заглушками»): a streamed video with no frame to
    // take flies back as the plain veil, not as the post's cover
    tgx101VeilOnClose = disappearing && media != null && media.isVideo() && !media.isGifType() && (tgx101Frame == null || tgx101Frame.isRecycled()) && !media.isLoaded();
    if (disappearing && media != null && media.isVideo()) {
      // (user video 2026-11-10 11:18 «обложка мелькает в конце»): the post the video lands in keeps this frame until its
      // own video plays again, instead of showing its cover in between
      android.graphics.Bitmap back = tgx101Frame != null ? tgx101Frame : tgx101StartFrame;
      // a post that shows its cover (its video doesn't play by itself): the frame melts into the cover on the way
      tgx101FadeToCover = back != null && !Tgx101VideoResume.playsInline(media.getFileId());
      if (back != null && !tgx101FadeToCover) Tgx101VideoResume.backFrame(media.getFileId(), back);
      org.thunderdog.challegram.Tgx101Diag.mark("viewer close: " + (tgx101FadeToCover ? "its post shows the cover — the frame melts into it on the way, " : "") + (back != null ? "hands its frame " + back.getWidth() + "x" + back.getHeight() + " back" : "no frame to hand back (ready " + videoReady + ", hidden static " + hideStaticView + ")"));
    }
    if (disappearing) {
      if (isPlaying && media != null) {
        media.setComponentsAlpha(0f);
      }
      fromComponentsAlpha = media != null ? media.getComponentsAlpha() : 0f;
      setHideStaticView(false, true);
    }
  }

  // Animator utils

  private float imageAlpha = 1f;

  public void setFactor (float factor) {
    if (this.factor != factor) {
      this.factor = factor;

      float alpha = factor < 0f ? 1f + factor : 1f;
      if (this.imageAlpha != alpha) {
        this.imageAlpha = alpha;
        this.overlayView.setBackgroundAlpha(alpha == 0f ? 0f : 1f - alpha);
        invalidateImageComponents();
      }

      if (factor < 0f) {
        float scale = 1f + (SCALE_FACTOR * factor);
        setScaleX(scale);
        setScaleY(scale);
        setTranslationX(0f);
      } else if (factor > 0f) {
        setScaleX(1f);
        setScaleY(1f);
        setTranslationX((int) ((float) fullWidth * factor * (Lang.rtl() ? 1f : -1f)));
      } else {
        setScaleX(1f);
        setScaleY(1f);
        setTranslationX(0f);
      }

      checkVisibility();
    }
  }

  private void checkVisibility () {
    int visibility = Math.abs(factor) == 1f ? View.INVISIBLE : View.VISIBLE;
    if (getVisibility() != visibility) {
      setVisibility(visibility);
      /*if (playerView != null && media.isLoaded() && media.isVideo()) {
        // playerView.setVideo(visibility == View.VISIBLE ? media : null);
      }*/
    }
  }

  public float getFactor () {
    return factor;
  }

  // Other

  private int offsetLeft, offsetTop, offsetRight, offsetBottom, paddingHorizontal;
  private int fullWidth, fullHeight;

  public void layoutCell (int paddingHorizontal, int offsetLeft, int offsetTop, int offsetRight, int offsetBottom, int width, int height) {
    this.fullWidth = width;
    this.fullHeight = height;

    this.paddingHorizontal = paddingHorizontal;
    this.offsetLeft = offsetLeft;
    this.offsetTop = offsetTop;
    this.offsetRight = offsetRight;
    this.offsetBottom = offsetBottom;

    layoutReceivers();
  }

  public void setOffsets (int paddingHorizontal, int offsetLeft, int offsetTop, int offsetRight, int offsetBottom) {
    if (this.paddingHorizontal != paddingHorizontal || this.offsetLeft != offsetLeft || this.offsetTop != offsetTop || this.offsetRight != offsetRight || this.offsetBottom != offsetBottom) {
      this.paddingHorizontal = paddingHorizontal;
      this.offsetLeft = offsetLeft;
      this.offsetTop = offsetTop;
      this.offsetRight = offsetRight;
      this.offsetBottom = offsetBottom;

      layoutReceivers();
      invalidateImage();
      // FIXME: bug inside SubsamplingImageView.java:1435-1436
      // subsamplingImageView.setPadding(0, 0, 0, offsetBottom);

      if (media != null) {
        if (media.isVideo() && hideStaticView && playerView != null) {
          playerView.requestLayout();
        }
      }
    }
  }

  private int clipVertical, clipHorizontal;

  private void layoutReceivers () {
    layoutReceivers(false);
  }

  private void setImageRadius (int radius, float revealFactor) {
    if (receiver instanceof ImageReceiver) {
      ((ImageReceiver) receiver).setRadius(radius);
    }
    if (preview instanceof ImageReceiver) {
      ((ImageReceiver) preview).setRadius(radius);
    }
    miniThumbnail.setRadius(radius);
    if (radius == 0) {
      avatarReceiver.forceFullScreen(true, 1f);
    } else {
      avatarReceiver.forceFullScreen(revealFactor != 0f, MathUtils.clamp(revealFactor));
    }
  }

  private void layoutReceivers (boolean forceLayout) {
    if (forceTouchMode && media != null) {
      int photoWidth = media.getWidth();
      int photoHeight = media.getHeight();

      final int maxWidth = getMeasuredWidth();
      final int maxHeight = getMeasuredHeight();

      final float ratio = Math.min((float) maxWidth / (float) photoWidth, (float) maxHeight / (float) photoHeight);

      photoWidth *= ratio;
      photoHeight *= ratio;

      int left = maxWidth / 2 - photoWidth / 2;
      int right = left + photoWidth;
      int top = maxHeight / 2 - photoHeight / 2;
      int bottom = top + photoHeight;

      if (!preview.setBounds(left, top, right, bottom) && forceLayout) {
        preview.forceBoundsLayout();
      }
      if (!miniThumbnail.setBounds(left, top, right, bottom) && forceLayout) {
        miniThumbnail.forceBoundsLayout();
      }
      if (!receiver.setBounds(left, top, right, bottom) && forceLayout) {
        receiver.forceBoundsLayout();
      }

      setPivotX((left + right) / 2f);
      setPivotY((top + bottom) / 2f);

      return;
    }

    if (thumb == null || revealFactor == 1f || media == null) {
      if (!receiver.setBounds(paddingHorizontal, offsetTop, fullWidth - paddingHorizontal, fullHeight - offsetBottom) && forceLayout) {
        receiver.forceBoundsLayout();
      }
      if (!preview.setBounds(paddingHorizontal, offsetTop, fullWidth - paddingHorizontal, fullHeight - offsetBottom) && forceLayout) {
        preview.forceBoundsLayout();
      }
      if (!miniThumbnail.setBounds(paddingHorizontal, offsetTop, fullWidth - paddingHorizontal, fullHeight - offsetBottom) && forceLayout) {
        miniThumbnail.forceBoundsLayout();
      }

      setPivotX(receiver.centerX());
      setPivotY(receiver.centerY());

      setImageRadius(0, 1.0f);

      subsamplingImageView.setScaleX(1f);
      subsamplingImageView.setScaleY(1f);
      subsamplingImageView.setTranslationX(0f);
      subsamplingImageView.setTranslationY(0f);
      subsamplingImageView.resetClipping();
    } else {
      int fromLeft = thumb.left; // + 1;
      int fromTop = thumb.top; // + 1;
      int fromRight = thumb.right;
      int fromBottom = thumb.bottom;

      int imageWidth, imageHeight;

      if ((media.isVideo() && media.isFinallyRotated()) /*|| (!media.isVideo() && Utils.isRotated(media.getCropRotateBy()))*/) {
        imageWidth = media.getHeight();
        imageHeight = media.getWidth();
      } else {
        imageWidth = media.getWidth();
        imageHeight = media.getHeight();
      }

      clipHorizontal = clipVertical = 0;

      int fromWidth = fromRight - fromLeft;
      int fromHeight = fromBottom - fromTop;

      float ratio = Math.max((float) fromWidth / (float) imageWidth, (float) fromHeight / (float) imageHeight);
      // TGx101 (user video 2026-10-27 15:03, log «to 200,1844–1248,2324 … image 1280×480»): the place's height equalled the
      // picture's to the pixel, the scale came out exactly 1 and the crop to the place's shape was skipped — a wide photo
      // landed whole (lower and narrower than its place) and the bubble then drew it cropped: a jump. Always worked out now
      if (imageWidth > 0 && imageHeight > 0) {
        int actualFromWidth = (int) ((float) imageWidth * ratio);
        int actualFromHeight = (int) ((float) imageHeight * ratio);

        int diffWidth = (actualFromWidth - fromWidth) / 2;
        int diffHeight = (actualFromHeight - fromHeight) / 2;

        clipHorizontal = (int) ((float) diffWidth * MathUtils.clamp(1f - revealFactor));
        clipVertical = (int) ((float) diffHeight * MathUtils.clamp(1f - revealFactor));
      }

      int left, top, right, bottom;

      if (revealFactor >= 0f) {
        left = fromLeft + (int) ((float) (paddingHorizontal - fromLeft) * revealFactor) - clipHorizontal;
        top = fromTop + (int) ((float) (offsetTop - fromTop) * revealFactor) - clipVertical;
        right = fromRight + (int) ((float) (fullWidth - paddingHorizontal - fromRight) * revealFactor) + clipHorizontal;
        bottom = fromBottom + (int) ((float) (fullHeight - offsetBottom - fromBottom) * revealFactor) + clipVertical;
      }/* else if (true) {
        left = fromLeft;
        top = fromTop;
        right = fromRight;
        bottom = fromBottom;
      }*/ else {
        // TODO better

        int centerX = thumb.centerX();
        int centerY = thumb.centerY();

        int width = (fromRight - fromLeft) + (int) ((float) (fromRight - fromLeft) * revealFactor);
        int height = (fromBottom - fromTop) + (int) ((float) (fromBottom - fromTop) * revealFactor);

        left = centerX - width / 2 - clipHorizontal;
        top = centerY - height / 2 - clipVertical;
        right = centerX + width / 2 + clipHorizontal;
        bottom = centerY + height / 2 + clipVertical;
      }

      int radius = imageWidth != imageHeight ? 0 : (int) (thumb.getRadius() * (1f - MathUtils.clamp(revealFactor)));
      setImageRadius(radius, revealFactor);

      if (!receiver.setBounds(left, top, right, bottom) && forceLayout) {
        receiver.forceBoundsLayout();
      }
      if (!preview.setBounds(left, top, right, bottom) && forceLayout) {
        preview.forceBoundsLayout();
      }
      if (!miniThumbnail.setBounds(left, top, right, bottom) && forceLayout) {
        miniThumbnail.forceBoundsLayout();
      }

      float width = right - left;
      float height = bottom - top;
      float centerX = (left + right) / 2f;
      float centerY = (top + bottom) / 2f;

      setPivotX(centerX);
      setPivotY(centerY);

      int targetLeft = paddingHorizontal;
      int targetTop = offsetTop;
      int targetRight = fullWidth - paddingHorizontal;
      int targetBottom = fullHeight - offsetBottom;

      int targetWidth = targetRight - targetLeft;
      int targetHeight = targetBottom - targetTop;

      float targetCenterX = (targetLeft + targetRight) / 2f;
      float targetCenterY = (targetTop + targetBottom) / 2f;

      float scaleX = targetWidth != 0 ? width / targetWidth : 1f;
      float scaleY = targetHeight != 0 ? height / targetHeight : 1f;
      float scale = Math.max(scaleX, scaleY);

      subsamplingImageView.setScaleX(scale);
      subsamplingImageView.setScaleY(scale);

      subsamplingImageView.setTranslationX(centerX - targetCenterX);
      subsamplingImageView.setTranslationY(centerY - targetCenterY);

      float clipHorizontal = Math.max(targetWidth * scale - width, 0) / 2f / scale;
      float clipVertical = Math.max(targetHeight * scale - height, 0) / 2f / scale;

      final float clipFactor = MathUtils.clamp(1f - revealFactor);
      // TGx101 (user's recording 2026-10-12 01:27, «превью уходит как-то сдвоено»): the overflow this.clipVertical /
      // clipHorizontal already shrinks with the reveal — scaling it by the factor again cut off only (1-f)² of it, so
      // halfway the photo stuck out of its frame by a quarter of the overflow and snapped into the thumbnail at the end
      float clipTop = thumb.clipTop * clipFactor + this.clipVertical;
      float clipBottom = thumb.clipBottom * clipFactor + this.clipVertical;
      float clipLeft = thumb.clipLeft * clipFactor + this.clipHorizontal;
      float clipRight = thumb.clipRight * clipFactor + this.clipHorizontal;

      subsamplingImageView.setClipping(
        targetWidth, targetHeight,
        clipHorizontal + clipLeft / scale,
        clipVertical + clipTop / scale,
        clipHorizontal + clipRight / scale,
        clipVertical + clipBottom / scale,
        Math.max(radius, thumb.topLeftRadius * clipFactor) / scale,
        Math.max(radius, thumb.topRightRadius * clipFactor) / scale,
        Math.max(radius, thumb.bottomRightRadius * clipFactor) / scale,
        Math.max(radius, thumb.bottomLeftRadius * clipFactor) / scale
      );
    }
  }

  public Receiver getReceiver () {
    return receiver;
  }

  public ImageReceiver getImageReceiver () {
    return receiver == imageReceiver ? imageReceiver : null;
  }

  private static final long DELAY_MIN = 60;
  private static final long DELAY_MAX = 30;
  private static final long DELAY_START = 0;

  private void downloadMedia () {
    if (media == null) {
      return;
    }
    FileProgressComponent fileProgress = media.getFileProgress();
    if (fileProgress != null) {
      fileProgress.setIgnoreAnimations(true);
    }
    media.attachToView(buttonView);
    media.download(!media.isVideo() || forceTouchMode);
    if (fileProgress != null) {
      fileProgress.setIgnoreAnimations(false);
    }
  }

  private CancellationSignal subsamplingLoadSignal;

  private ImageFile requestedImage;

  private void clearImage () {
    requestImage(null, null);
  }

  private void requestImage (MediaItem item, ImageFile imageFile) {
    if (this.requestedImage == imageFile) {
      return;
    }
    this.requestedImage = imageFile;
    if (this.subsamplingLoadSignal != null) {
      this.subsamplingLoadSignal.cancel();
      this.subsamplingLoadSignal = null;
    }
    if (imageFile == null || (item != null && item.isVideo())) {
      imageReceiver.requestFile(imageFile);
      recycle(subsamplingImageView);
      return;
    }
    boolean clearReceiver = true;
    if (imageFile instanceof ImageFileLocal) {
      setSubsamplingModeEnabled(true);
      subsamplingImageView.setTileBackgroundColor(item != null && item.mayBeTransparent() ? Color.WHITE : Color.TRANSPARENT);
      subsamplingImageView.setImage(ImageSource.uri(Uri.fromFile(new File(imageFile.getFilePath()))));
    } else if (imageFile instanceof ImageFileRemote || imageFile.isRemote()) {
      CancellationSignal signal = new CancellationSignal();
      this.subsamplingLoadSignal = signal;
      subsamplingImageView.setTileBackgroundColor(item != null && item.mayBeTransparent() ? Color.WHITE : Color.TRANSPARENT);
      setSubsamplingModeEnabled(true);
      Client.ResultHandler fileHandler = remoteFileObject -> {
        if (remoteFileObject.getConstructor() == TdApi.File.CONSTRUCTOR) {
          TdApi.File tdlibFile = (TdApi.File) remoteFileObject;
          imageFile.tdlib().client().send(new TdApi.DownloadFile(tdlibFile.id, TdlibFilesManager.PRIORITY_IMAGE, 0, 0, true), result -> {
            if (result.getConstructor() == TdApi.File.CONSTRUCTOR) {
              TdApi.File downloadedFile = (TdApi.File) result;
              Td.copyTo(downloadedFile, tdlibFile);
              if (TD.isFileLoaded(downloadedFile)) {
                imageFile.tdlib().runOnUiThread(() -> {
                  if (!signal.isCanceled()) {
                    subsamplingImageView.setImage(ImageSource.uri(Uri.fromFile(new File(downloadedFile.local.path))));
                  }
                });
              }
            }
          });
        }
      };
      if (imageFile instanceof ImageFileRemote) {
        ((ImageFileRemote) imageFile).extractFile(fileHandler);
      } else {
        fileHandler.onResult(imageFile.getFile());
      }
    } else {
      recycle(subsamplingImageView);
      imageReceiver.requestFile(imageFile);
      clearReceiver = false;
    }
    if (clearReceiver) {
      imageReceiver.clear();
    }
  }

  public void loadMedia (boolean delayed, float strength) {
    boolean isAutoplay = media != null && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && media.isAutoplay();
    if (isAutoplay)
      strength = 0f;
    if (delayed && strength < 1.0f) {
      if (preview != gifReceiver) {
        gifReceiver.requestFile(null);
      }
      clearImage();
      avatarReceiver.clear();

      delayedLoad = new CancellableRunnable() {
        @Override
        public void act () {
          if (delayedLoad == this && media != null) {
            loadMedia(false, 1f);
            downloadMedia();
            animatePreviewOverlay();
          }
        }
      };
      long delay = media != null && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) ? media.isAutoplay() ? 150 : DELAY_MIN : DELAY_MAX;
      postDelayed(delayedLoad, DELAY_START + (long) ((int) (delay - DELAY_START) * (1f - strength)));

      return;
    } else if (delayed) {
      downloadMedia();
      forcePreviewOverlay(0f);
    }
    if (media != null && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE)) {
      if (media.isGif()) {
        gifReceiver.requestFile(media.getTargetGifFile());
        clearImage();
        avatarReceiver.clear();
      } else if (media.isVideo() && media.isGifType() && revealFactor == 1f && !disappearing && getParent() instanceof MediaView && ((MediaView) getParent()).isOpen()) {
        clearImage();
        avatarReceiver.clear();
        setHideStaticView(true, false);
      } else if (media.isAvatar()) {
        clearImage();
        gifReceiver.clear();
        media.requestAvatar(avatarReceiver, true);
      } else {
        avatarReceiver.clear();
        if (preview != gifReceiver) {
          gifReceiver.clear();
        }
        ImageFile imageFile = media.getTargetImageFile(true);
        requestImage(media, imageFile);
      }
      invalidateImage();
    } else {
      if (preview != gifReceiver) {
        gifReceiver.requestFile(null);
      }
      clearImage();
      avatarReceiver.clear();
    }
  }

  public void setMedia (@Nullable MediaItem media) {
    if (videoParentView != null) videoParentView.tgx101ResetGlow(); // another video: never the last one's glow
    setMedia(media, false, 0, 1f);
  }

  private static final int ANIMATOR_OVERLAY = 1;
  private FactorAnimator overlayAnimator;
  private float previewOverlayFactor;
  private CancellableRunnable delayedLoad;

  private void animatePreviewOverlay () {
    if (overlayAnimator == null) {
      overlayAnimator = new FactorAnimator(ANIMATOR_OVERLAY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l, this.previewOverlayFactor);
    }
    if (media == null || (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE)) {
      forcePreviewOverlay(0f);
    } else {
      overlayAnimator.animateTo(0f);
    }
  }

  private void setPreviewOverlayFactor (float factor) {
    if (this.previewOverlayFactor != factor) {
      this.previewOverlayFactor = factor;
      buttonView.setAlpha(1f - factor);
      buttonView.invalidate();
    }
  }

  private void cancelDelayedLoad () {
    forcePreviewOverlay(0f);
    if (delayedLoad != null) {
      delayedLoad.cancel();
      delayedLoad = null;
    }
  }

  private boolean needLock () {
    return media != null && media.isVideo() && media.isGifType();
  }

  private boolean mLocked;
  private void checkLock () {
    boolean needLock = needLock();
    if (this.mLocked != needLock) {
      this.mLocked = needLock;
      if (needLock && media != null && media.getTargetGifFile() != null && !(getParent() instanceof MediaView)) {
        GifActor.restartGif(media.getTargetGifFile());
      }
      GifActor.addFreezeReason(needLock ? 1 : -1);
    }
  }

  private Runnable videoLocker = this::checkLock;

  private void forcePreviewOverlay (float factor) {
    if (overlayAnimator != null) {
      overlayAnimator.forceFactor(factor);
    }
    setPreviewOverlayFactor(factor);
  }

  @Nullable
  public MediaItem getMedia () {
    return media;
  }

  public void setMedia (@Nullable MediaItem media, boolean delayed, int thumbSize, float strength) {
    if (this.media == media) {
      return;
    }

    if (this.media != null) {
      cancelDelayedLoad();
      this.media.detachFromView(buttonView);
      this.media.detachFromView(imageView);
      if ((forceTouchMode && Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE && this.media.isVideo()) || (delayed && !this.media.isLoaded() && !this.media.isVideo())) {
        this.media.pauseAbandonedDownload();
      }
    }

    // the viewer swaps the opened item for its own copy of the same message (it may pick another quality — another file)
    // as it loads the chat's media around it: the frame standing in for the player stays with that message
    MediaItem tgx101Was = this.media;
    android.graphics.Bitmap tgx101Kept = tgx101Was != null && media != null && !videoReady && tgx101StartFrame != null &&
      tgx101Was.getSourceChatId() == media.getSourceChatId() && tgx101Was.getSourceMessageId() == media.getSourceMessageId() && media.getSourceMessageId() != 0 ? tgx101StartFrame : null;
    if (tgx101Was == null || media == null || tgx101Was.getSourceChatId() != media.getSourceChatId() || tgx101Was.getSourceMessageId() != media.getSourceMessageId() || media.getSourceMessageId() == 0) tgx101StandIn = null;
    this.media = media;
    tgx101Closing = false;
    boolean tgx101Had = tgx101StartFrame != null;
    tgx101LoggedState = -1;
    tgx101StartFrame = media != null && media.isVideo() ? Tgx101VideoResume.takeStartFrame(media) : null;
    if (tgx101StartFrame == null && tgx101Kept != null && media.isVideo()) {
      tgx101StartFrame = tgx101Kept;
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: the copy of the message keeps the handed frame");
    }
    // (user 2026-12-14 «там всё бесшовно… если не можешь — сделай заглушку, и из неё видео аккуратно всплывало»): a video
    // resumed in the middle with no frame handed over would show the post's cover — another picture — until the player
    // draws. It opens on a plain veil in the theme's grey instead, and the video fades in over it
    tgx101Veil = media != null && media.isVideo() && !media.isGifType() && tgx101StartFrame == null && (Tgx101VideoResume.resumeAt(media) > 0 || !media.isLoaded());
    tgx101VeilFading = false;
    if (tgx101Veil) org.thunderdog.challegram.Tgx101Diag.mark("viewer: no frame to open on — a plain veil until the player's own");
    if (tgx101Had && tgx101StartFrame == null) org.thunderdog.challegram.Tgx101Diag.mark("viewer: the handed frame is dropped — another item set (" + (media == null ? "none" : media.isVideo() ? "video, same message " + (tgx101Was != null && media.getSourceMessageId() == tgx101Was.getSourceMessageId()) + ", ready " + videoReady : "not a video") + ", cell " + Integer.toHexString(System.identityHashCode(this)) + ")");
    if (tgx101StartFrame != null) org.thunderdog.challegram.Tgx101Diag.mark("viewer: opens on the handed frame " + tgx101StartFrame.getWidth() + "x" + tgx101StartFrame.getHeight() + " until the player's own, cell " + Integer.toHexString(System.identityHashCode(this)));
    // (user's recording 2026-10-30 15:38 «кнопка плэй тупо мешает»): a video the viewer starts by itself showed its ▶ all
    // the opening flight, until the player had begun — it is left out while that start is on its way (1.5 s at most)
    tgx101StartPending = media != null && media.isVideo() && !media.isGifType() && media.isRemoteVideo() && Config.VIDEO_PLAYER_AVAILABLE && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE);
    removeCallbacks(tgx101StartGiveUp);
    if (tgx101StartPending) postDelayed(tgx101StartGiveUp, 1500);
    this.bufferingProgressView.setProgressVisibleInstant(false);

    boolean needLock = needLock();
    if (needLock) {
      UI.cancel(videoLocker);
      checkLock();
    } else {
      UI.post(videoLocker, 350);
    }

    this.detector.reset();
    resetVideoState();
    zoomComponents();
    checkPostRotation(false);

    setSubsamplingModeEnabled(false);
    if (media == null) {
      imagePreviewReceiver.requestFile(null);
      miniThumbnail.requestFile(null);
      gifReceiver.requestFile(null);
      clearImage();
      avatarReceiver.clear();
    } else {
      miniThumbnail.requestFile(media.getMiniThumbnail());
      if (media.isVideo() && media.isGifType() && media.isLoaded() && !delayed) {
        preview = gifReceiver;
        gifReceiver.requestFile(media.getTargetGifFile());
      } else {
        preview = imagePreviewReceiver;
        if (delayed) {
          ImageFile imageFile = (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && !media.isVideo() ? media.getThumbImageFile(thumbSize, true) : null;
          if (imageFile != null) {
            forcePreviewOverlay(1f);
            imagePreviewReceiver.requestFile(imageFile);
          } else {
            imagePreviewReceiver.requestFile(media.getPreviewImageFile());
          }
        } else if (!enableEarlyLoad) {
          imagePreviewReceiver.requestFile(tgx101StandIn != null ? tgx101StandIn : revealFactor == 0f && media.isGif() ? null : media.getPreviewImageFile());
        }
      }
      receiver = media.isAvatar() ? avatarReceiver : media.isGif() ? gifReceiver : imageReceiver;
      if (!forceTouchMode || media.getPreviewImageFile() == null || media.isAvatar()) {
        loadMedia(delayed, strength);
      }
      layoutReceivers();
      media.attachToView(imageView, this, this);
      if (!delayed) {
        downloadMedia();
      }
    }
  }

  @Override
  public void onRotationChanged (final ImageFile imageFile, int newDegrees, boolean byUserRequest) {
    UI.post(() -> {
      if (media != null && media.getSourceGalleryFile() == imageFile && playerView != null) {
        layoutVideo(true);
      }
    });
  }

  @Override
  public void onClick (float x, float y) {
    Receiver tReceiver = receiver;

    if (tReceiver instanceof ImageReceiver && !((ImageReceiver) tReceiver).isLoaded()) {
      tReceiver = imagePreviewReceiver;
    }

    if (media != null && media.isVideo() && media.isGifType() && media.isLoaded() && tReceiver instanceof ImageReceiver && gifReceiver != null) {
      tReceiver = gifReceiver;
    }

    // TGx101: on a video a tap anywhere (black bars too) shows / hides the controls
    if (tReceiver.isInsideContent(x, y, media != null ? media.getWidth() : 0, media != null ? media.getHeight() : 0) || isSeekableVideo()) {
      if (canTouch(false)) {
        if (handleVideoTap(x, y)) {
          return;
        }
        ((MediaView) getParent()).onMediaClick(x, y);
      }
    }
  }

  // Video taps (TGx101 player): a single tap anywhere shows / hides the controls; a double tap in the middle third
  // plays / pauses; a double tap on the left / right third seeks by 5 seconds (each further quick tap adds 5 more) —
  // only while the player gestures are off (with them on, seeking is a horizontal swipe)

  private static final long VIDEO_SEEK_STEP_MS = 5000;
  private static final long VIDEO_DOUBLE_TAP_TIMEOUT_MS = 300;

  private long lastVideoTapTime;
  private int lastVideoTapZone = Integer.MIN_VALUE;
  private boolean inVideoSeekSeries;
  private long tgx101TapSeekFrom; // where the series of double-tap seeks began
  private Runnable pendingVideoTap;
  private boolean tgx101FirstTapHid;

  private boolean isSeekableVideo () {
    return media != null && media.isVideo() && !media.isGifType() && Config.VIDEO_PLAYER_AVAILABLE && playerView != null && hideStaticView && timeTotal > 0;
  }

  private boolean handleVideoTap (float x, float y) {
    if (!isSeekableVideo()) {
      return false;
    }
    final boolean gestures = org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerGesture(org.thunderdog.challegram.unsorted.Settings.GESTURE_SEEK); // seeking is a swipe then
    int width = getMeasuredWidth();
    // TGx101 (user 2026-10-04): with the gestures on, a double tap pauses anywhere on the video
    int zone = gestures ? 0 : x < width / 3f ? -1 : x > width * 2f / 3f ? 1 : 0; // thirds (user 2026-10-22: «двойной тап верни как было»)
    long now = android.os.SystemClock.uptimeMillis();
    boolean isQuickRepeat = zone == lastVideoTapZone && now - lastVideoTapTime < VIDEO_DOUBLE_TAP_TIMEOUT_MS * (inVideoSeekSeries ? 2 : 1);
    lastVideoTapTime = now;
    lastVideoTapZone = zone;
    if (pendingVideoTap != null) {
      removeCallbacks(pendingVideoTap);
      pendingVideoTap = null;
    }
    if (isQuickRepeat && zone == 0 && canZoom() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerGesture(org.thunderdog.challegram.unsorted.Settings.GESTURE_DOUBLE_TAP_ZOOM)) {
      // (user 2026-11-01) the double tap set to «zoom»: one step in; from any zoom back to the normal size
      org.thunderdog.challegram.Tgx101Diag.mark("player: double tap centre → " + (isZoomed() ? "zoom back" : "zoom in"));
      inVideoSeekSeries = false;
      lastVideoTapZone = Integer.MIN_VALUE;
      detector.tgx101ToggleZoom(x, y);
      return true;
    }
    if (isQuickRepeat && zone == 0) {
      // double tap in the middle: play / pause
      org.thunderdog.challegram.Tgx101Diag.mark("player: double tap centre → " + (playerView.isPlaying() ? "pause" : "play"));
      inVideoSeekSeries = false;
      lastVideoTapZone = Integer.MIN_VALUE;
      playerView.playPause();
      // the first tap already showed / hid the controls at once (see below): a pause keeps them in sight
      if (tgx101FirstTapHid && getParent() instanceof MediaView) ((MediaView) getParent()).onMediaClick(x, y);
      tgx101FirstTapHid = false;
      return true;
    }
    if (isQuickRepeat && !gestures) {
      if (!inVideoSeekSeries) tgx101TapSeekFrom = timeNow;
      inVideoSeekSeries = true;
      long position = Math.max(0, Math.min(timeTotal, timeNow + zone * org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerSeekStep() * 1000L));
      if (getParent() instanceof MediaView) ((MediaView) getParent()).tgx101ShowTapSeek(position - tgx101TapSeekFrom, position, timeTotal); // the whole series: +5, +10, +15…
      org.thunderdog.challegram.Tgx101Diag.mark("player: double tap " + (zone < 0 ? "left" : "right") + " seek " + timeNow / 1000 + " → " + position / 1000 + " s");
      timeNow = position;
      playerView.setSeekProgress((float) ((double) position / (double) timeTotal));
      return true;
    }
    inVideoSeekSeries = false;
    org.thunderdog.challegram.Tgx101Diag.mark("player: tap " + (zone < 0 ? "left" : zone > 0 ? "right" : "centre") + (gestures && zone != 0 ? " → controls" : " (waits for a second tap)"));
    if (gestures && zone != 0) {
      // nothing else to wait for on the sides: the controls show / hide right away
      lastVideoTapZone = Integer.MIN_VALUE;
      if (getParent() instanceof MediaView) {
        ((MediaView) getParent()).onMediaClick(x, y);
      }
      return true;
    }
    // TGx101 (user 2026-12-10 «тапаешь по экрану — превью появляется как-то долго, нужна отзывчивость»): the controls show
    // / hide at once, not 300 ms later after waiting for a second tap; a second tap still plays / pauses (and brings the
    // controls back if the first one hid them)
    if (getParent() instanceof MediaView) {
      MediaView mv = (MediaView) getParent();
      boolean wasShown = mv.tgx101ControlsShown();
      mv.onMediaClick(x, y);
      tgx101FirstTapHid = wasShown && !mv.tgx101ControlsShown();
    }
    return true;
  }

  // TGx101 player gestures (MediaView drives them, see MediaView#dispatchTouchEvent)

  public boolean tgx101CanGesture () {
    // (user 2026-10-31 «не работают свайпы, когда видео приближено — громкость, 2× и яркость точно должны»): a zoomed
    // video keeps the hold gestures; a plain swipe there still moves the picture (see MediaView)
    return isSeekableVideo() && canTouch(false);
  }

  public long tgx101TimeNow () {
    return timeNow;
  }

  public long tgx101TimeTotal () {
    return timeTotal;
  }

  public void tgx101SeekTo (long positionMs) {
    if (!isSeekableVideo()) return;
    long position = Math.max(0, Math.min(timeTotal, positionMs));
    timeNow = position;
    playerView.setSeekProgress((float) ((double) position / (double) timeTotal));
  }

  public void tgx101SetSpeed (float speed) {
    if (playerView != null) playerView.setPlaybackSpeed(speed);
  }

  float tgx101ShownFrameRate () {
    return playerView != null && isPlaying ? playerView.tgx101ShownFrameRate() : 0f;
  }

  public void tgx101ApplyQuality () {
    if (playerView != null) playerView.tgx101ApplyQuality();
  }

  public void tgx101PlayPause () {
    if (isSeekableVideo()) playerView.playPause();
  }

  public void tgx101ApplySubtitles () {
    if (playerView != null) playerView.tgx101ApplySubtitles();
  }

  public boolean tgx101LoadSubtitles (android.net.Uri uri, String name) {
    return playerView != null && playerView.tgx101LoadSubtitles(uri, name);
  }

  public void tgx101ApplyAmbient () {
    if (videoParentView != null) videoParentView.tgx101ResetGlow();
  }

  public void tgx101ApplyLooping () {
    if (playerView != null) playerView.tgx101ApplyLooping();
  }

  public float tgx101GetSpeed () {
    return playerView != null ? playerView.getPlaybackSpeed() : 1f;
  }

  public void invalidateContent (MediaItem item) {
    if (this.media == item && item != null) {
      if (item.isGif()) {
        gifReceiver.requestFile(item.getTargetGifFile());
      } else if (item.isAvatar()) {
        media.requestAvatar(avatarReceiver, true);
      } else {
        requestImage(item, item.getTargetImageFile(true));
      }
    }
  }

  public boolean hasVisibleContent () {
    return !receiver.needPlaceholder() || !preview.needPlaceholder() || !gifReceiver.needPlaceholder() || !miniThumbnail.needPlaceholder() || hideStaticView || (subsamplingModeEnabled && subsamplingImageView.isReady() && subsamplingImageView.getAlpha() > 0f);
  }

  // Post transformation

  private float postRotation;
  private FactorAnimator rotationAnimator;

  private float rotateFactor;
  private boolean scheduledAnimation;

  private void setPostRotation (float rotation, boolean animated) {
    if (this.postRotation != rotation || !animated) {
      float oldRotation = this.postRotation;
      this.postRotation = rotation;
      boolean changed = oldRotation != rotation;
      if (animated && MathUtils.modulo(rotation + 90f, 360f) == oldRotation) {
        if (rotationAnimator == null) {
          rotationAnimator = new FactorAnimator(ANIMATOR_ROTATE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, 1f);
        } else {
          rotationAnimator.forceFactor(1f);
        }
        this.rotateFactor = 1f;
        checkRotationAndScale();
        scheduledAnimation = false;
        if (changed) {
          layoutReceivers(true);
          imageView.invalidate();
          if (playerView != null && media != null && (float) media.getWidth() / (float) media.getHeight() != 1f) {
            scheduledAnimation = true;
            playerView.requestLayout();
          }
        }
        if (!scheduledAnimation) {
          rotationAnimator.animateTo(0f);
        }
      } else if (changed) {
        if (rotationAnimator != null) {
          rotationAnimator.forceFactor(1f);
        }
        scheduledAnimation = false;
        rotateFactor = 0f;
        checkRotationAndScale();
        layoutReceivers(true);
        imageView.invalidate();
      } else {
        checkRotationAndScale();
      }
    }
  }

  private void checkRotationAndScale () {
    if (media == null)
      return;

    final int imageWidth, imageHeight;

    if ((media.isVideo() ? media.isFinallyRotated() : media.isPostRotated())) {
      imageWidth = media.getHeight();
      imageHeight = media.getWidth();
    } else {
      imageWidth = media.getWidth();
      imageHeight = media.getHeight();
    }

    if (imageWidth == 0 || imageHeight == 0)
      return;

    int viewWidth = getMeasuredWidth();
    int viewHeight = getMeasuredHeight();
    float scaleWidth, scaleHeight;
    if (media.isVideoRenderRotated(true)) {
      if (viewWidth < viewHeight) {
        scaleWidth = imageHeight;
        scaleHeight = imageWidth;
      } else {
        scaleWidth = imageWidth;
        scaleHeight = imageHeight;
      }
    } else {
      if (viewWidth > viewHeight) {
        scaleWidth = imageHeight;
        scaleHeight = imageWidth;
      } else {
        scaleWidth = imageWidth;
        scaleHeight = imageHeight;
      }
    }
    float rotation = 90f * rotateFactor;
    float scale = 1f + ((scaleWidth / scaleHeight) - 1f) * rotateFactor;

    imageView.setRotation(rotation);
    /*imageView.setPivotX(receiver.centerX());
    imageView.setPivotY(receiver.centerY());*/
    imageView.setScaleX(scale);
    imageView.setScaleY(scale);

    if (viewWidth > viewHeight) {
      scaleWidth = imageHeight;
      scaleHeight = imageWidth;
    } else {
      scaleWidth = imageWidth;
      scaleHeight = imageHeight;
    }

    View playerView = this.playerView != null ? this.playerView.getTargetView() : null;
    if (playerView != null) {
      rotation = postRotation + rotation;
      playerView.setRotation(rotation);
      float finalScale;
      if (media.isPostRotated()) {
        finalScale = scaleHeight / scaleWidth;
        scale = 1f + (finalScale - 1f) * (1f - rotateFactor);
      } else {
        finalScale = scaleWidth / scaleHeight;
        scale = 1f + (finalScale - 1f) * rotateFactor;
      }
      playerView.setScaleX(scale);
      if (videoParentView != null) videoParentView.invalidate(); // TGx101: the mirrored bars off while zoomed, back after
      playerView.setScaleY(scale);
    }
  }

  public void checkPostRotation (boolean animated) {
    if (media != null) {
      setPostRotation(media.isVideo() ? media.getPostRotate() : 0, animated);
    }
  }

  private void setRotateFactor (float factor) {
    if (this.rotateFactor != factor) {
      this.rotateFactor = factor;
      checkRotationAndScale();
    }
  }

  private static final int ANIMATOR_ROTATE = 0;

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_ROTATE:
        setRotateFactor(factor);
        break;
      case ANIMATOR_OVERLAY:
        setPreviewOverlayFactor(factor);
        break;
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_ROTATE:
        if (playerView != null) {
          playerView.requestLayout();
        }
        setPostRotation(postRotation, false);
        break;
    }
  }

  // Zoom stuff

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    boolean res = canTouch(e.getAction() == MotionEvent.ACTION_DOWN) && detector.onTouchEvent(e);
    switch (e.getAction()) {
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        interceptAnyEvents = false;
        break;
    }
    return res;
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    boolean isDown = ev.getAction() == MotionEvent.ACTION_DOWN;
    if (isDown) {
      interceptAnyEvents = false;
    }
    if (canTouch(isDown)) {
      detector.onTouchEvent(ev);
    }
    boolean res = super.onInterceptTouchEvent(ev);
    return res || interceptAnyEvents;
  }

  public boolean canZoom () {
    return canTouch(false) && getVisibility() == View.VISIBLE && media != null && getAlpha() == 1f && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && revealFactor == 1f && factor == 0f && ((MediaView) getParent()).canZoom(this) && !subsamplingModeEnabled;
  }

  public boolean canTouch (boolean isTouchDown) {
    return getVisibility() == View.VISIBLE && getParent() instanceof MediaView && ((MediaView) getParent()).isTouchEnabled(isTouchDown) && media != null && revealFactor == 1f;
  }

  @Override
  public boolean canMoveZoomedView () {
    return getParent() != null && ((MediaView) getParent()).canMoveZoomedView(this);
  }

  @Override
  public boolean canDoubleTap (float x, float y) {
    if (!((MediaView) getParent()).canDoubleTapZoom()) {
      return false;
    }
    if (media != null && canZoom()) {
      if (isSeekableVideo()) {
        // Double taps on a playing video seek instead of zooming.
        return false;
      }
      if (media.isVideo()) {
        int bound = Screen.dp(FileProgressComponent.DEFAULT_RADIUS);
        int centerX = getMeasuredWidth() / 2;
        int centerY = getMeasuredHeight() / 2;
        return x < centerX - bound || x > centerX + bound || y < centerY - bound || y > centerY + bound;
      }
      return true;
    }
    return false;
  }

  private boolean interceptAnyEvents;

  @Override
  public boolean onZoomStart () {
    if (!canZoom()) {
      return false;
    }

    getParent().requestDisallowInterceptTouchEvent(true);
    UI.getContext(getContext()).setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_ZOOMING, true);
    ((MediaView) getParent()).dispatchOnMediaZoom();
    interceptAnyEvents = true;

    return true;
  }

  public MediaCellViewDetector getDetector () {
    return detector;
  }

  private void zoomComponents () {
    final int childCount = getChildCount();
    for (int i = 0; i < childCount; i++) {
      View child = getChildAt(i);
      if (child != null && child != buttonView) {
        detector.zoomView(this, child);
      }
    }
  }

  private void invalidateImage () {
    overlayView.invalidate();
    buttonView.invalidate();
    imageView.invalidate();
  }

  @Override
  public void onZoom () {
    zoomComponents();
  }

  @Override
  public void onZoomEnd () {
    getParent().requestDisallowInterceptTouchEvent(false);
    UI.getContext(getContext()).setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_ZOOMING, false);
  }

  /*@Override
  public void getZoomScreenRect (Rect rect) {
    rect.left = 0;
    rect.top = 0;
    rect.right = getMeasuredWidth();
    rect.bottom = getMeasuredHeight();
  }*/

  @Override
  public void getZoomDisplayRect (Rect rect) {
    rect.left = 0; // receiver.getLeft();
    rect.top = 0; // receiver.getTop();
    rect.right = getMeasuredWidth(); // receiver.getRight();
    rect.bottom = getMeasuredHeight(); // receiver.getBottom();
  }

  /** TGx101: zoomed in and the picture's top edge is on screen (dragging down can't move it any further) */
  public boolean tgx101ZoomedAtTop () {
    if (subsamplingModeEnabled && subsamplingImageView.isReady() && isZoomed()) {
      android.graphics.PointF topLeft = subsamplingImageView.viewToSourceCoord(0, 0);
      return topLeft != null && topLeft.y <= 1f;
    }
    if (!subsamplingModeEnabled && detector != null && isZoomed()) {
      return detector.tgx101AtTopEdge();
    }
    return false;
  }

  public boolean isZoomed () {
    if (subsamplingModeEnabled && subsamplingImageView.isReady()) {
      float scale = subsamplingImageView.getScale();
      float minScale = subsamplingImageView.getMinScale();
      // Log.i("scale = %f min = %f diff = %f zoomed = %b", scale, minScale, scale - minScale, scale != minScale);
      return scale != 0f && scale > minScale;
    } else {
      float factor = getZoomFactor();
      // Log.i("factor zoom = %f zoomed = %b", factor, factor != 1f);
      return factor != 1f;
    }
  }

  public void normalizeZoom () {
    if (subsamplingModeEnabled && subsamplingImageView.isReady()) {
      float minScale = subsamplingImageView.getMinScale();
      SubsamplingScaleImageView.AnimationBuilder b = subsamplingImageView
        .animateScaleAndCenter(minScale, new PointF(
          subsamplingImageView.getSWidth() / 2f,
          subsamplingImageView.getHeight() / 2f
        ));
      if (b != null) {
        b.withInterruptible(false)
         .withDuration(subsamplingZoomDuration())
         .withEasing(SubsamplingScaleImageView.EASE_IN_OUT_QUAD)
         .withOnAnimationEventListener(new SubsamplingScaleImageView.DefaultOnAnimationEventListener() {
           @Override
           public void onComplete () {
             if (subsamplingImageView.getScale() != subsamplingImageView.getMinScale()) {
               subsamplingImageView.resetScaleAndCenter();
             }
           }
         })
         .start();
      }
    } else {
      getDetector().normalizeZoom(true);
    }
  }

  private int subsamplingZoomDuration () {
    return Math.max(1, Math.round(ZOOM_DURATION * U.getAnimationScale(getContext())));
  }

  public float getZoomFactor () {
    return detector.getZoom();
  }

  @Override
  public void getZoomContentRect (Rect rect) {
    final int availWidth = receiver.getWidth();
    final int availHeight = receiver.getHeight();

    int mediaWidth, mediaHeight;
    if (media != null) {
      if (media.isFinallyRotated() && media.isVideo()) {
        mediaWidth = media.getHeight();
        mediaHeight = media.getWidth();
      } else {
        mediaWidth = media.getWidth();
        mediaHeight = media.getHeight();
      }
    } else {
      mediaWidth = mediaHeight = 0;
    }

    if (mediaWidth != 0 && mediaHeight != 0) {
      float ratio = Math.min((float) availWidth / (float) mediaWidth, (float) availHeight / (float) mediaHeight);
      mediaWidth *= ratio;
      mediaHeight *= ratio;
    }

    rect.left = receiver.centerX() - mediaWidth / 2;
    rect.top = receiver.centerY() - mediaHeight / 2;
    rect.right = receiver.centerX() + mediaWidth / 2;
    rect.bottom = receiver.centerY() + mediaHeight / 2;
  }

  // Drawing

  public class CellButtonView extends SparseDrawableView {
    public CellButtonView (Context context) {
      super(context);
    }

    @Override
    protected void onDraw (Canvas c) {
      if (media != null && !isPlaying && !hideStaticView && !tgx101StartPending && !tgx101Closing && (!media.isAutoplay() || (!media.isLoaded() && !Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE))) {
        media.drawComponents(this, c, receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom());
      }
    }
  }

  private final Path clipPath = new Path();

  public class CellImageView extends View {
    public CellImageView (Context context) {
      super(context);
    }

    public void onDraw (Canvas c) {
      if (media == null || imageAlpha == 0f) {
        return;
      }

      if (revealFactor == 0f) {
        if (targetAnimator != null && (!(!hideStaticView || !videoReady) || !receiver.needPlaceholder())) {
          targetAnimator.animateTo(1f);
          targetAnimator = null;
        }
        return;
      }

      final boolean savedFactor = factor != 0f;
      if (savedFactor) {
        c.save();
      }

      final float clipFactor = Math.max(0f, Math.min(1f, revealFactor));

      final boolean savedClip = thumb != null && clipFactor < 1f;
      int savedRoundedClip = Integer.MIN_VALUE;
      if (savedClip) {
        // TGx101: the overflow (clipVertical / clipHorizontal) is already scaled by the reveal — cut it off whole
        int clipTop = (int) (thumb.clipTop * (1f - clipFactor)) + clipVertical;
        int clipBottom = (int) (thumb.clipBottom * (1f - clipFactor)) + clipVertical;
        int clipLeft = (int) (thumb.clipLeft * (1f - clipFactor)) + clipHorizontal;
        int clipRight = (int) (thumb.clipRight * (1f - clipFactor)) + clipHorizontal;

        c.save();
        c.clipRect(receiver.getLeft() + clipLeft, receiver.getTop() + clipTop, receiver.getRight() - clipRight, receiver.getBottom() - clipBottom);

        float topLeftRadius = Math.max(thumb.getRadius(), thumb.topLeftRadius) * (1f - clipFactor);
        float topRightRadius = Math.max(thumb.getRadius(), thumb.topRightRadius) * (1f - clipFactor);
        float bottomRightRadius = Math.max(thumb.getRadius(), thumb.bottomRightRadius) * (1f - clipFactor);
        float bottomLeftRadius = Math.max(thumb.getRadius(), thumb.bottomLeftRadius) * (1f - clipFactor);

        if (topLeftRadius != 0 || topRightRadius != 0 || bottomLeftRadius != 0 || bottomRightRadius != 0) {
          clipPath.reset();
          RectF rectF = Paints.getRectF();

          int targetWidth = receiver.getTargetWidth();
          int targetHeight = receiver.getTargetHeight();

          if (targetWidth == 0 || targetHeight == 0) {
            targetWidth = preview.getTargetWidth();
            targetHeight = preview.getTargetHeight();
          }

          if (targetWidth == 0 || targetHeight == 0) {
            targetWidth = miniThumbnail.getTargetWidth();
            targetHeight = miniThumbnail.getTargetHeight();
          }

          float clipWidth = Math.min(targetWidth, receiver.getWidth());
          float clipHeight = Math.min(targetHeight, receiver.getHeight());

          rectF.set(receiver.centerX() - clipWidth / 2f, receiver.centerY() - clipHeight / 2f, receiver.centerX() + clipWidth / 2f, receiver.centerY() + clipHeight / 2f);
          // TGx101: round the corners of the visible frame, not of the whole photo that sticks out under the clip
          rectF.intersect(receiver.getLeft() + clipLeft, receiver.getTop() + clipTop, receiver.getRight() - clipRight, receiver.getBottom() - clipBottom);
          DrawAlgorithms.buildPath(clipPath, rectF, topLeftRadius, topRightRadius, bottomRightRadius, bottomLeftRadius);
          savedRoundedClip = ViewSupport.clipPath(c, clipPath);
        }
      }

      if (!hideStaticView || !videoReady || tgx101VeilFading) {
        final boolean standIn = tgx101StandInDrawn();
        if (!tgx101Veil && (standIn || receiver.needPlaceholder() || (subsamplingModeEnabled && !subsamplingImageView.isReady()))) {
          if (preview.needPlaceholder()) {
            miniThumbnail.draw(c);
          }
          preview.draw(c);
        } else {
          if (targetAnimator != null) {
            targetAnimator.animateTo(1f);
            targetAnimator = null;
          }
        }
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && media != null && media.isVideo()) {
          // (user 2026-12-14 «добавь логи, если не хватает»): what stands in the viewer before the player's picture
          int state = (tgx101StartFrame != null ? 1 : 0) | (tgx101Veil ? 2 : 0) | (receiver.needPlaceholder() ? 4 : 0) | (hideStaticView ? 8 : 0) | (videoReady ? 16 : 0) | (disappearing ? 32 : 0) | (tgx101Frame != null ? 64 : 0) | (tgx101VeilOnClose ? 128 : 0);
          if (state != tgx101LoggedState) {
            tgx101LoggedState = state;
            org.thunderdog.challegram.Tgx101Diag.mark("viewer draws: " + (disappearing ? (tgx101VeilOnClose ? "veil (closing)" : tgx101Frame != null ? "the player's frame (closing)" : "the cover (closing)") : tgx101Veil ? "veil" : tgx101StartFrame != null ? "the handed frame" : receiver.needPlaceholder() ? "the small preview (cover not loaded)" : "the cover")
              + " — static hidden " + hideStaticView + ", ready " + videoReady + ", loaded " + media.isLoaded() + ", cell " + Integer.toHexString(System.identityHashCode(this)));
          }
        }
        if ((tgx101Veil && !disappearing) || (disappearing && tgx101VeilOnClose)) {
          tgx101DrawVeil(c);
        } else if (!standIn) {
          receiver.draw(c);
        }
        if (disappearing && tgx101Frame != null && !tgx101Frame.isRecycled()) {
          // fades out over the last 70 % of the way when the post will show its cover, so it lands as the cover
          tgx101DrawFitted(c, tgx101Frame, tgx101FadeToCover ? MathUtils.clamp(revealFactor / .7f) : 1f);
        } else if (!disappearing && tgx101StartFrame != null && !tgx101StartFrame.isRecycled()) {
          tgx101DrawFitted(c, tgx101StartFrame); // the feed's frame until the player has its own
        }
      } else {
        if (targetAnimator != null) {
          targetAnimator.animateTo(1f);
          targetAnimator = null;
        }
      }

      if (savedClip) {
        if (savedRoundedClip != Integer.MIN_VALUE) {
          c.restoreToCount(savedRoundedClip);
        }
        c.restore();
      }

      if (savedFactor/* || zoomFactor != 1f || translateX != 0 || translateY != 0*/) {
        c.restore();
      }
    }
  }

  // TGx101: mirrored bars



  public void attach () {
    gifReceiver.attach();
    imageReceiver.attach();
    imagePreviewReceiver.attach();
    miniThumbnail.attach();
    avatarReceiver.attach();
  }

  public void detach () {
    gifReceiver.detach();
    imageReceiver.detach();
    imagePreviewReceiver.detach();
    miniThumbnail.detach();
    avatarReceiver.detach();
  }

  // Video

  public interface Callback {
    default boolean onDisplayError (
      @NonNull PlaybackException error,
      @Nullable MediaItem item,
      boolean needsConnection
    ) {
      return false;
    }
    default boolean onSoftwareVideo (MediaItem item, SoftwareVideo softwareVideo) {
      return false;
    }
    default boolean onVideoFailure (MediaItem item, VideoFailure failure) {
      return false;
    }
    void onCanSeekChanged (MediaItem item, boolean canSeek);
    void onSeekProgress (MediaItem item, long now, long duration, float progress);
    void onPlayPause (MediaItem item, boolean isPlaying);
    void onPlayStarted (MediaItem item, boolean isPlaying);
    void onSeekSecondaryProgress (MediaItem item, float offset, float progress);
  }

  private Callback callback;

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  @Override
  public boolean onClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
    if (media != null && media.isVideo() && (Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE || media.isLoaded())) {
      if (Config.VIDEO_PLAYER_AVAILABLE) {
        if ((!isPlaying && !hideStaticView && !media.isAutoplay()) || view != getParent()) {
          setHideStaticView(true, true);
          if (playerView != null && !playerView.showFailureAgain()) {
            playerView.playPause();
          }
          return true;
        }
        return false;
      } else if (media.isLoaded()) {
        U.openFile(UI.getContext(getContext()).navigation().getCurrentStackItem(), media.getSourceVideo());
      }
      return true;
    }
    return false;
  }

  private boolean videoReady;

  private void setVideoReady (boolean isReady) {
    if (this.videoReady != isReady) {
      this.videoReady = isReady;
      // (user video 2026-12-13 15:29 «всё равно мигает обложка вначале»): the frame was dropped as soon as the player was
      // ready, but the static view stays until it is hidden — for ~0.3 s the post's cover (the video's first frame, another
      // picture) showed between the feed's frame and the player's. The frame stays until the static view goes
      View tgx101Target = playerView != null ? playerView.getTargetView() : null;
      if (isReady && tgx101Target != null && tgx101Target.getAlpha() < 1f && !disappearing) {
        tgx101FadeInOverVeil(); // the frame or the veil stays under it until the player's picture is all there
      } else if (isReady && hideStaticView) {
        tgx101StartFrame = null; // the player shows its own frame now
        tgx101Veil = false;
      }
      invalidateImageComponents();
    }
  }

  private void setHideStaticView (boolean hideStaticView, boolean delayed) {
    if (this.hideStaticView != hideStaticView) {
      this.hideStaticView = hideStaticView;
      if (hideStaticView && videoReady && !tgx101VeilFading) tgx101StartFrame = null; // the player shows its own frame now
      if (hideStaticView) {
        prepareVideo(media != null && media.getSourceGalleryFile() != null);
        if (playerView != null) {
          playerView.setVideo(media);
          // (user video 2026-12-14 10:58, journal «viewer draws: the handed frame» all the while): the player's surface lies
          // over the frame standing in for it and showed its own stale picture (another frame, with the spinner) before it
          // got to the resume point. It stays transparent until the player is ready, then fades in over the frame
          View target = playerView.getTargetView();
          if (target != null && !videoReady && media != null && media.isVideo() && !media.isGifType()) {
            target.animate().cancel();
            target.setAlpha(0f);
          }
        }
        if (callback != null) {
          callback.onPlayStarted(media, isPlaying);
        }
      } else {
        invalidateImageComponents();
        bufferingProgressView.setProgressVisible(false, false);
        if (delayed) {
          UI.post(() -> {
            if (playerView != null) {
              playerView.setVideo(null);
            }
          });
        } else if (playerView != null) {
          playerView.setVideo(null);
        }
      }
    }
  }

  private boolean hideStaticView;

  private void resetVideoState () {
    setHideStaticView(false, false);
    updateCanSeek();
    isPlaying = false;
    videoReady = false;
    timeNow = -1;
    timeTotal = -1;
    // TODO other
  }

  private void invalidateImageComponents () {
    imageView.invalidate();
    buttonView.invalidate();
    if (videoParentView != null) videoParentView.invalidate(); // TGx101: the mirrored bars follow the video's state
  }

  private boolean isPlaying;
  private boolean tgx101StartPending;
  private boolean tgx101Closing;

  /** (user's recording 2026-10-30 15:44): the video paused for the way back drew its ▶ all the flight into the post */
  public void tgx101HideButtonForClose () {
    if (!tgx101Closing) {
      tgx101Closing = true;
      invalidateImageComponents();
    }
  }
  private final Runnable tgx101StartGiveUp = () -> {
    if (tgx101StartPending) {
      tgx101StartPending = false;
      invalidateImageComponents();
    }
  };

  @Override
  public void onPlayPause (boolean isPlaying) {
    if (tgx101StartPending && isPlaying) {
      tgx101StartPending = false; // it has begun: from now on the button is shown as usual (on a pause)
      removeCallbacks(tgx101StartGiveUp);
    }
    if (this.isPlaying != isPlaying) {
      this.isPlaying = isPlaying;
      invalidateImageComponents();
      if (callback != null) {
        callback.onPlayPause(media, isPlaying);
      }
    }
  }

  @Override
  public void onPlayReady () {
    setVideoReady(true);
  }

  private long timeNow = -1, timeTotal = -1;

  public long getTimeNow () {
    return timeNow;
  }

  public long getTimeTotal () {
    return timeTotal;
  }

  @Override
  public void onPlayProgress (long totalDuration, long now) {
    this.timeNow = now;
    this.timeTotal = totalDuration;
    if (callback != null) {
      callback.onSeekProgress(media, now, totalDuration, (float) ((double) now / (double) totalDuration));
    }
  }

  private void prepareVideo (boolean enableCropping) {
    if (playerView == null) {
      videoParentView = new CellVideoView(getContext());
      videoParentView.setLayoutParams(FrameLayoutFix.newParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
      playerView = new VideoPlayerView(
        getContext(),
        videoParentView,
        0,
        enableCropping,
        (error, item, needsConnection) -> {
          if (callback == null || !callback.onDisplayError(error, item, needsConnection)) {
            String text = VideoPlayerView.getErrorText(getContext(), error, item, needsConnection);
            UI.showToast(text, needsConnection ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT);
          }
        }
      );
      playerView.forceLooping(forceTouchMode);
      playerView.setCallback(this);
      hideStaticView = true;
      addView(videoParentView, 0);
      checkPostRotation(false);
    } else {
      layoutVideo(true);
    }
  }

  private void layoutVideo (boolean requestLayout) {
    if (playerView != null) {
      playerView.requestLayout();
      checkPostRotation(false);
    }
  }

  public void autoplayIfNeeded (boolean isSwitch) {
    if (media != null && media.isVideo() && (!isSwitch || media.isGifType()) && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && media.isRemoteVideo() && !destroyed) {
      if (!media.isGifType() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerPauseMusic()) {
        TdlibManager.instance().player().pauseWithReason(TGPlayerController.PAUSE_REASON_OPEN_VIDEO);
      }
      if (Config.VIDEO_PLAYER_AVAILABLE) {
        setHideStaticView(true, true);
        if (playerView != null && !playerView.isPlaying()) {
          playerView.playPause();
        }
        media.setComponentsAlpha(1f);
      } else {
        TdlibDelegate context = UI.getContext(getContext()).navigation().getCurrentStackItem();
        TdApi.Video video = media.getSourceVideo();
        if (video != null) {
          U.openFile(context, video);
          return;
        }
        TdApi.Animation animation = media.getSourceAnimation();
        if (animation != null) {
          U.openFile(context, animation);
          return;
        }
        TdApi.Document document = media.getSourceDocument();
        if (document != null) {
          U.openFile(context, document.fileName, new File(document.document.local.path), document.mimeType, 0);
        }
      }
    }
  }

  /** TGx101: the video window's «no sound» (MediaViewController's top-right button in the window) */
  public void tgx101SetSilenced (boolean silenced) {
    if (playerView != null) playerView.tgx101SetSilenced(silenced);
  }

  public void updateMute () {
    if (playerView != null && media != null && media.isVideo() && (media.isLoaded() || Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) && media.getType() == MediaItem.TYPE_GALLERY_VIDEO) {
      playerView.setMuted(media.needMute());
    }
  }

  public void stopPlaying () {
    resetVideoState();
  }

  public void pauseIfPlaying () {
    setHideStaticView(true, true);
    if (playerView != null) {
      playerView.pauseIfPlaying();
    }
  }

  public void resumeIfNeeded (float progress) {
    if (playerView != null) {
      playerView.resumeIfNeeded(progress);
    }
  }

  public void setSeekProgress (float progress) {
    if (playerView != null) {
      playerView.setSeekProgress(progress);
    }
  }

  private void setCanSeek (boolean canSeek) {
    if (callback != null) {
      callback.onCanSeekChanged(media, canSeek);
    }
  }

  private void updateCanSeek () {
    setCanSeek(media != null && media.canSeekVideo());
  }

  @Override
  public void onStateChanged (TdApi.File file, @TdlibFilesManager.FileDownloadState int state) {
    updateCanSeek();

    if (state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED && (forceTouchMode || (media != null && media.isAutoplay()))) {
      autoplayIfNeeded(false);
    }
  }

  @Override
  public void onBufferingStateChanged (boolean isBuffering) {
    bufferingProgressView.setProgressVisible(isBuffering, media != null && media.getFileProgress().isDownloaded());
  }

  @Override
  public void onPlayError () {
    bufferingProgressView.setProgressVisible(false, false);
  }

  public @Nullable String getVideoDecoderName () {
    return playerView != null ? playerView.getVideoDecoderName() : null;
  }

  public List<VideoDecoderOption> getVideoDecoders () {
    return playerView != null ? playerView.getVideoDecoders() : Collections.emptyList();
  }

  public void chooseVideoDecoder (VideoDecoderOption decoder) {
    if (playerView != null) {
      playerView.chooseVideoDecoder(decoder);
    }
  }

  public void checkSoftwareVideo () {
    if (playerView != null) {
      playerView.checkSoftwareVideo();
    }
  }

  public void setVideoPlaying (boolean isPlaying) {
    if (playerView != null && playerView.isPlaying() != isPlaying) {
      playerView.playPause();
    }
  }

  @Override
  public boolean onSoftwareVideo (SoftwareVideo softwareVideo) {
    return callback != null && callback.onSoftwareVideo(media, softwareVideo);
  }

  @Override
  public boolean onVideoFailure (VideoFailure failure) {
    return callback != null && callback.onVideoFailure(media, failure);
  }

  @Override
  public void onProgress (TdApi.File file, float progress) {
    if (callback != null) {
      callback.onSeekSecondaryProgress(media, TD.getFileOffsetProgress(file), TD.getFilePrefixProgress(file));
    }
  }

  /** Android 12+: a layer the GPU blurs — apart, so Android 4–11 never load RenderNode / RenderEffect */
  @androidx.annotation.RequiresApi(31)
  private static android.os.Handler tgx101GlowHandler;

  /** TGx101: the glow's own thread — the GPU copy of the frame lands there and the field is built there */
  static synchronized android.os.Handler tgx101GlowHandler () {
    if (tgx101GlowHandler == null) {
      android.os.HandlerThread thread = new android.os.HandlerThread("tgx101-glow", android.os.Process.THREAD_PRIORITY_DISPLAY);
      thread.start();
      tgx101GlowHandler = new android.os.Handler(thread.getLooper());
    }
    return tgx101GlowHandler;
  }

  private static final class Tgx101Blur {
    static Object create (float radius) {
      android.graphics.RenderNode node = new android.graphics.RenderNode("tgx101mirror");
      node.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(radius, radius, android.graphics.Shader.TileMode.CLAMP));
      return node;
    }

    static android.graphics.Canvas begin (Object node, int w, int h) {
      android.graphics.RenderNode n = (android.graphics.RenderNode) node;
      n.setPosition(0, 0, w, h);
      return n.beginRecording(w, h);
    }

    static void end (Object node, android.graphics.Canvas c) {
      android.graphics.RenderNode n = (android.graphics.RenderNode) node;
      n.endRecording();
      c.drawRenderNode(n);
    }
  }
}
