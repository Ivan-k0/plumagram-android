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
package org.thunderdog.challegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.emoji.GifView;
import org.thunderdog.challegram.component.sticker.StickerPreviewView;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.data.TGGif;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.gif.GifActor;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.widget.PopupLayout;

import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.lambda.Destroyable;

/**
 * TGx101 (user 2027-01-01, mockup «Подтверждение стикера» approved; asked for in the group: «иногда мисскликая не тот
 * отправляется»): what {@link Tgx101SendConfirmSheet} asks about, big over its card — the sticker or the GIF itself, not its
 * emoji. It flies out of the cell that was tapped, like the hold preview, and back into it on «Cancel».
 * Only the picture's own rectangle is redrawn as it plays; the flight moves the view, nothing is drawn anew for it.
 */
final class Tgx101SendPreview extends FrameLayout implements PopupLayout.AnimatedPopupProvider, Destroyable {
  private static final OvershootInterpolator OVERSHOOT = new OvershootInterpolator(1f);
  private static final long IN_MS = 300, OUT_MS = 240;

  private final View veil;
  private final Media media;
  private @Nullable Tgx101Sheet.DragSheet card;
  private @Nullable View source;

  /** the answer was «Send»: the picture doesn't go back into its cell */
  boolean sent;
  /** the card stands on the keyboard: its way ends behind the keyboard's upper edge */
  boolean overKeyboard;

  static Tgx101SendPreview sticker (Context context, Tdlib tdlib, TdApi.Sticker sticker, @Nullable View source) {
    return new Tgx101SendPreview(context, new Media(context, new TGStickerObj(tdlib, sticker, null, sticker.fullType)), source);
  }

  static Tgx101SendPreview gif (Context context, Tdlib tdlib, TdApi.Animation animation, @Nullable View source) {
    return new Tgx101SendPreview(context, new Media(context, new TGGif(tdlib, animation)), source);
  }

  private Tgx101SendPreview (Context context, Media media, @Nullable View source) {
    super(context);
    this.media = media;
    // only a cell with the picture in it: «Send sticker» of the hold preview and the like are buttons
    this.source = source instanceof StickerSmallView || source instanceof GifView ? source : null;
    setClipChildren(false);
    veil = new View(context);
    veil.setBackgroundColor(Theme.getColor(ColorId.previewBackground));
    addView(veil, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addView(media, new LayoutParams(0, 0));
  }

  private @Nullable StickerPreviewView hold;

  /** asked from the hold preview: the sticker goes on from its place there, over its veil */
  void goOnFrom (StickerPreviewView hold, @Nullable View cell) {
    this.hold = hold;
    hold.tgx101HandOver();
    if (cell instanceof StickerSmallView) source = cell;
  }

  private void releaseHold () {
    if (hold == null) return;
    veil.setAlpha(1f); // in the same frame
    hold.tgx101Release();
    hold = null;
  }

  void setCard (Tgx101Sheet.DragSheet card, LayoutParams params, PopupLayout popup) {
    this.card = card;
    card.upGive = 0f;
    card.dim = veil;
    card.swipedAway = () -> popup.hideWindow(true);
    addView(card, params);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    final int room = roomBottom() - roomTop();
    final int side = Math.max(Screen.dp(48f), Math.min(Screen.dp(256f), Math.min(getMeasuredWidth() - Screen.dp(64f), room - Screen.dp(32f))));
    final float ratio = Math.min((float) side / media.width, (float) side / media.height);
    media.measure(
      MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(media.width * ratio)), MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(Math.max(1, Math.round(media.height * ratio)), MeasureSpec.EXACTLY)
    );
  }

  private static int roomTop () {
    return Screen.getStatusBarHeight();
  }

  /** the top of the card at rest */
  private int roomBottom () {
    if (card == null) return getMeasuredHeight();
    return getMeasuredHeight() - ((LayoutParams) card.getLayoutParams()).bottomMargin - card.getMeasuredHeight();
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    final int w = media.getMeasuredWidth(), h = media.getMeasuredHeight();
    final int roomTop = roomTop(), roomBottom = roomBottom();
    int y = roomTop + Math.round((roomBottom - roomTop) * .58f) - h / 2; // a little below the middle: closer to the question
    y = Math.max(roomTop, Math.min(y, roomBottom - Screen.dp(16f) - h));
    final int x = (getMeasuredWidth() - w) / 2;
    media.layout(x, y, x + w, y + h);
  }

  // Flight

  private float cellX, cellY, cellScale;
  /** where the tapped cell stands from the picture's place; false — there is none on the screen */
  private boolean findCell () {
    View source = this.source;
    if (source == null || !androidx.core.view.ViewCompat.isAttachedToWindow(source) || !source.isShown() || source.getWidth() == 0 || media.getWidth() == 0) return false;
    int[] at = new int[2], own = new int[2];
    source.getLocationOnScreen(at);
    getLocationOnScreen(own);
    cellX = at[0] - own[0] + source.getWidth() / 2f - (media.getLeft() + media.getWidth() / 2f);
    cellY = at[1] - own[1] + source.getHeight() / 2f - (media.getTop() + media.getHeight() / 2f);
    cellScale = media.isGif ? (float) source.getWidth() / media.getWidth()
      : (float) Math.max(1, Math.min(source.getWidth(), source.getHeight()) - Screen.dp(8f)) / Math.max(media.getWidth(), media.getHeight());
    return true;
  }

  private void place (float x, float y, float scale, float alpha) {
    media.setTranslationX(x);
    media.setTranslationY(y);
    media.setScaleX(scale);
    media.setScaleY(scale);
    media.setAlpha(Math.max(0f, Math.min(1f, alpha)));
  }

  private static float mix (float from, float to, float f) {
    return from + (to - from) * f;
  }

  private float cardWay () {
    if (card == null) return 0f;
    return overKeyboard ? card.getHeight() + Screen.dp(8f) : getHeight() - card.getTop();
  }

  private @Nullable ValueAnimator flight;

  private void stopFlight () {
    ValueAnimator flight = this.flight;
    this.flight = null;
    if (flight != null) flight.cancel();
  }

  private void fly (long ms, ValueAnimator.AnimatorUpdateListener frame, Runnable onEnd) {
    stopFlight();
    final ValueAnimator flight = this.flight = ValueAnimator.ofFloat(0f, 1f);
    flight.setInterpolator(null); // even: every part has a curve of its own
    flight.setDuration(PopupLayout.tgx101RealDuration(getContext(), ms));
    flight.addUpdateListener(frame);
    flight.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        if (Tgx101SendPreview.this.flight != flight) return; // stopped: another one goes on from here
        Tgx101SendPreview.this.flight = null;
        onEnd.run();
      }
    });
    flight.start();
  }

  @Override
  public void prepareShowAnimation () {
    veil.setAlpha(0f);
    media.setAlpha(0f);
    if (card != null) card.setVisibility(INVISIBLE); // its way is known once it is laid out
  }

  @Override
  public void launchShowAnimation (PopupLayout popup) {
    final boolean fromHold = hold != null;
    if (fromHold) {
      int[] at = new int[3], own = new int[2];
      hold.tgx101GetStickerPlace(at);
      getLocationOnScreen(own);
      cellX = at[0] - own[0] - (media.getLeft() + media.getWidth() / 2f);
      cellY = at[1] - own[1] - (media.getTop() + media.getHeight() / 2f);
      cellScale = (float) at[2] / media.getWidth();
      place(cellX, cellY, cellScale, 1f);
      hold.tgx101Take();
    } else if (!findCell()) {
      cellX = cellY = 0f;
      cellScale = .74f;
    }
    final Tgx101Sheet.DragSheet card = this.card;
    if (card != null) {
      card.setTranslationY(cardWay());
      card.setVisibility(VISIBLE);
    }
    fly(IN_MS, a -> {
      final float t = a.getAnimatedFraction();
      final float f = OVERSHOOT.getInterpolation(t);
      if (!fromHold) veil.setAlpha(Math.min(1f, f));
      place(mix(cellX, 0f, f), mix(cellY, 0f, f), mix(cellScale, 1f, f), fromHold ? 1f : f * 1.6f);
      if (card != null) card.setTranslationY(cardWay() * (1f - PopupLayout.TGX101_IN_CURVE.getInterpolation(t)));
    }, () -> {
      releaseHold();
      popup.onCustomShowComplete();
    });
  }

  @Override
  public boolean launchHideAnimation (PopupLayout popup, FactorAnimator originalAnimator) {
    final Tgx101Sheet.DragSheet card = this.card;
    if (card != null) card.animate().cancel();
    stopFlight();
    releaseHold();
    final float veil0 = veil.getAlpha(), x0 = media.getTranslationX(), y0 = media.getTranslationY(), scale0 = media.getScaleX(), alpha0 = media.getAlpha();
    final float card0 = card != null ? card.getTranslationY() : 0f;
    final boolean back = !sent && findCell();
    fly(OUT_MS, a -> {
      final float t = a.getAnimatedFraction(), f = PopupLayout.TGX101_OUT_CURVE.getInterpolation(t);
      veil.setAlpha(veil0 * (1f - f));
      if (back) {
        place(mix(x0, cellX, f), mix(y0, cellY, f), mix(scale0, cellScale, f), alpha0 * Math.min(1f, (1f - f) * 2.5f)); // melts over its cell
      } else {
        place(x0, y0, mix(scale0, scale0 * .8f, f), alpha0 * (1f - f));
      }
      if (card != null) card.setTranslationY(mix(card0, Math.max(card0, cardWay()), f));
    }, popup::onCustomHideAnimationComplete);
    return true;
  }

  @Override
  public void performDestroy () {
    stopFlight();
    releaseHold();
    source = null;
    media.destroy();
  }

  /** The sticker or the GIF itself, filling the view */
  private static final class Media extends View {
    final boolean isGif;
    final int width, height;
    private final ImageReceiver preview, image;
    private final GifReceiver gif;
    private final @Nullable TGStickerObj sticker;
    private @Nullable GifFile playing;
    private @Nullable Path contour;

    Media (Context context, TGStickerObj sticker) {
      this(context, sticker, false, sticker.getWidth(), sticker.getHeight(), sticker.getImage(), sticker.isAnimated() ? null : sticker.getFullImage(), sticker.isAnimated() ? sticker.getFullAnimation() : null);
    }

    Media (Context context, TGGif gif) {
      this(context, null, true, gif.width(), gif.height(), gif.getImage(), null, gif.getGif());
    }

    private Media (Context context, @Nullable TGStickerObj sticker, boolean isGif, int width, int height, @Nullable ImageFile previewFile, @Nullable ImageFile imageFile, @Nullable GifFile gifFile) {
      super(context);
      this.sticker = sticker;
      this.isGif = isGif;
      this.width = width > 0 ? width : 512;
      this.height = height > 0 ? height : 512;
      final int radius = isGif ? Screen.dp(14f) : 0;
      preview = new ImageReceiver(this, radius);
      image = new ImageReceiver(this, 0);
      gif = new GifReceiver(this);
      gif.setRadius(radius);
      playing = gifFile;
      if (gifFile != null) GifActor.addFreezeReason(gifFile, true); // it alone plays while the question is up, as in the hold preview
      preview.requestFile(previewFile);
      image.requestFile(imageFile);
      gif.requestFile(gifFile);
      if (sticker != null && sticker.needThemedColorFilter()) {
        preview.setThemedPorterDuffColorId(ColorId.iconActive);
        image.setThemedPorterDuffColorId(ColorId.iconActive);
        gif.setThemedPorterDuffColorId(ColorId.iconActive);
      }
    }

    @Override
    protected void onSizeChanged (int w, int h, int oldw, int oldh) {
      super.onSizeChanged(w, h, oldw, oldh);
      contour = sticker != null ? sticker.getContour(w, h) : null;
      preview.setBounds(0, 0, w, h);
      image.setBounds(0, 0, w, h);
      gif.setBounds(0, 0, w, h);
    }

    @Override
    protected void onDraw (Canvas c) {
      final boolean plays = playing != null;
      if (plays ? gif.needPlaceholder() : image.needPlaceholder()) {
        if (preview.needPlaceholder()) {
          if (isGif) preview.drawPlaceholder(c); else preview.drawPlaceholderContour(c, contour);
        }
        preview.draw(c);
      }
      if (plays) gif.draw(c); else image.draw(c);
    }

    void destroy () {
      preview.clear();
      image.clear();
      gif.clear();
      if (playing != null) {
        GifActor.addFreezeReason(playing, false);
        playing = null;
      }
    }
  }
}
