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
 * File created on 28/01/2017
 */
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
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageFileLocal;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.ImageVideoThumbFile;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.gif.GifActor;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.MessageEditMediaPending;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.DrawableProvider;
import org.thunderdog.challegram.widget.FileProgressComponent;
import org.thunderdog.challegram.widget.SimplestCheckBox;

import java.util.concurrent.atomic.AtomicBoolean;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class MediaWrapper implements FileProgressComponent.SimpleListener, FileProgressComponent.FallbackFileProvider {
  public interface OnClickListener {
    boolean onClick (View view, MediaWrapper wrapper);
  }

  private int lastLeft, lastTop, lastRadius;
  protected int cellRight;
  protected int cellBottom;

  protected int cellWidth;
  protected int cellHeight;

  private final Tdlib tdlib;

  private @Nullable TdApi.Photo photo;
  private boolean isPhotoWebp;
  private @Nullable TdApi.PhotoSize previewSize, targetSize;

  private @Nullable TdApi.Animation animation;

  private @Nullable TdApi.Video video;

  private @Nullable TdApi.File targetFile;
  private @Nullable ImageFile targetImageFile;
  private @Nullable GifFile targetGifFile;

  private @Nullable ImageFile miniThumbnail;
  private @Nullable ImageFile previewFile;

  protected int contentWidth;
  protected int contentHeight;

  protected Path path;
  protected final FileProgressComponent fileProgress;
  protected final RectF durationRect = new RectF();

  private long sourceMessageId;
  private @Nullable TGMessage source;

  private @Nullable OnClickListener onClickListener;
  private final boolean useHotStuff;
  private boolean revealOnTap;
  private final BoolAnimator spoilerOverlayVisible = new BoolAnimator(0, (id, factor, fraction, callee) -> {
    if (source != null) {
      source.postInvalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private boolean hideLoader;

  private final BoolAnimator downloadedAnimator = new BoolAnimator(0, (id, factor, fraction, callee) -> {
    if (source != null) {
      source.postInvalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 230l);

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.MessagePhoto photo, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, photo.photo, chatId, messageId, source, useHotStuff, false);
    setRevealOnTap(photo.hasSpoiler);
    if (photo instanceof Tgx101Stars.PaidPhoto) {
      tgx101Paid = (Tgx101Stars.PaidPhoto) photo;
      if (tgx101Paid.locked()) {
        contentWidth = ((Tgx101Stars.PaidPhoto) photo).lockedWidth;
        contentHeight = ((Tgx101Stars.PaidPhoto) photo).lockedHeight;
        setHideLoader(true); // there is no file to load
      }
    }
  }

  private @Nullable Tgx101Stars.PaidContent tgx101Paid;
  private static @Nullable Drawable tgx101PaidStar;

  /** Not bought: «Unlock for ★ 50» in the middle; bought or own: «★ 50» in the corner */
  private void tgx101DrawPrice (Canvas c, int left, int top, int right, int bottom, float alpha) {
    if (tgx101Paid == null || alpha <= 0f) return;
    final boolean locked = tgx101Paid.locked();
    final String count = org.thunderdog.challegram.tool.Strings.buildCounter(tgx101Paid.stars());
    String before = "", after = "";
    if (locked) {
      String[] words = org.thunderdog.challegram.core.Lang.getString(org.thunderdog.challegram.R.string.PaidMediaUnlock, "\n").split("\n", 2);
      before = words[0];
      after = words.length > 1 ? words[1] : "";
    }
    final Paint paint = Paints.getMediumTextPaint(locked ? 15f : 13f, 0xffffffff, false);
    final int star = Screen.dp(locked ? 20f : 16f), gap = Screen.dp(4f), side = Screen.dp(locked ? 18f : 8f), height = Screen.dp(locked ? 44f : 26f);
    float countWidth = paint.measureText(count);
    float width = side * 2 + paint.measureText(before) + star + gap + countWidth + paint.measureText(after);
    if (locked && width > right - left - Screen.dp(12f)) { // a narrow one: the price alone
      before = after = "";
      width = side * 2 + star + gap + countWidth;
    }
    final float x = locked ? (left + right - width) / 2f : left + Screen.dp(8f);
    final float y = locked ? (top + bottom - height) / 2f : top + Screen.dp(8f);
    RectF rect = Paints.getRectF();
    rect.set(x, y, x + width, y + height);
    c.drawRoundRect(rect, height / 2f, height / 2f, Paints.fillingPaint(ColorUtils.alphaColor(alpha, locked ? 0xaa000000 : 0x80000000)));
    paint.setAlpha(Math.round(255 * alpha));
    final float base = y + height / 2f - (paint.ascent() + paint.descent()) / 2f;
    float at = x + side;
    c.drawText(before, at, base, paint);
    at += paint.measureText(before);
    if (tgx101PaidStar == null) {
      Drawable d = org.thunderdog.challegram.tool.Drawables.get(org.thunderdog.challegram.R.drawable.baseline_star_24);
      if (d != null) {
        tgx101PaidStar = d.mutate();
        tgx101PaidStar.setColorFilter(new android.graphics.PorterDuffColorFilter(Tgx101Stars.GOLD, android.graphics.PorterDuff.Mode.SRC_IN));
      }
    }
    if (tgx101PaidStar != null) {
      int starTop = Math.round(y + (height - star) / 2f);
      tgx101PaidStar.setBounds((int) at, starTop, (int) at + star, starTop + star);
      tgx101PaidStar.setAlpha(Math.round(255 * alpha));
      tgx101PaidStar.draw(c);
    }
    at += star + gap;
    c.drawText(count, at, base, paint);
    c.drawText(after, at + countWidth, base, paint);
    paint.setAlpha(255);
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Photo photo, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, photo, chatId, messageId, source, useHotStuff, false);
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Photo photo, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff, boolean isWebp) {
    this(context, tdlib, photo, chatId, messageId, source, useHotStuff, isWebp, null);
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Photo photo, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff, boolean isWebp, @Nullable EmbeddedService nativeEmbed) {
    this.tdlib = tdlib;
    this.source = source;
    this.sourceMessageId = messageId;
    this.useHotStuff = useHotStuff;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      this.path = new Path();
    }

    this.fileProgress = new FileProgressComponent(context, tdlib, TdlibFilesManager.DOWNLOAD_FLAG_PHOTO, !isHot(), chatId, messageId);
    this.fileProgress.setSimpleListener(this);
    this.fileProgress.setFallbackFileProvider(this);

    setNativeEmbed(nativeEmbed, false);

    if (isHot() && source != null) {
      fileProgress.setDownloadedIconRes(source.isHotDone() ? R.drawable.baseline_check_24 : R.drawable.deproko_baseline_whatshot_24);
      if (source.isHotTimerStarted() && !source.isOutgoing()) {
        fileProgress.setHideDownloadedIcon(true);
      }
    }

    setPhoto(messageId, photo, isWebp);
  }

  public void setNativeEmbed (EmbeddedService nativeEmbed, boolean animated) {
    if (nativeEmbed != null) {
      this.nativeEmbed = nativeEmbed;
      int iconRes = nativeEmbed.getIcon();
      if (iconRes != 0) {
        this.embedIcon = ResourcesCompat.getDrawable(UI.getResources(), iconRes, null);
      }
      this.fileProgress.setDownloadedIconRes(FileProgressComponent.PLAY_ICON);
      this.fileProgress.setPausedIconRes(FileProgressComponent.PLAY_ICON);
      this.fileProgress.setIgnoreLoaderClicks(true);
    }
  }

  public long getSourceMessageId () {
    return sourceMessageId;
  }

  public void setHideLoader (boolean hideLoader) {
    this.hideLoader = hideLoader;
    fileProgress.setIgnoreLoaderClicks(hideLoader);
  }

  private boolean isSafeToStream (TGMessage source) {
    if (source == null) return false; // TODO: PageBlockMedia support&rendering
    return !source.isSecretChat() && !source.isHot();
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Document document, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, new TdApi.Video(0, document.thumbnail.width, document.thumbnail.height, document.fileName, document.mimeType, false, true, document.minithumbnail, document.thumbnail, document.document), null, chatId, messageId, source, useHotStuff);
  }

  private void setVideoStreamingUi (boolean value) {
    boolean oldValue = this.fileProgress.isVideoStreaming();

    if (oldValue != value) {
      this.fileProgress.setIgnoreLoaderClicks(value);
      this.fileProgress.setVideoStreaming(value);

      if (value) {
        this.fileProgress.setHideDownloadedIcon(true);
        this.fileProgress.setDownloadedIconRes(FileProgressComponent.PLAY_ICON);
        this.fileProgress.setPausedIconRes(R.drawable.baseline_cloud_download_24);
      } else {
        this.fileProgress.setHideDownloadedIcon(source != null && source.isHotTimerStarted() && !source.isOutgoing());
        this.fileProgress.setDownloadedIconRes(isHot() ? (source != null && source.isHotDone() ? R.drawable.baseline_check_24 : R.drawable.deproko_baseline_whatshot_24) : FileProgressComponent.PLAY_ICON);
        this.fileProgress.setPausedIconRes(R.drawable.baseline_file_download_24);
      }

      if (source != null && !source.isSecretChat() && Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) {
        this.downloadedAnimator.setValue(this.fileProgress.isDownloaded() && !this.fileProgress.isFailed(), false); // TGx101: one that failed to send keeps its «send again», though its file is here
      }

      this.fileProgress.vsLayout();
    }
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.MessageVideo video, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, video.video, video.cover, chatId, messageId, source, useHotStuff);
    setRevealOnTap(video.hasSpoiler);
    if (video instanceof Tgx101Stars.PaidVideo) tgx101Paid = (Tgx101Stars.PaidVideo) video;
    tgx101SetInlineVideo(chatId, messageId, video);
  }

  // (user 2026-10-30 «почему видео не воспроизводится автоматически в каналах, в газете ок»): a channel's single video
  // up to 20 MB plays by itself without sound in its post, as in the feed — by the channel's autoplay rule (MagiX →
  // «Каналы»); a tap opens it as before
  private static final long TGX101_INLINE_MAX_BYTES = 20L * 1024 * 1024;
  private boolean tgx101InlineVideo;

  private void tgx101SetInlineVideo (long chatId, long messageId, TdApi.MessageVideo content) {
    // (user 2026-10-31 «да. там тоже»): groups and personal chats too, not only channels
    if (source == null || source.isSecretChat() || content.hasSpoiler || isHot()) return;
    TdApi.Message message = source.getMessage(messageId);
    if (message == null || message.mediaAlbumId != 0) return;
    long size = Math.max(content.video.video.size, content.video.video.expectedSize);
    if (size <= 0 || size > TGX101_INLINE_MAX_BYTES) return;
    // the autoplay rule is asked each time the post is shown (requestGif), not once here — a post made under «Nowhere»
    // stayed still after the rule became «Everywhere», while the feed, asking each time, played (user 2026-10-31)
    tgx101InlineVideo = true;
    tgx101ChatId = chatId;
    targetGifFile = new GifFile(tdlib, content.video.video, GifFile.TYPE_MPEG4);
    targetGifFile.setScaleType(ImageFile.CENTER_CROP);
    if (Math.max(content.video.width, content.video.height) > 1280) targetGifFile.setRequestedSize(1280);
  }

  private long tgx101ChatId;

  /** Loaded already, or the chat's own rules / the auto-download settings let it load by itself */
  public static boolean tgx101MayLoad (Tdlib tdlib, long chatId, @Nullable TdApi.File file, int fileType) {
    if (file == null) return false;
    if (TD.isFileLoaded(file)) return true;
    Boolean own = org.thunderdog.challegram.data.Tgx101ChatMedia.download(tdlib, chatId, fileType, Math.max(file.size, file.expectedSize));
    if (own != null) return own;
    return tdlib.files().canAutomaticallyDownload(file, fileType, tdlib.chatType(chatId));
  }
  private Boolean tgx101LoggedPlay;

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Video video, @Nullable TdApi.Photo cover, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this.tdlib = tdlib;
    this.source = source;
    this.sourceMessageId = messageId;
    this.useHotStuff = useHotStuff;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      this.path = new Path();
    }

    this.fileProgress = new FileProgressComponent(context, tdlib, TdlibFilesManager.DOWNLOAD_FLAG_VIDEO, !isHot(), chatId, messageId);
    this.fileProgress.setDownloadedIconRes(isHot() ? (source != null && source.isHotDone() ? R.drawable.baseline_check_24 : R.drawable.deproko_baseline_whatshot_24) : FileProgressComponent.PLAY_ICON);
    this.fileProgress.setSimpleListener(this);

    if (source != null && source.isHotTimerStarted() && !source.isOutgoing()) {
      fileProgress.setHideDownloadedIcon(true);
    }

    setVideo(messageId, video, cover);
  }

  private void setVideo (long messageId, TdApi.Video video, @Nullable TdApi.Photo cover) {
    this.video = video;

    if ((video.width == 0 || video.height == 0) && video.thumbnail != null) {
      video.width = video.thumbnail.width;
      video.height = video.thumbnail.height;
    }

    /*if (video.thumbnail != null && (video.width <= video.height) != (video.thumbnail.width <= video.thumbnail.height)) {
      int temp = video.width;
      video.width = video.height;
      video.height = temp;
    }*/

    this.targetFile = video.video;

    if (!ignoreUpcomingContentUpdate()) {
      if (cover != null) {
        TdApi.PhotoSize previewSize = MediaWrapper.buildPreviewSize(cover.sizes);
        TdApi.PhotoSize targetSize = MediaWrapper.buildTargetFile(cover.sizes, previewSize);
        setPreviewSize(cover.minithumbnail, targetSize);
      } else {
        setPreviewFile(video.minithumbnail, video.thumbnail);
        this.targetImageFile = createThumbFile(tdlib, video.video);
        this.targetImageFile.setScaleType(ImageFile.CENTER_CROP);
      }
    }

    this.contentWidth = video.width;
    this.contentHeight = video.height;

    if (contentWidth == 0 || contentHeight == 0) {
      contentWidth = contentHeight = Screen.dp(100f);
    }

    updateVideoStreamingState();

    this.fileProgress.setFile(video.video, source != null ? source.getMessage(messageId) : null);

    if (source != null && !source.isSecretChat() && Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) {
      this.downloadedAnimator.setValue(this.fileProgress.isDownloaded() && !this.fileProgress.isFailed(), false); // TGx101: one that failed to send keeps its «send again», though its file is here
    }

    updateDuration();
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.MessageAnimation animation, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, animation.animation, chatId, messageId, source, useHotStuff, false, false, null);
    setRevealOnTap(animation.hasSpoiler);
  }

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Animation animation, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff) {
    this(context, tdlib, animation, chatId, messageId, source, useHotStuff, false, false, null);
  }

  private boolean forceNoAutoPlay;

  public MediaWrapper (BaseActivity context, Tdlib tdlib, @NonNull TdApi.Animation animation, long chatId, long messageId, @Nullable TGMessage source, boolean useHotStuff, boolean customAutoplay, boolean noAutoplay, EmbeddedService nativeEmbed) {
    this.tdlib = tdlib;
    this.useHotStuff = useHotStuff;
    this.source = source;
    this.sourceMessageId = messageId;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
      this.path = new Path();
    }

    this.fileProgress = new FileProgressComponent(context, tdlib, TdlibFilesManager.DOWNLOAD_FLAG_GIF, true, chatId, messageId);
    this.fileProgress.setSimpleListener(this);
    setNativeEmbed(nativeEmbed, true);
    if (isHot()) {
      fileProgress.setDownloadedIconRes(R.drawable.deproko_baseline_whatshot_24);
    } else if ((customAutoplay && noAutoplay) || (!customAutoplay && !org.thunderdog.challegram.data.Tgx101ChatMedia.autoplay(tdlib, chatId))) {
      this.forceNoAutoPlay = true;
      this.fileProgress.setDownloadedIconRes(R.drawable.deproko_baseline_gif_24);
    }

    setAnimation(messageId, animation);
  }

  private void setAnimation (long messageId, TdApi.Animation animation) {
    this.animation = animation;

    setPreviewFile(animation.minithumbnail, animation.thumbnail);
    this.targetFile = animation.animation;

    this.targetGifFile = new GifFile(tdlib, animation);
    this.targetGifFile.setScaleType(ImageFile.CENTER_CROP);
    if (Math.max(animation.width, animation.height) > 1280) {
      this.targetGifFile.setRequestedSize(1280);
    }
    if (forceNoAutoPlay) {
      this.targetGifFile.setIsStill(true);
    } else if (source != null && !source.isSecretChat() && !isHot()) {
      // (user 2026-10-31: a screen recording without sound, sent as a GIF, stood still with no ▶ in a group): an
      // animation up to 20 MB loads and plays by itself, as a video does — not only once the auto-download got it
      long size = Math.max(animation.animation.size, animation.animation.expectedSize);
      if (size > 0 && size <= TGX101_INLINE_MAX_BYTES) {
        tgx101InlineVideo = true;
        tgx101ChatId = source.getChatId();
      }
    }

    this.contentWidth = animation.width;
    this.contentHeight = animation.height;

    if (contentWidth == 0 || contentHeight == 0) {
      contentWidth = contentHeight = Screen.dp(100f);
    }
    this.fileProgress.setFile(targetFile, source != null ? source.getMessage(messageId) : null);
    updateDuration();
  }

  public static MediaWrapper valueOf (BaseActivity context, Tdlib tdlib, @Nullable TGMessage source, @NonNull MessageEditMediaPending pending) {
    if (pending.isPhoto()) {
      return new MediaWrapper(context, tdlib, pending.getPhoto(), pending.chatId, pending.messageId, source, false, pending.isWebp(), null);
    }
    if (pending.isVideo()) {
      return new MediaWrapper(context, tdlib, pending.getVideo(), pending.getVideoCover(), pending.chatId, pending.messageId, source, false);
    }
    if (pending.isAnimation()) {
      return new MediaWrapper(context, tdlib, pending.getAnimation(), pending.chatId, pending.messageId, source, false, false, false, null);
    }
    throw new IllegalArgumentException();
  }

  public void setOnClickListener (@Nullable OnClickListener onClickListener) {
    this.onClickListener = onClickListener;
  }

  public void resetState () {
    spoilerOverlayVisible.forceValue(revealOnTap, revealOnTap ? 1f : 0f);
  }

  public void setRevealOnTap (boolean revealOnTap) {
    if (this.revealOnTap != revealOnTap) {
      this.revealOnTap = revealOnTap;
      updateRevealOnTap();
    }
  }

  private void updateRevealOnTap () {
    spoilerOverlayVisible.setValue(this.revealOnTap && !(source != null && source.isNotSent()), source != null && source.needAnimateChanges());
    updateIgnoreLoaderClicks();
  }

  private void updateIgnoreLoaderClicks () {
    fileProgress.setIgnoreLoaderClicks(spoilerOverlayVisible.getValue() || this.fileProgress.isVideoStreaming() || hideLoader);
  }

  // TGx101 (posts made of blocks): a picture whose shape differs from its place is shown whole, its own blurred copy around it
  private boolean tgx101Whole;

  public void tgx101SetWhole (boolean whole) {
    this.tgx101Whole = whole;
  }

  /** its spoiler isn't lifted yet */
  public boolean tgx101HasSpoiler () {
    return revealOnTap && spoilerOverlayVisible.getValue();
  }

  private RectF tgx101WholeRect (int left, int top, int right, int bottom) {
    float scale = Math.min((float) (right - left) / contentWidth, (float) (bottom - top) / contentHeight);
    float width = contentWidth * scale, height = contentHeight * scale, cx = (left + right) / 2f, cy = (top + bottom) / 2f;
    RectF rect = new RectF();
    rect.set(Math.round(cx - width / 2f), Math.round(cy - height / 2f), Math.round(cx + width / 2f), Math.round(cy + height / 2f));
    return rect;
  }

  public void setNoRoundedCorners () {
    this.path = null;
  }

  public boolean isVideo () {
    return video != null;
  }

  public boolean isPhoto () {
    return photo != null;
  }

  public boolean isGif () {
    return animation != null;
  }

  // Stub

  // private static final boolean USE_STATIC_STUB = false;

  // private static TdApi.Photo stubPhoto;

  /*public static TdApi.Photo getStubPhoto () {
    return stubPhoto;
  }*/

  public void loadStubPhoto (final String query) {
   /* if (USE_STATIC_STUB) {
      String previewPersistentFile = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/66/Agasthiyamalai_range_and_Tirunelveli_rainshadow.jpg/193px-Agasthiyamalai_range_and_Tirunelveli_rainshadow.jpg";
      String persistentFile = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/66/Agasthiyamalai_range_and_Tirunelveli_rainshadow.jpg/640px-Agasthiyamalai_range_and_Tirunelveli_rainshadow.jpg";

      this.previewFile = new ImageFilePersistent(previewPersistentFile, new TdApi.FileTypeThumb());
      this.previewFile.setScaleType(ImageFile.CENTER_CROP);

      this.targetImageFile = new ImageFilePersistent(persistentFile, new TdApi.FileTypePhoto());
      this.targetImageFile.setScaleType(ImageFile.CENTER_CROP);

      if (!fileProgress.isLoaded()) {
        fileProgress.setCurrentState(TGDownloadManager.STATE_IN_PROGRESS, false);
      }
      TG.getClientInstance().send(new TdApi.GetFilePersistent(persistentFile, new TdApi.FileTypePhoto()), new Client.ResultHandler() {
        @Override
        public void onResult (TdApi.TLObject object) {
          if (object.getConstructor() == TdApi.File.CONSTRUCTOR) {
            final TdApi.File file = (TdApi.File) object;
            TGDataManager.runOnUiThread(new Runnable() {
              @Override
              public void run () {
                if (!destroyed) {
                  fileProgress.setFile(targetFile = file);
                  fileProgress.downloadIfNeeded();
                }
              }
            });
          }
        }
      });
    } else {*/
      fileProgress.setCurrentState(TdlibFilesManager.STATE_IN_PROGRESS, false);
      getStubPhoto(tdlib.getPhotoSearchBotUsername(), query);
    // }
  }

  private void getStubPhoto (String username, String query) {
    tdlib.client().send(new TdApi.SearchPublicChat(username), object -> {
      if (object.getConstructor() == TdApi.Chat.CONSTRUCTOR && !destroyed) {
        TdApi.Chat chat = tdlib.objectToChat(object);
        tdlib.client().send(new TdApi.GetInlineQueryResults(TD.getUserId(chat.type), chat.id, null, query, null), object1 -> {
          if (object1.getConstructor() == TdApi.InlineQueryResults.CONSTRUCTOR && !destroyed) {
            TdApi.InlineQueryResults results = (TdApi.InlineQueryResults) object1;
            if (results.results.length > 0) {
              int random = (int) (Math.random() * (double) (results.results.length - 1));
              TdApi.InlineQueryResult result = results.results[random];
              if (result.getConstructor() == TdApi.InlineQueryResultPhoto.CONSTRUCTOR) {
                final TdApi.InlineQueryResultPhoto photo = (TdApi.InlineQueryResultPhoto) result;
                tdlib.ui().post(() -> {
                  if (!destroyed) {
                    setPhoto(0, photo.photo, false);
                    fileProgress.invalidateContent();
                    fileProgress.downloadIfNeeded();
                  }
                });
              }
            } else if (!StringUtils.equalsOrBothEmpty(username, "pic")) {
              getStubPhoto("pic", query);
            }
          }
        });
      }
    });
  }

  // Photo

  private static final float MAX_HEIGHT_FACTOR = 1.7f;
  public static final int MAX_BITMAP_SIZE = 1024;

  public static boolean applyMaxSize (ImageFile file, TdApi.PhotoSize size) {
    return applyMaxSize(file, size.width, size.height);
  }

  public static boolean applyMaxSize (ImageFile file, int width, int height) {
    if (file != null) {
      if (Math.max(width, height) > MAX_BITMAP_SIZE) {
        file.setSize(MAX_BITMAP_SIZE);
        return true;
      }
    }
    return false;
  }

  public static @Nullable TdApi.PhotoSize pickDisplaySize (Tdlib tdlib, TdApi.PhotoSize[] sizes, long chatId) {
    TdApi.PhotoSize previewSize = MediaWrapper.buildPreviewSize(sizes);
    TdApi.PhotoSize targetSize = MediaWrapper.buildTargetFile(sizes, previewSize);
    if (targetSize != null && (TD.isFileLoaded(targetSize.photo) || tdlib.files().canAutomaticallyDownload(targetSize.photo, TdlibFilesManager.DOWNLOAD_FLAG_PHOTO, tdlib.chatType(chatId)))) {
      return targetSize;
    } else {
      return previewSize;
    }
  }

  public static @Nullable TdApi.File pickDisplaySizeFile (Tdlib tdlib, TdApi.Photo photo, long chatId) {
    TdApi.PhotoSize size = pickDisplaySize(tdlib, photo.sizes, chatId);
    return size != null ? size.photo : null;
  }

  public static @Nullable TdApi.PhotoSize buildTargetFile (TdApi.Photo photo) {
    TdApi.PhotoSize smallest = buildPreviewSize(photo.sizes);
    return buildTargetFile(photo.sizes, smallest);
  }

  public static int getWidth (TdApi.Photo photo, TdApi.PhotoSize targetSize) {
    if (targetSize != null)
      return targetSize.width;
    TdApi.PhotoSize biggestSize = Td.findBiggest(photo);
    if (biggestSize != null)
      return biggestSize.width;
    return 0;
  }

  public static int getHeight (TdApi.Photo photo, TdApi.PhotoSize targetSize) {
    if (targetSize != null)
      return targetSize.height;
    TdApi.PhotoSize biggestSize = Td.findBiggest(photo);
    if (biggestSize != null)
      return biggestSize.height;
    return 0;
  }

  public static @Nullable TdApi.PhotoSize buildTargetFile (TdApi.Photo photo, TdApi.PhotoSize previewSize) {
    return photo != null ? buildTargetFile(photo.sizes, previewSize) : null;
  }

  public static @Nullable TdApi.PhotoSize buildTargetFile (TdApi.PhotoSize[] sizes, TdApi.PhotoSize previewSize) {
    if (sizes == null)
      return null;
    if (sizes.length == 1) {
      return previewSize == null || previewSize.photo.id != sizes[0].photo.id ? sizes[0] : null;
    }
    TdApi.PhotoSize size = TD.findPhotoSize(sizes, "i");
    if (size != null && (size.photo.local.canBeDownloaded || TD.isFileLoadedAndExists(size.photo)) && (previewSize == null || previewSize.photo.id != size.photo.id)) {
      return size;
    }
    TdApi.PhotoSize biggestLoadedSize = null;
    for (TdApi.PhotoSize photoSize : sizes) {
      if (previewSize != null && photoSize.photo.id == previewSize.photo.id)
        continue;
      if (biggestLoadedSize != null && Math.max(biggestLoadedSize.width, biggestLoadedSize.height) > Math.max(photoSize.width, photoSize.height))
        continue;
      if (TD.isFileLoadedAndExists(photoSize.photo))
        biggestLoadedSize = photoSize;
    }
    if (biggestLoadedSize != null && Td.findSmallest(sizes).photo.id != biggestLoadedSize.photo.id)
      return biggestLoadedSize;
    int maxWidth = TGMessage.getEstimatedContentMaxWidth();
    int maxHeight = (int) ((float) maxWidth * MAX_HEIGHT_FACTOR);
    return TD.findPhotoSize(sizes, maxWidth, maxHeight, previewSize != null ? previewSize.photo.id : 0, "i");
  }

  public static TdApi.PhotoSize buildPreviewSize (TdApi.Photo photo) {
    return photo  != null ? buildPreviewSize(photo.sizes) : null;
  }

  public static TdApi.PhotoSize buildPreviewSize (TdApi.PhotoSize[] sizes) {
    TdApi.PhotoSize size = TD.findPhotoSize(sizes, "t");
    if (size != null && (size.photo.local.canBeDownloaded || TD.isFileLoadedAndExists(size.photo))) {
      return size;
    }
    TdApi.PhotoSize smallest = null;
    boolean hasOtherSizes = false;
    for (TdApi.PhotoSize photoSize : sizes) {
      if (smallest == null || Math.max(photoSize.width, photoSize.height) < Math.max(smallest.width, smallest.height)) {
        smallest = photoSize;
      } else if (!hasOtherSizes && smallest.photo.id != photoSize.photo.id) {
        hasOtherSizes = true;
      }
    }
    if (hasOtherSizes && Math.max(smallest.width, smallest.height) <= 90) {
      return smallest;
    }
    return null;
  }

  public static ImageVideoThumbFile createThumbFile (Tdlib tdlib, TdApi.File file) {
    int maxWidth = TGMessage.getEstimatedContentMaxWidth();
    int maxHeight = (int) ((float) maxWidth * MAX_HEIGHT_FACTOR);
    ImageVideoThumbFile thumb = new ImageVideoThumbFile(tdlib, file);
    thumb.setMaxSize(maxWidth, maxHeight);
    thumb.setFrameTimeUs(0);
    return thumb;
  }

  private void setPhotoSilently (TdApi.Photo photo) {
    int i = 0;
    boolean updatedTarget = targetSize == null;
    boolean updatedPreview = previewSize == null;
    for (TdApi.PhotoSize size : photo.sizes) {
      if (previewSize != null && previewSize.photo.id == size.photo.id) {
        previewSize.width = size.width;
        previewSize.height = size.height;
        photo.sizes[i] = previewSize;
        updatedPreview = true;
      }
      if (targetSize != null && targetSize.photo.id == size.photo.id) {
        targetSize.width = size.width;
        targetSize.height = size.height;
        photo.sizes[i] = targetSize;
        updatedTarget = true;
      }
      i++;
    }
    if (updatedTarget && updatedPreview) {
      this.photo = photo;
    }
  }

  private void setPhoto (long messageId, @NonNull TdApi.Photo photo, boolean isWebp) {
    this.photo = photo;
    this.isPhotoWebp = isWebp;

    TdApi.PhotoSize previewSize = buildPreviewSize(photo.sizes);
    TdApi.PhotoSize targetSize = buildTargetFile(photo.sizes, previewSize);
    this.contentWidth = getWidth(photo, targetSize);
    this.contentHeight = getHeight(photo, targetSize);
    if (contentWidth == 0 || contentHeight == 0) {
      contentWidth = contentHeight = Screen.dp(100f);
    }

    if (this.previewSize != null && previewSize != null && isSameContent(this.previewSize.photo, previewSize.photo)) {
      this.previewSize.width = previewSize.width;
      this.previewSize.height = previewSize.height;
      previewSize = this.previewSize;
    }
    if (this.targetSize != null & targetSize != null && isSameContent(this.targetSize.photo, targetSize.photo)) {
      this.targetSize.width = targetSize.width;
      this.targetSize.height = targetSize.height;
      targetSize = this.targetSize;
    }

    setPreviewSize(photo.minithumbnail, previewSize);
    if (setTargetSize(targetSize)) {
      this.fileProgress.setFile(targetSize != null ? targetSize.photo : null, source != null ? source.getMessage(messageId) : null);
    }
  }

  private boolean setTargetSize (@Nullable TdApi.PhotoSize targetSize) {
    if (isSameContent(this.targetFile, targetSize != null ? targetSize.photo : null)) {
      return false;
    }
    if (targetSize != null) {
      this.targetFile = targetSize.photo;
      this.targetImageFile = new ImageFile(tdlib, targetSize.photo);
      this.targetImageFile.setScaleType(ImageFile.CENTER_CROP);
      this.targetImageFile.setNoBlur();
      if (isPhotoWebp) {
        this.targetImageFile.setWebp();
      }
      MediaWrapper.applyMaxSize(targetImageFile, targetSize);
    } else {
      this.targetImageFile = null;
    }
    return true;
  }

  private static boolean isSameContent (TdApi.File a, TdApi.File b) {
    return (a == null && b == null) || (a != null && b != null && ((a.id == b.id) || (a.local != null && b.local != null && StringUtils.equalsOrBothEmpty(a.local.path, b.local.path) && !StringUtils.isEmpty(a.local.path))));
  }

  private void setPreviewSize (TdApi.Minithumbnail minithumbnail, @Nullable TdApi.PhotoSize previewSize) {
    if (!isSameContent(this.previewSize != null ? this.previewSize.photo : null, previewSize != null ? previewSize.photo : null)) {
      this.previewSize = previewSize;
      setPreviewFile(minithumbnail, TD.toThumbnail(previewSize));
    } else if (this.miniThumbnail == null && minithumbnail != null) {
      miniThumbnail = new ImageFileLocal(minithumbnail);
      miniThumbnail.setScaleType(ImageFile.CENTER_CROP);
    }
  }

  private void setPreviewFile (TdApi.Minithumbnail minithumbnail, TdApi.Thumbnail thumbnail) {
    if (minithumbnail != null) {
      miniThumbnail = new ImageFileLocal(minithumbnail);
      miniThumbnail.setScaleType(ImageFile.CENTER_CROP);
    } else {
      miniThumbnail = null;
    }
    final ImageFile previewFile = TD.toImageFile(tdlib, thumbnail);
    if (previewFile != null) {
      previewFile.setScaleType(ImageFile.CENTER_CROP);
      if (isPhotoWebp) {
        previewFile.setWebp();
      }
      if (isHot()) {
        previewFile.setNeedBlur();
        previewFile.setSize(90);
        previewFile.setIsPrivate();
      }
    }
    this.previewFile = previewFile;
  }

  @Override
  public TdApi.File provideFallbackFile (TdApi.File file) {
    if (targetImageFile != null && targetSize != null && StringUtils.equalsOrBothEmpty(targetSize.type, "i") && file.id == targetSize.photo.id) {
      TdApi.PhotoSize previewSize = MediaWrapper.buildPreviewSize(photo);
      if (this.previewSize != null && previewSize != null && this.previewSize.photo.id != previewSize.photo.id) {
        setPreviewSize(photo.minithumbnail, previewSize);
      }
      TdApi.PhotoSize targetSize = MediaWrapper.buildTargetFile(photo, previewSize);
      if (targetSize != null && targetSize.photo.id != file.id) {
        setTargetSize(targetSize);
        return targetSize.photo;
      }

    }
    return null;
  }

  public @NonNull FileProgressComponent getFileProgress () {
    return fileProgress;
  }

  private boolean ignoreUpcomingContentUpdate;

  public void updateMessageId (long oldMessageId, long newMessageId, boolean success) {
    if (this.sourceMessageId == oldMessageId) {
      this.sourceMessageId = newMessageId;
      this.ignoreUpcomingContentUpdate = isVideo();
    }
    getFileProgress().updateMessageId(oldMessageId, newMessageId, success);
    updateDuration();
    updateRevealOnTap();
  }

  public boolean ignoreUpcomingContentUpdate () {
    if (ignoreUpcomingContentUpdate) {
      ignoreUpcomingContentUpdate = false;
      return true;
    }
    return false;
  }

  public @Nullable TdApi.Photo getPhoto () {
    return photo;
  }

  public @Nullable TdApi.Video getVideo () {
    return video;
  }

  public @Nullable TdApi.Animation getAnimation () {
    return animation;
  }

  @Nullable
  public TdApi.File getTargetFile () {
    return targetFile;
  }

  @Nullable
  public ImageFile getTargetImageFile () {
    return targetImageFile;
  }

  @Nullable
  public GifFile getTargetGifFile () {
    return targetGifFile;
  }

  private boolean isHot () {
    return useHotStuff && source != null && source.isHot();
  }

  public boolean showPreview () {
    return true;
  }

  public void requestPreview (DoubleImageReceiver receiver) {
    if (showPreview()) {
      receiver.requestFile(this.miniThumbnail, this.previewFile);
    } else {
      receiver.clear();
    }
  }

  private boolean showImage () {
    return targetImageFile != null && (TD.isFileLoaded(targetFile) && (fileProgress == null || fileProgress.isDownloaded())) && !isHot();
  }

  public void requestImage (ImageReceiver receiver) {
    receiver.requestFile(showImage() ? targetImageFile : null);
  }

  public void requestGif (GifReceiver receiver) {
    if (tgx101InlineVideo) {
      // (user 2026-10-31 «отключение автозагрузки не работает… автозагрузка и автовоспроизведение — разные вещи»): it
      // plays by itself only what is on the phone already or what the auto-download lets load — it never loads it past that
      boolean play = org.thunderdog.challegram.data.Tgx101ChatMedia.autoplay(tdlib, tgx101ChatId) && tgx101MayLoad(tdlib, tgx101ChatId, targetFile, animation != null ? TdlibFilesManager.DOWNLOAD_FLAG_GIF : TdlibFilesManager.DOWNLOAD_FLAG_VIDEO);
      // ▶ (or GIF) stays until the frames are on screen — the drawing hides it then; hidden from the start, a video that
      // hadn't loaded yet showed nothing at all
      if (tgx101LoggedPlay == null || tgx101LoggedPlay != play) {
        tgx101LoggedPlay = play;
        org.thunderdog.challegram.Tgx101Diag.mark("channel video: chat " + tgx101ChatId + " message " + sourceMessageId + " autoplay " + play +
          (animation != null ? ", animation " + animation.mimeType + " type " + targetGifFile.getGifType() + ", loaded " + TD.isFileLoaded(targetFile) : "") +
          " — own " + org.thunderdog.challegram.data.Tgx101ChatMedia.autoplayOf(tdlib, tgx101ChatId) + ", mode " + org.thunderdog.challegram.data.Tgx101ChatMedia.autoplayMode());
      }
      receiver.requestFile(play ? targetGifFile : null); // loads itself, as the feed's
      return;
    }
    receiver.requestFile(targetGifFile != null && TD.isFileLoaded(targetFile) && (fileProgress == null || fileProgress.isDownloaded()) && !isHot() ? targetGifFile : null);
  }

  public boolean needGif () {
    return targetGifFile != null;
  }

  public boolean onTouchEvent (View view, MotionEvent e) {
    return fileProgress.onTouchEvent(view, e);
  }

  public boolean performLongPress (View view) {
    return fileProgress.performLongPress(view);
  }

  public void setViewProvider (@Nullable ViewProvider viewProvider) {
    fileProgress.setViewProvider(viewProvider);
  }

  private FactorAnimator selectionAnimator;

  public void setSelectionAnimator (FactorAnimator selectionAnimator) {
    this.selectionAnimator = selectionAnimator;
  }

  private static final int ROUND_TOP_LEFT = 1;
  private static final int ROUND_TOP_RIGHT = 1 << 1;
  private static final int ROUND_BOTTOM_LEFT = 1 << 2;
  private static final int ROUND_BOTTOM_RIGHT = 1 << 3;

  private static final int ROUND_ALL_CORNERS = ROUND_TOP_LEFT | ROUND_TOP_RIGHT | ROUND_BOTTOM_LEFT | ROUND_BOTTOM_RIGHT;

  private int roundings = ROUND_ALL_CORNERS;

  public void setNeedRound (boolean needTopLeft, boolean needTopRight, boolean needBottomRight, boolean needBottomLeft) {
    int roundings = 0;
    if (needTopLeft) {
      roundings |= ROUND_TOP_LEFT;
    }
    if (needTopRight) {
      roundings |= ROUND_TOP_RIGHT;
    }
    if (needBottomLeft) {
      roundings |= ROUND_BOTTOM_LEFT;
    }
    if (needBottomRight) {
      roundings |= ROUND_BOTTOM_RIGHT;
    }
    if (this.roundings != roundings) {
      this.roundings = roundings;
      layoutPath(lastLeft, lastTop, lastRadius);
    }
  }

  private boolean useBubbles () {
    return source != null ? source.useBubbles() : tdlib.settings().useBubbles();
  }

  private void layoutPath (int startX, int startY, int radius) {
    cellRight = startX + cellWidth;
    cellBottom = startY + cellHeight;

    lastLeft = startX;
    lastTop = startY;

    lastRadius = radius;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null) {
      path.reset();
      RectF rectF = Paints.getRectF();
      rectF.set(lastLeft, lastTop, cellRight, cellBottom);
      int halfRadius = tgx101JournalMedia() ? radius : radius / 2; // «Journal» albums: their outer corners at 10 dp too
      if (tgx101JournalMedia() && source != null && source.tgx101JournalSingleMedia()) {
        // «Journal», a single picture: all four corners round at 10 dp, as in the feed (the corners next to the text were
        // square, the others half the radius)
        DrawAlgorithms.buildPath(path, rectF, radius, radius, radius, radius);
      } else
      DrawAlgorithms.buildPath(path, rectF,
        (roundings & ROUND_TOP_LEFT) != 0 ? halfRadius : 0,
        (roundings & ROUND_TOP_RIGHT) != 0 ? halfRadius : 0,
        (roundings & ROUND_BOTTOM_RIGHT) != 0 ? halfRadius : 0,
        (roundings & ROUND_BOTTOM_LEFT) != 0 ? halfRadius : 0
      );
    }
  }

  /** the corners the picture is cut with, for a frame along its edge */
  public float[] tgx101CornerRadii () {
    boolean cut = path != null && (!(source != null && source.useFullWidth()) || tgx101JournalMedia());
    float r = cut ? getRadius() : 0f;
    float tl = (roundings & ROUND_TOP_LEFT) != 0 ? r : 0f, tr = (roundings & ROUND_TOP_RIGHT) != 0 ? r : 0f;
    float br = (roundings & ROUND_BOTTOM_RIGHT) != 0 ? r : 0f, bl = (roundings & ROUND_BOTTOM_LEFT) != 0 ? r : 0f;
    return new float[] {tl, tl, tr, tr, br, br, bl, bl};
  }

  private int getRadius () {
    if (tgx101JournalMedia()) return Screen.dp(TGX101_JOURNAL_RADIUS);
    return Screen.dp(useBubbles() ? Theme.getBubbleMergeRadius() : Theme.getImageRadius());
  }

  /** «Journal» pictures have the feed's 10 dp corners */
  private static final float TGX101_JOURNAL_RADIUS = 10f;

  /**
   * (user's recording 2026-10-30 14:29): while the viewer shows this video its place was filled with the placeholder
   * whole, so the blurred sides were white all the flight back and popped in on its last frame. Now only the middle,
   * where the video lands, is the placeholder; the blurred sides stay.
   * @return false when this isn't a tall «Journal» video (the caller fills the whole cell)
   */
  public <T extends View & DrawableProvider> boolean tgx101DrawHiddenPlace (T view, Canvas c, int startX, int startY, Receiver preview) {
    if (!tgx101TallWhole()) return false;
    final boolean clipped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null;
    int saveCount = Integer.MIN_VALUE;
    if (clipped) {
      int radius = getRadius();
      if (lastLeft != startX || lastTop != startY || lastRadius != radius) {
        layoutPath(startX, startY, radius);
      }
      saveCount = ViewSupport.clipPath(c, path);
    }
    lastLeft = startX;
    lastTop = startY;
    Receiver back = preview instanceof DoubleImageReceiver ? ((DoubleImageReceiver) preview).getPreview() : preview;
    if (back != null) {
      back.setBounds(startX, startY, startX + cellWidth, startY + cellHeight);
      back.setPaintAlpha(.9f);
      back.draw(c);
      back.restorePaintAlpha();
    }
    int fitWidth = Math.min(cellWidth, Math.round((float) cellHeight * contentWidth / contentHeight));
    int fitLeft = startX + (cellWidth - fitWidth) / 2;
    c.drawRect(fitLeft, startY, fitLeft + fitWidth, startY + cellHeight, Paints.fillingPaint(Theme.getColor(ColorId.placeholder)));
    if (clipped) {
      ViewSupport.restoreClipPath(c, saveCount);
    }
    return true;
  }

  /** «Journal»: a single video taller than 5:4 — shown whole in its 5:4 frame, blurred at the sides */
  private boolean tgx101TallWhole () {
    return (tgx101JournalMedia() || tgx101FeedMedia()) && isVideo() && source.tgx101JournalSingleMedia() && contentWidth > 0 && contentHeight > 0 && (long) contentHeight * 4 > (long) contentWidth * 5;
  }

  /** «Blocks» (2026-11-13): a single incoming video fills the card, a tall one whole in the middle like «Journal» */
  private boolean tgx101FeedMedia () {
    return source != null && source.tgx101Feed() && !source.isOutgoing() && !source.useForward() && source.useBubbles();
  }

  private boolean tgx101JournalMedia () {
    return source != null && source.tgx101Journal() && !source.isOutgoing();
  }

  public int getContentWidth () {
    return contentWidth;
  }

  public int getCellWidth () {
    return cellWidth;
  }

  public int getContentHeight () {
    return contentHeight;
  }

  public int getCellHeight () {
    return cellHeight;
  }

  public int getCellRight () {
    return cellRight;
  }

  public int getCellBottom () {
    return cellBottom;
  }

  public int getCellLeft () {
    return lastLeft;
  }

  public int getCellTop () {
    return lastTop;
  }

  public int getCenterX () {
    return (lastLeft + cellRight) >> 1;
  }

  public int getCenterY () {
    return (lastTop + cellBottom) >> 1;
  }

  public void buildContent (int width, int height) {
    boolean widthChanged = cellWidth != width;
    if (widthChanged || this.cellHeight != height) {
      this.cellWidth = width;
      this.cellHeight = height;
      this.lastLeft = this.lastTop = -1;
      if (widthChanged && !StringUtils.isEmpty(duration)) {
        if (!(isVideo() && !getFileProgress().isLoaded() && getFileProgress().isVideoStreaming())) {
          trimDuration();
        } else {
          trimDoubleDuration(durationAlternative, durationAlternativeWidth);
        }
      }
    }
  }

  public boolean setImageScaling (int size) {
    if (size == 0 && Math.max(contentWidth, contentHeight) > PhotoGenerationInfo.SIZE_LIMIT) {
      // "No scaling" used to mean full size, fine for photos up to 1280px. The sender's own
      // HD photo (2560px, ~20 MB as a bitmap) doesn't fit the image memory cache, gets evicted
      // right after decoding and only the blurred thumbnail stays visible.
      size = PhotoGenerationInfo.SIZE_LIMIT;
    } else {
      size = Math.min(MAX_BITMAP_SIZE, size);
    }
    if (targetImageFile != null && targetImageFile.getSize() != size) {
      targetImageFile.setSize(size);
      return showImage();
    }
    return false;
  }

  // TGx101 (user video 2026-11-10 11:18 «обложка мелькает в конце», «и для чатов»): back from the viewer a video that plays
  // by itself starts again where the viewer left it — until its first frame the viewer's last frame stands in the bubble
  // instead of the cover
  private final org.thunderdog.challegram.mediaview.Tgx101InlineVideo.Hold tgx101Hold = new org.thunderdog.challegram.mediaview.Tgx101InlineVideo.Hold("chat bubble");

  /** the viewer's last frame this bubble stands on now, or null */
  public @Nullable android.graphics.Bitmap tgx101HeldFrame () {
    return video != null ? tgx101Hold.heldFrame(video.video.id) : null;
  }

  // TGx101 (user 2026-11-12 «секунды в превью считаются в реальном времени», as in the reference recording): a video
  // playing by itself in its post counts down what is left of it in the corner — the plain «0:27» there stood still;
  // stopped (or not loaded yet), the corner tells the whole length again
  private int tgx101LiveSeconds = -1;
  private @Nullable String tgx101LiveText;

  private void tgx101LiveDuration (Receiver receiver) {
    if (video == null) return;
    boolean playing = tgx101InlineVideo && receiver instanceof GifReceiver && !receiver.needPlaceholder();
    if (!playing || fileProgress.isFailed() || fileProgress.isLoading() || !fileProgress.isUploadFinished()) {
      if (tgx101LiveSeconds != -1) {
        tgx101LiveSeconds = -1;
        updateDuration(); // the whole length again
      }
      return;
    }
    if (tgx101LiveSeconds == -1 && !(StringUtils.equalsOrBothEmpty(duration, durationShort) && StringUtils.equalsOrBothEmpty(durationTrimmed, Strings.buildDuration(video.duration)))) {
      return; // the corner tells something else (a size, a download) — left as it is
    }
    long at = ((GifReceiver) receiver).tgx101FrameNo();
    if (at < 0) return;
    int left = (int) Math.max(0, Math.min(video.duration, (long) video.duration - at / 1000L));
    if (left == tgx101LiveSeconds && duration == tgx101LiveText) return; // (updateDuration on a file update puts the whole length back)
    tgx101LiveSeconds = left;
    String text = tgx101LiveText = Strings.buildDuration(left);
    int width = (int) U.measureText(text, Paints.whiteMediumPaint(13f, false, true));
    duration = durationShort = durationTrimmed = text;
    durationWidthFull = durationWidthShort = durationWidth = width;
  }

  // the common rules of a video shown by itself in a list (mediaview.Tgx101InlineVideo): after the viewer closed into the
  // bubble, its last frame stands here until the bubble's own video is there, for good if it doesn't play by itself
  private void tgx101DrawHold (View view, Canvas c, Receiver receiver) {
    if (!(receiver instanceof GifReceiver) || video == null) return;
    GifReceiver gif = (GifReceiver) receiver;
    long frameNo = gif.needPlaceholder() ? org.thunderdog.challegram.mediaview.Tgx101InlineVideo.NO_FRAME : gif.tgx101FrameNo();
    android.graphics.Bitmap hold = tgx101Hold.update(video.video.id, frameNo);
    if (hold == null) return;
    org.thunderdog.challegram.mediaview.Tgx101InlineVideo.draw(c, hold, receiver.getLeft(), receiver.getTop(), receiver.getWidth(), receiver.getHeight(), false);
    if (tgx101Hold.needsRedraw()) view.postInvalidateDelayed(32);
  }

  // TGx101 (user 2026-11-16 15:28, chat with a friend: an own photo sent at 15:07 stays an empty plate in the bubble — no
  // picture, no thumbnail) — once per photo: what was asked for and where the files stand, when nothing is drawn for 2 s
  private long tgx101EmptySince;
  private boolean tgx101EmptyReported;

  private void tgx101CheckEmpty (View view, Receiver preview, Receiver receiver) {
    if (tgx101EmptyReported) return;
    boolean empty = (receiver == null || receiver.needPlaceholder()) && (preview == null || preview.needPlaceholder());
    if (!empty) {
      tgx101EmptySince = 0;
      return;
    }
    if (tgx101EmptySince != 0) return;
    final long since = tgx101EmptySince = android.os.SystemClock.uptimeMillis();
    view.postDelayed(() -> {
      if (tgx101EmptyReported || tgx101EmptySince != since) return;
      tgx101EmptyReported = true;
      org.thunderdog.challegram.Tgx101Diag.mark("media in a bubble drawn empty for 2 s: message " + (source != null ? source.getChatId() : 0) + "/" + sourceMessageId
        + " " + (photo != null ? "photo" : video != null ? "video" : animation != null ? "animation" : "other")
        + (source != null ? (source.isOutgoing() ? ", own" : "") + (source.isSending() ? ", sending" : "") + (source.isFailed() ? ", failed" : "") : "")
        + ", target " + tgx101FileState(targetFile) + ", preview size " + (previewSize != null ? tgx101FileState(previewSize.photo) : "none")
        + ", mini " + (miniThumbnail != null) + ", image " + (targetImageFile != null ? targetImageFile.getId() : "none") + ", preview " + (previewFile != null ? previewFile.getId() : "none")
        + ", receivers " + (receiver != null ? receiver.getClass().getSimpleName() : "none") + "/" + (preview != null ? preview.getClass().getSimpleName() : "none")
        + ", cell " + cellWidth + "x" + cellHeight + ", content " + contentWidth + "x" + contentHeight);
    }, 2000);
  }

  private static String tgx101FileState (@Nullable TdApi.File f) {
    if (f == null) return "none";
    boolean exists = f.local.path != null && !f.local.path.isEmpty() && new java.io.File(f.local.path).exists();
    return "#" + f.id + " " + f.size + " B, local " + (f.local.isDownloadingCompleted ? "done" : f.local.isDownloadingActive ? "loading " + f.local.downloadedSize : "no")
      + (f.local.path != null && !f.local.path.isEmpty() ? (exists ? " (file there)" : " (file missing)") : "")
      + ", remote " + (f.remote.isUploadingCompleted ? "uploaded" : f.remote.isUploadingActive ? "uploading " + f.remote.uploadedSize : "no")
      + (f.remote.id != null && !f.remote.id.isEmpty() ? " id" : "");
  }

  // TGx101 (user 2026-11-22: the left photo of an album stayed grey, and the journal had nothing on it): a picture still
  // empty 2 s after it was first drawn says once what it holds and why it may be empty
  private long tgx101GreySince;
  private boolean tgx101GreyNoted;

  // (2026-11-22, third look: nothing was noted while a photo was grey — it went grey later than 2 s after its first draw)
  // any photo / video of a chat that stays empty, see-through or with a recycled bitmap for 2 s in a row is noted, once
  // per such spell, whenever it happens
  private void tgx101NoteEmpty (View view, Receiver preview, Receiver receiver) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    float alpha = receiver.getAlpha(), paintAlpha = receiver.getPaintAlpha();
    android.graphics.Bitmap bmp = receiver instanceof ImageReceiver ? ((ImageReceiver) receiver).getCurrentBitmap() : null;
    boolean badBitmap = receiver instanceof ImageReceiver && !receiver.needPlaceholder() && (bmp == null || bmp.isRecycled());
    boolean shows = !receiver.needPlaceholder() && alpha >= .99f && paintAlpha >= .99f && !badBitmap;
    long now = android.os.SystemClock.uptimeMillis();
    if (shows) {
      tgx101GreySince = 0;
      tgx101GreyNoted = false;
      return;
    }
    if (tgx101GreySince == 0) {
      tgx101GreySince = now;
      if (view != null) view.postInvalidateDelayed(2100); // a grey picture draws no more by itself: one more look then
      return;
    }
    if (tgx101GreyNoted || now - tgx101GreySince < 2000) return;
    tgx101GreyNoted = true;
    TdApi.File f = targetFile;
    String loaded;
    if (receiver instanceof ImageReceiver) {
      ImageFile cur = ((ImageReceiver) receiver).getCurrentFile();
      loaded = cur != null ? cur.getClass().getSimpleName() + " #" + cur.getId() : "nothing asked";
    } else {
      loaded = receiver.getClass().getSimpleName();
    }
    org.thunderdog.challegram.Tgx101Diag.mark("media not shown 2 s: msg " + getSourceMessageId() + " (" + (isVideo() ? "video" : "photo") + "), target " + (targetImageFile != null ? "set" : "none")
      + (f != null ? ", file #" + f.id + " " + f.local.downloadedSize + "/" + f.size + " done " + f.local.isDownloadingCompleted + " active " + f.local.isDownloadingActive
        + " can " + f.local.canBeDownloaded + " path «" + f.local.path + "» exists " + (f.local.path != null && !f.local.path.isEmpty() && new java.io.File(f.local.path).exists()) : ", no file")
      + ", receiver holds " + loaded + ", empty " + receiver.needPlaceholder() + ", alpha " + alpha + ", paint alpha " + paintAlpha
      + ", bitmap " + (bmp == null ? "none" : bmp.isRecycled() ? "recycled" : bmp.getWidth() + "×" + bmp.getHeight())
      + ", bounds " + receiver.getLeft() + "," + receiver.getTop() + "–" + receiver.getRight() + "," + receiver.getBottom()
      + ", preview empty " + preview.needPlaceholder() + ", cell " + cellWidth + "×" + cellHeight);
  }

  public <T extends View & DrawableProvider> void draw (T view, Canvas c, int startX, int startY, Receiver preview, Receiver receiver, float alpha) {
    tgx101NoteEmpty(view, preview, receiver);
    final float selectionFactor = selectionAnimator != null && source != null ? source.getSelectionFactor(selectionAnimator) : 0f;
    // TGx101 (user 2026-10-30, channel Jeteed in «Journal»: square corners while the feed's are round): «Journal» media
    // sit between margins now, so even full-width ones are cut to their own rounded shape
    final boolean clipped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null && (!(source != null && source.useFullWidth()) || tgx101JournalMedia());
    final int saveCount;
    if (clipped) {
      int radius = getRadius();
      if (lastLeft != startX || lastTop != startY || lastRadius != radius) {
        layoutPath(startX, startY, radius);
      }
      saveCount = ViewSupport.clipPath(c, path);
    } else {
      saveCount = Integer.MIN_VALUE;
    }

    int selectionPadding = (int) ((float) Screen.dp(12f) * selectionFactor);

    int cellLeft = lastLeft = startX;
    int cellTop = lastTop = startY;

    int cellRight = cellLeft + cellWidth;
    int cellBottom = cellTop + cellHeight;

    int selectionColor = selectionFactor > 0f ? Theme.chatSelectionColor() : 0;
    int overlayColor = selectionFactor > 0f ? ColorUtils.alphaColor(selectionFactor < .5f ? selectionFactor / .5f : 1f, ColorUtils.compositeColor(source != null ? source.getContentBackgroundColor() : Theme.fillingColor(), selectionColor)) : 0;
    if (selectionPadding > 0) {
      c.drawRect(cellLeft, cellTop, cellRight, cellBottom, Paints.fillingPaint(ColorUtils.alphaColor(alpha, selectionColor)));
      cellLeft += selectionPadding;
      cellTop += selectionPadding;
      cellRight -= selectionPadding;
      cellBottom -= selectionPadding;
    }

    fileProgress.setPaddingCompensation(selectionPadding);
    fileProgress.setBounds(cellLeft, cellTop, cellRight, cellBottom);

    if (tgx101TallWhole()) {
      // (user 2026-10-30, as the feed's «Paper»): a tall video in «Journal» keeps its 5:4 frame and is shown whole in the
      // middle; at the sides its own frame, stretched and blurred (the mini thumbnail is blurred already)
      Receiver back = preview instanceof DoubleImageReceiver ? ((DoubleImageReceiver) preview).getPreview() : preview;
      if (back != null) {
        back.setBounds(cellLeft, cellTop, cellRight, cellBottom);
        back.setPaintAlpha(alpha * .9f); // (user's recording 2026-10-30) at .6 the sides came out washed-out grey on white
        back.draw(c);
        back.restorePaintAlpha();
      }
      int fitWidth = Math.min(cellRight - cellLeft, Math.round((float) (cellBottom - cellTop) * contentWidth / contentHeight));
      int fitLeft = cellLeft + ((cellRight - cellLeft) - fitWidth) / 2;
      DrawAlgorithms.drawReceiver(c, preview, receiver, false, false, fitLeft, cellTop, fitLeft + fitWidth, cellBottom);
    } else if (tgx101Whole && contentWidth > 0 && contentHeight > 0) {
      Receiver back = preview instanceof DoubleImageReceiver ? ((DoubleImageReceiver) preview).getPreview() : preview;
      c.drawRect(cellLeft, cellTop, cellRight, cellBottom, Paints.fillingPaint(ColorUtils.alphaColor(alpha, Theme.getColor(ColorId.placeholder))));
      if (back != null) {
        back.setBounds(cellLeft, cellTop, cellRight, cellBottom);
        back.setPaintAlpha(alpha * .9f);
        back.draw(c);
        back.restorePaintAlpha();
      }
      RectF whole = tgx101WholeRect(cellLeft, cellTop, cellRight, cellBottom);
      DrawAlgorithms.drawReceiver(c, preview, receiver, false, false, (int) whole.left, (int) whole.top, (int) whole.right, (int) whole.bottom);
    } else {
      DrawAlgorithms.drawReceiver(c, preview, receiver, false, true, cellLeft, cellTop, cellRight, cellBottom);
    }
    tgx101DrawHold(view, c, receiver);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101CheckEmpty(view, preview, receiver);
    float spoilerFactor = spoilerOverlayVisible.getFloatValue();
    if (spoilerFactor > 0f) {
      Receiver spoilerReceiver;
      if (preview instanceof DoubleImageReceiver && (animation != null || video != null)) {
        spoilerReceiver = ((DoubleImageReceiver) preview).getPreview();
      } else {
        spoilerReceiver = preview;
      }
      spoilerReceiver.setPaintAlpha(spoilerFactor);
      spoilerReceiver.draw(c);
      spoilerReceiver.restorePaintAlpha();
      int radius = getRadius();
      DrawAlgorithms.drawRoundRect(c,
        BitwiseUtils.hasFlag(roundings, ROUND_TOP_LEFT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_TOP_RIGHT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_BOTTOM_RIGHT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_BOTTOM_LEFT) ? radius : 0,
        cellLeft, cellTop, cellRight, cellBottom,
        Paints.fillingPaint(ColorUtils.alphaColor(spoilerFactor, Theme.getColor(ColorId.spoilerMediaOverlay)))
      );
      DrawAlgorithms.drawParticles(c,
        BitwiseUtils.hasFlag(roundings, ROUND_TOP_LEFT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_TOP_RIGHT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_BOTTOM_RIGHT) ? radius : 0,
        BitwiseUtils.hasFlag(roundings, ROUND_BOTTOM_LEFT) ? radius : 0,
        cellLeft, cellTop, cellRight, cellBottom,
        spoilerFactor
      );
    }
    tgx101DrawPrice(c, cellLeft, cellTop, cellRight, cellBottom, alpha * (1f - selectionFactor));

    if (selectionPadding > 0) {
      cellLeft -= selectionPadding;
      cellTop -= selectionPadding;
      cellRight += selectionPadding;
      cellBottom += selectionPadding;
    }

    if (selectionFactor > 0f) {
      int margin = Screen.dp(14f);
      int x = cellRight - margin;
      int y = cellTop + margin;
      SimplestCheckBox.draw(c, x, y, selectionFactor, null);

      RectF rectF = Paints.getRectF();
      int radius = Screen.dp(11f);
      rectF.set(x - radius, y - radius, x + radius, y + radius);

      float add = 45f;
      c.drawArc(rectF, 225f + add, -(170f + add) * selectionFactor, false, Paints.getOuterCheckPaint(ColorUtils.alphaColor(alpha, overlayColor)));
    }

    if (clipped) {
      ViewSupport.restoreClipPath(c, saveCount);

      if (source != null && roundings != 0) {
        int radius = getRadius();
        TGMessage.drawCornerFixes(c, source, 1f, cellLeft, cellTop, cellRight, cellBottom,
          (roundings & ROUND_TOP_LEFT) != 0 ? radius : 0,
          (roundings & ROUND_TOP_RIGHT) != 0 ? radius : 0,
          (roundings & ROUND_BOTTOM_RIGHT) != 0 ? radius : 0,
          (roundings & ROUND_BOTTOM_LEFT) != 0 ? radius : 0
        );
      }
    }

    float dlFactor = 1f - downloadedAnimator.getFloatValue();
    float durationDx = 0f;
    boolean isStreamingUI = fileProgress.isVideoStreaming() && isVideo();
    boolean isDoubleLine = isStreamingUI && duration != null && durationShort != null;
    if (source != null && source.getCombinedMessageCount() > 2) isDoubleLine = false; // 3+ combines can cause size issues
    boolean isSmallStreamingUI = isStreamingUI && !isDoubleLine;
    boolean needTopOffset = source != null && source.useFullWidth() && source.hasHeader() && source.isChannel() && isVideo() && (source instanceof TGMessageMedia && ((TGMessageMedia) source).isVideoFirstInMosaic(video.video.id)) && source.replyData == null;

    // Log.d("%s %s => [%s, %s, trim: %s] <%s>", isStreamingUI, isDoubleLine, duration, durationShort, durationTrimmed, dlFactor);

    tgx101LiveDuration(receiver);
    RectF actionButtonRect = Paints.getRectF();
    boolean showDuration = !StringUtils.isEmpty(durationTrimmed) && selectionFactor < 1f;

    if (showDuration) {
      // Only if: channel + single item in stack + bubble-less mode

      int fpRadius = !isVideo() || !isDoubleLine ? 0 : downloadedAnimator.isAnimating() ? Screen.dp(FileProgressComponent.DEFAULT_STREAMING_RADIUS) : getFileProgress().getRadius();
      int doubleFpRadius = fpRadius * 2;
      // (user's screenshot 2026-11-09 00:20): a channel's video playing by itself has no stream button (see tgx101Playing
      // below) — its room on the left of the plate stood empty; the plate is as wide as its text then
      int buttonRoom = tgx101InlineVideo && receiver instanceof GifReceiver && !receiver.needPlaceholder() && !(isStreamingUI && !fileProgress.isDownloaded()) ? 0 : doubleFpRadius;

      int pDurationCorners = isDoubleLine ? MathUtils.fromTo(Screen.dp(4f), Screen.dp(12f), dlFactor) : Screen.dp(4f);
      int pDurationTop = cellTop + Screen.dp(8f) + (needTopOffset ? Screen.dp(16f) : 0);
      int pDurationLeft = cellLeft + Screen.dp(12f);
      int pDurationRight = (int) (pDurationLeft + ((durationTrimmed != null && fileProgress.isUploading()) ? durationWidth : MathUtils.fromTo(durationWidthShort, durationWidth, dlFactor)) + ((buttonRoom) * (isStreamingUI ? dlFactor : 1f)) + ((isStreamingUI) ? MathUtils.fromTo(Screen.dp(4f), Screen.dp(buttonRoom == 0 && isDoubleLine ? 6f : isSmallStreamingUI ? 26f : 16f), dlFactor) : Screen.dp(4f)));
      int pDurationBottom = pDurationTop + (isDoubleLine ? MathUtils.fromTo(durationHeight(), (doubleFpRadius) + Screen.dp(8f), dlFactor) : durationHeight());

      float cellCenterX = cellLeft + cellWidth / 2f;
      float cellCenterY = cellTop + cellHeight / 2f;

      int radius = Screen.dp(28f);
      int radiusCloud = Screen.dp(14f);

      actionButtonRect.set(cellCenterX - radius, cellCenterY - radius + (isSmallStreamingUI ? 0 : Screen.dp(6f)), cellCenterX + radius, cellCenterY + radius);
      durationRect.set(pDurationLeft - Screen.dp(4f), pDurationTop, pDurationRight, pDurationBottom);

      //c.drawRect(durationRect, Paints.getPorterDuffPaint(Color.GREEN));
      //c.drawRect(actionButtonRect, Paints.getPorterDuffPaint(Color.RED));

      //if (durationRect.intersects(actionButtonRect.left, actionButtonRect.top, actionButtonRect.right, actionButtonRect.bottom)) {
      //  getFileProgress().setVideoStreamingOptions(needTopOffset, false, FileProgressComponent.STREAMING_UI_MODE_EXTRA_SMALL, durationRect, downloadedAnimator);
      //} else {
        getFileProgress().setVideoStreamingOptions(needTopOffset, false, isSmallStreamingUI ? FileProgressComponent.STREAMING_UI_MODE_SMALL : FileProgressComponent.STREAMING_UI_MODE_LARGE, durationRect, downloadedAnimator);
      //}

      c.drawRoundRect(durationRect, pDurationCorners, pDurationCorners, Paints.fillingPaint(ColorUtils.alphaColor(alpha * (1f - selectionFactor), 0x4c000000)));

      // This is set to fix text visible outside the rounded rect during the animation
      durationRect.right -= pDurationCorners / 2f;

      Paint paint;

      if (isDoubleLine) {
        paint = Paints.getRegularTextPaint(13f, Color.WHITE);
      } else {
        paint = Paints.whiteMediumPaint(13f, false, false);
      }
      int existingAlpha = paint.getAlpha();

      paint.setAlpha((int) (255f * alpha * (1f - selectionFactor)));

      c.save();
      c.clipRect(durationRect);
      if (isDoubleLine) {
        int textBaseline = pDurationLeft + (int) MathUtils.fromTo(0, (durationDx = buttonRoom == 0 ? 0 : buttonRoom + Screen.dp(6f)), dlFactor);
        int textYBaseline = (int) MathUtils.fromTo(pDurationTop + durationOffset(), pDurationTop + (((pDurationTop + doubleFpRadius + Screen.dp(8f)) - pDurationTop) / 2f), dlFactor);
        Paint mediumPaint = Paints.whiteMediumPaint(13f, false, false);
        mediumPaint.setAlpha(paint.getAlpha());
        paint.setAlpha((int) (paint.getAlpha() * dlFactor));
        c.drawText(durationShort, textBaseline, textYBaseline - Screen.dp(4f), mediumPaint);
        c.drawText(duration, textBaseline, textYBaseline + Screen.dp(13f), paint);
      } else {
        float textX = pDurationLeft + (isStreamingUI ? Screen.dp(20f) * dlFactor : 0);
        float textY = pDurationTop - Screen.dp(4f) + durationOffset();
        durationDx = isStreamingUI ? (Screen.dp(20f)) : 0;
        if (!fileProgress.isUploading() && durationShort != null) {
          int paintAlpha = paint.getAlpha();
          paint.setAlpha((int) (paintAlpha * dlFactor));
          c.drawText(duration != null ? duration : durationTrimmed, textX, textY, paint);
          paint.setAlpha((int) (paintAlpha * downloadedAnimator.getFloatValue()));
          c.drawText(durationShort, textX, textY, paint);
        } else if (durationTrimmed != null) {
          c.drawText(durationTrimmed, textX, textY, paint);
        }
      }

      c.restore();
      paint.setAlpha(existingAlpha);
    } else if (isVideo() && Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE) {
      getFileProgress().setVideoStreamingOptions(needTopOffset, true, isSmallStreamingUI ? FileProgressComponent.STREAMING_UI_MODE_SMALL : FileProgressComponent.STREAMING_UI_MODE_LARGE, durationRect, downloadedAnimator);
    }

    if (isSmallStreamingUI) {
      getFileProgress().setPausedIconRes(R.drawable.baseline_cloud_download_16);
    } else if (isStreamingUI) {
      getFileProgress().setPausedIconRes(R.drawable.baseline_cloud_download_24);
    }

    // (user's recording 2026-10-30 16:00 «на видео, которое само играет, не нужна кнопка плэй»): a channel's video playing
    // by itself shows no ▶ (nor the stream button) once its frames are on screen; until then — as before
    boolean tgx101Playing = tgx101InlineVideo && receiver instanceof GifReceiver && !receiver.needPlaceholder();
    // (user 2026-12-14 «когда чищу кэш… нет иконки, что нужно загрузить»): a playing video not on the device keeps the
    // plate's cloud (a tap there downloads it) — only the ▶ goes
    boolean tgx101CloudOnly = tgx101Playing && isStreamingUI && !fileProgress.isDownloaded();
    if (!hideLoader && (!tgx101Playing || tgx101CloudOnly)) {
      getFileProgress().setRequestedAlpha(tgx101CloudOnly ? 0f : alpha * (1f - selectionFactor) * (1f - spoilerFactor), alpha * (1f - selectionFactor));
      if (isStreamingUI) {
        fileProgress.drawClipped(view, c, durationRect, (-durationDx) * downloadedAnimator.getFloatValue());
      } else {
        fileProgress.draw(view, c);
      }
    }

    if (nativeEmbed != null && embedIcon != null) {
      // Drawables.draw(c, embedIcon, receiver.centerX() - embedIcon.getMinimumWidth() / 2, receiver.centerY() - embedIcon.getMinimumHeight() / 2, Paints.getBitmapPaint());
      RectF rectF = Paints.getRectF();
      int marginRight = Screen.dp(8f);
      int marginBottom = Screen.dp(8f);
      int paddingHorizontal = Screen.dp(nativeEmbed.getPaddingHorizontal());
      int paddingTop = Screen.dp(nativeEmbed.getPaddingTop());
      int paddingBottom = Screen.dp(nativeEmbed.getPaddingBottom());
      rectF.set(receiver.getRight() - marginRight - paddingHorizontal - embedIcon.getMinimumWidth() - paddingHorizontal, receiver.getBottom() - marginBottom - paddingTop - embedIcon.getMinimumHeight() - paddingBottom, receiver.getRight() - marginRight, receiver.getBottom() - marginBottom);
      c.drawRoundRect(rectF, Screen.dp(3f), Screen.dp(3f), Paints.fillingPaint(ColorUtils.alphaColor(alpha, 0x66000000)));
      Paint paint = Paints.getBitmapPaint();
      if (alpha != 1f) {
        paint.setAlpha((int) (255f * alpha));
      }
      Drawables.draw(c, embedIcon, receiver.getRight() - marginRight - paddingHorizontal - embedIcon.getMinimumWidth(), receiver.getBottom() - marginBottom - paddingBottom - embedIcon.getMinimumHeight(), paint);
      if (alpha != 1f) {
        paint.setAlpha(255);
      }
    }
  }

  private EmbeddedService nativeEmbed;
  private Drawable embedIcon;

  private MediaViewThumbLocation thumbLocation;
  public MediaViewThumbLocation getMediaThumbLocation (View view, int viewTop, int viewBottom, int top) {
    if (lastLeft == -1 && lastTop == -1 && view != null && view.getWidth() > 0 && view.getHeight() > 0) {
      // TGx101 (vivo 2026-12-08 18:58:18, «фото после смахивания сместился»): the post was rebuilt while the viewer covered it
      // (the screen went off and on) and was never drawn since — its place was the reset «-1, -1», and the photo flew 57 px
      // left and 21 px up of where it stands. Draw the post once off screen to learn its place
      try {
        android.graphics.Picture picture = new android.graphics.Picture();
        view.draw(picture.beginRecording(view.getWidth(), view.getHeight()));
        picture.endRecording();
      } catch (Throwable ignored) { }
      org.thunderdog.challegram.Tgx101Diag.mark("viewer place: the post wasn't drawn since its rebuild — drawn off screen, now " + lastLeft + "," + lastTop);
    }
    if (thumbLocation == null) {
      thumbLocation = new MediaViewThumbLocation();
      thumbLocation.setNoBounce();
    }

    int radius1 = tgx101JournalMedia() ? Screen.dp(TGX101_JOURNAL_RADIUS) : Screen.dp(Theme.getBubbleMergeRadius()); // TGMessage.IMAGE_CONTENT_DEFAULT_RADIUS;
    int radius2 = tgx101JournalMedia() ? radius1 : useBubbles() ? (int) ((float) Screen.dp(Theme.getBubbleDefaultRadius()) / 1.5f) : 0;
    thumbLocation.setRoundings(
      (roundings & ROUND_TOP_LEFT) != 0 ? radius1 : radius2,
      (roundings & ROUND_TOP_RIGHT) != 0 ? radius1 : radius2,
      (roundings & ROUND_BOTTOM_RIGHT) != 0 ? radius1 : radius2,
      (roundings & ROUND_BOTTOM_LEFT) != 0 ? radius1 : radius2
    );

    // (user 2026-11-04 16:20 «после нажатия в следующий миг углы фото выходят за установленные границы»): in the post the photo is cut by
    // the bubble's clip, whose corners are its own (a tail's differs); the viewer started from other radii, so the corners stuck out
    // in its first frame. A corner lying on the bubble's clip starts with exactly that radius
    if (source != null && useBubbles() && !tgx101JournalMedia()) {
      RectF clip = source.bubbleClipPathRect;
      int slack = Screen.dp(3f);
      boolean atLeft = Math.abs(lastLeft - clip.left) <= slack, atRight = Math.abs(lastLeft + cellWidth - clip.right) <= slack;
      boolean atTop = Math.abs(lastTop - clip.top) <= slack, atBottom = Math.abs(lastTop + cellHeight - clip.bottom) <= slack;
      // (user 2026-12-22 «смотри внимательно, как менялся этот угол во время открытия»): what is seen in the post ends where
      // the frame painted over the photo ends (TGMessage#drawCornerFixes, 1 dp less than the bubble's radius), rounder than
      // the cut under it: the viewer's photo lay over the frame's corner for 0.1 s before it took off
      thumbLocation.setRoundings(
        atTop && atLeft ? source.tgx101SeenRadius(0) : thumbLocation.topLeftRadius,
        atTop && atRight ? source.tgx101SeenRadius(1) : thumbLocation.topRightRadius,
        atBottom && atRight ? source.tgx101SeenRadius(2) : thumbLocation.bottomRightRadius,
        atBottom && atLeft ? source.tgx101SeenRadius(3) : thumbLocation.bottomLeftRadius
      );
      org.thunderdog.challegram.Tgx101Diag.mark("viewer start corners: " + thumbLocation.topLeftRadius + " " + thumbLocation.topRightRadius + " " + thumbLocation.bottomRightRadius + " " + thumbLocation.bottomLeftRadius + ", on the bubble's edge l" + atLeft + " t" + atTop + " r" + atRight + " b" + atBottom);
    }

    int actualTop = lastTop + viewTop;
    int actualBottom = (view.getMeasuredHeight() - cellBottom) + viewBottom;

    if (tgx101TallWhole()) {
      // the viewer flies from and into the whole video in the middle, not the 5:4 frame (its corners are square there)
      int fitWidth = Math.min(cellWidth, Math.round((float) cellHeight * contentWidth / contentHeight));
      int fitLeft = lastLeft + (cellWidth - fitWidth) / 2;
      thumbLocation.setRoundings(0, 0, 0, 0);
      thumbLocation.set(fitLeft, lastTop + top, fitLeft + fitWidth, lastTop + cellHeight + top);
    } else if (tgx101Whole && contentWidth > 0 && contentHeight > 0) {
      RectF whole = tgx101WholeRect(lastLeft, lastTop, lastLeft + cellWidth, lastTop + cellHeight);
      thumbLocation.set((int) whole.left, (int) whole.top + top, (int) whole.right, (int) whole.bottom + top);
    } else {
      thumbLocation.set(lastLeft, lastTop + top, lastLeft + cellWidth, lastTop + cellHeight + top);
    }
    thumbLocation.setClip(0, actualTop < 0 ? -actualTop : 0, 0, actualBottom < 0 ? -actualBottom : 0);
    thumbLocation.tgx101ShownFile = !isVideo() && showImage() ? targetImageFile : null;
    return thumbLocation;
  }

  // File progress

  public boolean isNativeEmbed () {
    return nativeEmbed != null;
  }

  @Override
  public boolean onClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
    if (nativeEmbed != null) {
      nativeEmbed.open(context.context());
      return true;
    }
    if (tgx101Paid != null && tgx101Paid.locked()) {
      TdApi.Message message = source != null ? source.getMessage(messageId) : null;
      if (message != null && source.messagesController() != null) Tgx101Stars.payForMessage(source.messagesController(), message); // asks first, with the balance
      return true;
    }
    if (onClickListener != null && onClickListener.onClick(view, this)) {
      return true;
    }
    if (revealOnTap && spoilerOverlayVisible.getValue()) {
      AtomicBoolean startedPlaying = new AtomicBoolean(false);
      Runnable revealSpoiler = () -> {
        if (!startedPlaying.getAndSet(true)) {
          spoilerOverlayVisible.setValue(false, true);
          updateIgnoreLoaderClicks();
        }
      };
      if (source != null && animation != null && targetGifFile != null && !targetGifFile.isStill()) {
        GifActor.restartGif(targetGifFile, () -> {
          source.runOnUiThreadOptional(revealSpoiler);
        });
        source.runOnUiThread(revealSpoiler, 750);
      } else {
        revealSpoiler.run();
      }
      return true;
    }
    if (source != null) {
      if (source instanceof TGMessageMedia) {
        MediaViewController.openFromMessage((TGMessageMedia) source, messageId);
      } else if (source instanceof TGMessageText) {
        MediaViewController.openFromMessage((TGMessageText) source);
      }
    }
    return true;
  }

  @Override
  public void onStateChanged (TdApi.File file, @TdlibFilesManager.FileDownloadState int state) {
    updateVideoStreamingState();

    if ((video != null || animation != null) && updateDuration()) {
      if (source != null) {
        source.postInvalidate();
      }
    }
  }

  @Override
  public void onProgress (TdApi.File file, float progress) {
    if ((video != null || animation != null) && updateDuration()) {
      if (source != null) {
        source.postInvalidate();
      }
    }
  }

  // Stuff

  public boolean updatePhoto (long sourceMessageId, TdApi.MessagePhoto newPhoto) {
    return updatePhoto(sourceMessageId, newPhoto.photo, newPhoto.hasSpoiler, isPhotoWebp);
  }

  public boolean updatePhoto (long sourceMessageId, TdApi.Photo photo, boolean hasSpoiler, boolean isWebp) {
    if (this.sourceMessageId != sourceMessageId) {
      return false;
    }
    setPhoto(sourceMessageId, photo, isWebp);
    setRevealOnTap(hasSpoiler);
    return true;
  }

  public boolean updateVideo (long sourceMessageId, TdApi.MessageVideo newVideo) {
    return updateVideo(sourceMessageId, newVideo.video, newVideo.cover, newVideo.hasSpoiler);
  }

  public boolean updateVideo (long sourceMessageId, TdApi.Video video, @Nullable TdApi.Photo cover, boolean hasSpoiler) {
    if (this.sourceMessageId != sourceMessageId) {
      return false;
    }
    setVideo(sourceMessageId, video, cover);
    setRevealOnTap(hasSpoiler);
    return true;
  }

  public boolean updateAnimation (long sourceMessageId, TdApi.MessageAnimation newAnimation) {
    return updateAnimation(sourceMessageId, newAnimation.animation, newAnimation.hasSpoiler);
  }

  public boolean updateAnimation (long sourceMessageId, TdApi.Animation animation, boolean hasSpoiler) {
    if (this.sourceMessageId != sourceMessageId) {
      return false;
    }
    setAnimation(sourceMessageId, animation);
    setRevealOnTap(hasSpoiler);
    return true;
  }

  private boolean destroyed;

  public void destroy () {
    fileProgress.performDestroy();
    destroyed = true;
  }

  // Video stuff

  private String duration;
  private String durationShort;
  private int durationWidthFull, durationWidthShort, durationAlternativeWidth;
  private int durationWidth;
  private String durationTrimmed, durationAlternative;

  private void trimDuration () {
    int width = cellWidth - Screen.dp(4f) * 3;
    this.durationTrimmed = null;
    this.durationWidth = 0;
    if (width > 0) {
      if (durationWidthFull > width) {
        if (durationShort == null || durationWidthShort > width) {
          return;
        }
        durationTrimmed = durationShort;
        durationWidth = durationWidthShort;
      } else {
        durationTrimmed = duration;
        durationWidth = durationWidthFull;
      }
    }
  }

  private void trimDoubleDuration (String alternative, int alternativeWidth) {
    int width = cellWidth - Screen.dp(8f) * 2 - (Screen.dp(FileProgressComponent.DEFAULT_STREAMING_RADIUS) * 2);
    if (width > 0 && (durationWidthFull > width || durationWidthShort > width)) {
      durationTrimmed = duration;
      durationWidth = durationWidthFull;

      if (durationWidthFull > width && (durationShort != null && durationWidthShort < width)) {
        durationTrimmed = alternative != null ? alternative : durationShort;
        durationWidth = alternative != null ? alternativeWidth : durationWidthShort;
        duration = null;
        return;
      } else if (durationShort == null || durationWidthShort > width) {
        durationTrimmed = null;
        durationWidth = 0;
      }

      duration = null;
      durationShort = null;
    }
  }

  private void updateVideoStreamingState () {
    if (Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE && video != null && isSafeToStream(source)) {
      setVideoStreamingUi(!video.video.remote.isUploadingActive);
    }
  }

  private boolean updateDuration () {
    if (video == null && animation == null) {
      return false;
    }

    String textShort = null;
    String text = "";

    String twLineHeader = null;
    String twLineSubheader = null;
    String twAlternativeHeader = null;
    boolean shouldHaveTwoLines = false;

    if (fileProgress.isFailed()) {
      text = textShort = Lang.getString(R.string.failed);
      // (2026-12-22) in two lines, as any video of a chat: made as one line before the layout, it was then trimmed as two
      // and never shown — a failed video, once the chat was opened again, had neither «failed» nor its «send again» button
      shouldHaveTwoLines = isVideo() && fileProgress.isVideoStreaming();
    } else if (!(fileProgress.isUploadFinished() || (source != null && !source.isSending())) || !fileProgress.isLoaded() || (isVideo() && fileProgress.isDownloaded())) {
      shouldHaveTwoLines = fileProgress.isVideoStreaming();
      textShort = Strings.buildSize(fileProgress.getTotalSize());
      if (fileProgress.isLoading() || !fileProgress.isUploadFinished() || (isVideo() && fileProgress.isDownloaded())) {
        if (fileProgress.isProcessing()) {
          twAlternativeHeader = textShort;
          text = Lang.getString(R.string.ProcessingMedia, textShort);
        } else if (shouldHaveTwoLines || (fileProgress.isLoading() || !fileProgress.isUploadFinished())) {
          long progressSize = fileProgress.getProgressSize();
          long totalSize = fileProgress.getTotalSize();
          if (progressSize <= totalSize) {
            float ratio = (float) ((double) progressSize / (double) totalSize);
            text = Lang.getString(R.string.format_uploadStatus, (int) Math.floor(100f * ratio), textShort);
            twAlternativeHeader = Lang.getString(R.string.format_percentage, (int) Math.floor(100f * ratio));
          } else {
            text = Strings.buildSize(progressSize) + " / " + textShort;
            twAlternativeHeader = Strings.buildSize(progressSize);
          }
        } else {
          textShort = null;
        }
      }
    }

    if (!StringUtils.isEmpty(textShort) && StringUtils.isEmpty(text)) {
      text = textShort;
      textShort = null;
    }

    if (video == null && animation != null && text.isEmpty()) {
      text = "GIF"; // TGx101 (user 2026-10-31 «гифка — как в офф»): a loaded animation says what it is in the corner
    }

    if (video != null) {
      textShort = Strings.buildDuration(video.duration);

      if (shouldHaveTwoLines) {
        twLineHeader = text;
        twLineSubheader = textShort;
      }

      if (!text.isEmpty()) {
        text = text + ", " + textShort;
      } else if (fileProgress.isVideoStreaming()) {
        text = twLineHeader = Strings.buildSize(fileProgress.getTotalSize());
        twLineSubheader = textShort;
      } else {
        text = textShort;
      }
    }

    if (twLineHeader != null && (!StringUtils.equalsOrBothEmpty(this.duration, twLineHeader) || !StringUtils.equalsOrBothEmpty(this.durationShort, twLineSubheader))) {
      this.duration = twLineHeader;
      this.durationShort = twLineSubheader;
      this.durationAlternative = twAlternativeHeader;
      TextPaint paint = Paints.getRegularTextPaint(13f);
      this.durationWidthFull = (int) U.measureText(twLineHeader, paint);
      this.durationWidthShort = (int) U.measureText(twLineSubheader, paint);
      this.durationAlternativeWidth = (int) U.measureText(twAlternativeHeader, paint);
      this.durationWidth = Math.max(this.durationWidthFull, this.durationWidthShort);
      this.durationTrimmed = this.duration;
      trimDoubleDuration(this.durationAlternative, this.durationAlternativeWidth);
      return true;
    }

    if (twLineHeader == null && !StringUtils.equalsOrBothEmpty(this.duration, text)) {
      this.duration = text;
      this.durationShort = textShort;
      TextPaint paint = Paints.whiteMediumPaint(13f, false, true);
      this.durationWidthFull = (int) U.measureText(text, paint);
      this.durationWidthShort = (int) U.measureText(textShort, paint);
      trimDuration();
      return true;
    }

    return false;
  }

  // Mosaic

  public int getReceiverKey () {
    return fileProgress != null && fileProgress.getFile() != null ? fileProgress.getFile().id : previewSize != null ? previewSize.photo.id : 0;
  }

  private DoubleImageReceiver previewReceiverReference;
  private Receiver targetReceiverReference;

  public DoubleImageReceiver getPreviewReceiverReference () {
    return previewReceiverReference;
  }

  public void setPreviewReceiverReference (DoubleImageReceiver previewReceiverReference) {
    this.previewReceiverReference = previewReceiverReference;
  }

  public Receiver getTargetReceiverReference () {
    return targetReceiverReference;
  }

  public void setTargetReceiverReference (Receiver targetReceiverReference) {
    this.targetReceiverReference = targetReceiverReference;
  }

  // Video resources

  private static int circleRadius () {
    return Screen.dp(19f);
  }

  private static int durationHeight () {
    return Screen.dp(20f);
  }

  private static int durationOffset () {
    return Screen.dp(19f);
  }
}
