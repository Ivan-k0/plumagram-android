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
 * File created on 24/11/2016
 */
package org.thunderdog.challegram.widget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.filegen.VideoGen;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.telegram.MediaDownloadType;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Icons;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.DrawableProvider;

import java.io.File;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;

public class FileProgressComponent implements TdlibFilesManager.FileListener, FactorAnimator.Target, TGPlayerController.TrackListener, Destroyable {
  public static final float DEFAULT_RADIUS = 28f;
  public static final float DEFAULT_STREAMING_RADIUS = 18f;
  public static final float DEFAULT_SMALL_STREAMING_RADIUS = 12f;
  public static final float DEFAULT_FILE_RADIUS = 25f;

  public static final int STREAMING_UI_MODE_LARGE = 0;
  public static final int STREAMING_UI_MODE_SMALL = 1;
  public static final int STREAMING_UI_MODE_EXTRA_SMALL = 2;

  private static final int INVALIDATE_CONTENT_RECEIVER = 0;
  private static final int CHANGE_CURRENT_STATE = 1;
  private static final int SET_PROGRESS = 2;
  private static final Handler handler = new Handler(Looper.getMainLooper()) {
    @Override
    public void handleMessage (Message msg) {
      switch (msg.what) {
        case INVALIDATE_CONTENT_RECEIVER: {
          ((FileProgressComponent) msg.obj).invalidateContent();
          break;
        }
        case CHANGE_CURRENT_STATE: {
          FileProgressComponent c = (FileProgressComponent) msg.obj;
          int state = msg.arg1;
          // TGx101 (2026-12-22): the file's «paused» was put in the queue just before its message failed and came after —
          // the failed photo had «download» in place of «send again»
          if (c.tgx101FailedMessage && (state == TdlibFilesManager.STATE_PAUSED || state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED)) {
            state = TdlibFilesManager.STATE_FAILED;
          }
          c.setCurrentState(state, true);
          break;
        }
        case SET_PROGRESS: {
          ((FileProgressComponent) msg.obj).setProgress(Float.intBitsToFloat(msg.arg1), Float.intBitsToFloat(msg.arg2));
          break;
        }
      }
    }
  };

  public static final @DrawableRes int PLAY_ICON = R.drawable.baseline_play_arrow_36_white;

  public interface SimpleListener {
    default boolean onPlayPauseClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
      return false;
    }
    default boolean onClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
      return false;
    }
    default void onStateChanged (TdApi.File file, @TdlibFilesManager.FileDownloadState int state) { }
    default void onProgress (TdApi.File file, float progress) { }
  }

  private static final int FLAG_THEME = 1;
  private static final int FLAG_MEDIA_DOCUMENT = 1 << 1;

  private TdApi.Document originalDocument;

  private final BaseActivity context;
  private final Tdlib tdlib;
  private final @MediaDownloadType int fileType;
  private @Nullable TdApi.File file;
  private @Nullable String mimeType;
  private boolean invalidateContentReceiver;
  private boolean useGenerationProgress;
  private boolean isDownloaded, isDestroyed;
  private int flags;

  private int backgroundColor;
  private int downloadedIconRes;
  private int pausedIconRes;

  private long chatId, messageId;
  private boolean isLocal;

  private boolean ignoreLoaderClicks;
  private boolean ignorePlayPauseClicks;
  private boolean noCloud;

  private final Rect vsDownloadRect = new Rect();
  private final RectF vsDownloadClickRect = new RectF();
  private final RectF vsClipRect = new RectF();
  private float vsTranslateDx;
  private boolean isVideoStreaming;
  private boolean isVideoStreamingOffsetNeeded;
  private boolean isVideoStreamingProgressHidden;
  private boolean isVideoStreamingCloudNeeded;
  private int videoStreamingUiMode;
  private int vsPadding;
  private BoolAnimator vsOnDownloadedAnimator;
  private Drawable vsUniqueIconRef;
  private int vsUniqueIconRefId;

  private float requestedAlpha = 1f, cloudAlpha = 1f;

  private @Nullable SimpleListener listener;
  private @Nullable FallbackFileProvider fallbackFileProvider;

  private TdApi.Message playPauseFile;
  private TGPlayerController.PlayListBuilder playListBuilder;
  private TGPlayerController.TrackListener additionalTrackListener;

  private boolean hideDownloadedIcon;

  public FileProgressComponent (BaseActivity context, Tdlib tdlib, @MediaDownloadType int fileType, boolean invalidateContentReceiver, long chatId, long messageId) {
    this.context = context;
    this.tdlib = tdlib;
    this.fileType = fileType;
    this.pausedIconRes = R.drawable.baseline_file_download_24;
    this.invalidateContentReceiver = invalidateContentReceiver;
    this.backgroundColor = 0x66000000; // 40% of black
    this.alpha = 1f;
    this.chatId = chatId;
    this.messageId = messageId;
  }

  public void setNoCloud () {
    this.noCloud = true;
  }

  public void setFallbackFileProvider (@Nullable FallbackFileProvider fallbackFileProvider) {
    this.fallbackFileProvider = fallbackFileProvider;
  }

  public void setIgnoreLoaderClicks (boolean ignoreLoaderClicks) {
    this.ignoreLoaderClicks = ignoreLoaderClicks;
  }

  public void setIgnorePlayPauseClicks (boolean ignorePlayPauseClicks) {
    this.ignorePlayPauseClicks = ignorePlayPauseClicks;
  }

  public void setVideoStreaming (boolean isVideoStreaming) {
    boolean isUpdated = this.isVideoStreaming != isVideoStreaming;
    this.isVideoStreaming = isVideoStreaming;
    this.playPausePath = new Path();
    setIsPlaying(false, false);
    if (isUpdated) DrawAlgorithms.buildPlayPause(playPausePath, Screen.dp(18f), -1f, playPauseDrawFactor = this.playPauseFactor);
  }

  public void vsLayout () {
    checkProgressStyles();
    layoutProgress();
  }

  public void setVideoStreamingProgressHidden (boolean isVideoStreamingProgressHidden) {
    this.isVideoStreamingProgressHidden = isVideoStreamingProgressHidden;
  }

  public void setVideoStreamingClippingRect (RectF clipRect) {
    vsClipRect.set(clipRect);
  }

  public void setVideoStreamingOptions (boolean topOffsetNeeded, boolean cloudNeeded, int uiMode, RectF videoStreamingRect, BoolAnimator onDownloadedAnimator) {
    int prevUiMode = videoStreamingUiMode;
    boolean needProgressLayout = isVideoStreamingOffsetNeeded != topOffsetNeeded || !vsDownloadClickRect.equals(videoStreamingRect);

    isVideoStreamingOffsetNeeded = topOffsetNeeded;
    isVideoStreamingCloudNeeded = cloudNeeded;
    vsOnDownloadedAnimator = onDownloadedAnimator;
    videoStreamingUiMode = uiMode;
    vsDownloadClickRect.set(videoStreamingRect);
    updateVsRect();

    if (prevUiMode != uiMode) {
      checkProgressStyles();
      DrawAlgorithms.buildPlayPause(playPausePath, Screen.dp(uiMode == STREAMING_UI_MODE_SMALL ? 15f : 18f), -1f, playPauseDrawFactor = this.playPauseFactor);
      if (currentState == TdlibFilesManager.STATE_IN_PROGRESS) {
        setIcon(getCancelIcon(), false);
      }
    }

    if (needProgressLayout) {
      layoutProgress();
    }
  }

  public boolean isVideoStreaming () {
    return isVideoStreaming; //&& !isLoaded();
  }

  private boolean isVideoStreamingSmallUi () {
    return videoStreamingUiMode != STREAMING_UI_MODE_LARGE;
  }

  public TdApi.File getFile () {
    return file;
  }

  public BaseActivity context () {
    return context;
  }

  public long getMessageId () {
    return messageId;
  }

  public void setRequestedAlpha (float alpha) {
    setRequestedAlpha(alpha, alpha);
  }
  public void setRequestedAlpha (float alpha, float cloudAlpha) {
    if (this.requestedAlpha != alpha || this.cloudAlpha != cloudAlpha) {
      this.requestedAlpha = alpha;
      this.cloudAlpha = cloudAlpha;
      invalidate();
    }
  }

  public float getRequestedAlpha () {
    return requestedAlpha;
  }

  public boolean isLoading () {
    return currentState == TdlibFilesManager.STATE_IN_PROGRESS;
  }

  public boolean isLoaded () {
    return currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED;
  }

  public boolean isDownloaded () {
    return currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED || (file != null && TD.isFileLoaded(file));
  }

  public boolean isUploadFinished () {
    return TD.isFileUploaded(file);
  }

  public boolean isFailed () {
    return currentState == TdlibFilesManager.STATE_FAILED;
  }

  public long getTotalSize () {
    return file != null ? file.expectedSize : 0;
  }

  public long getProgressSize () {
    return file != null ? file.remote.isUploadingActive ? file.remote.uploadedSize : file.local.downloadedSize : 0;
  }

  public boolean isProcessing () {
    return file != null && !file.local.isDownloadingCompleted && !file.remote.isUploadingCompleted && file.remote.uploadedSize == 0;
  }

  public boolean isUploading () {
    // TGx101 (crash 2026-11-24 17:35, «remote» null while drawing the voice note's cloud): a file without its remote part
    return file != null && file.remote != null && !file.remote.isUploadingCompleted;
  }

  public void setIsLocal () {
    this.isLocal = true;
    // setCurrentState(TGDownloadManager.STATE_DOWNLOADED_OR_UPLOADED, shouldAnimate());
  }

  public void setBackgroundColor (int color) {
    this.backgroundColorIsId = false;
    this.backgroundColor = color;
  }

  private boolean backgroundColorIsId;

  public void setBackgroundColorId (@ColorId int colorId) {
    this.backgroundColorIsId = true;
    this.backgroundColor = colorId;
  }

  public void updateMessageId (long oldMessageId, long newMessageId, boolean success) {
    if (this.messageId == oldMessageId) {
      // (user 2026-12-02 «при отправке голосового иногда всё равно проскакивает какой-то значок ниже кнопки плэй», «правили 100
      // раз»): at the send's success the file is checked again — the server's copy is a new file not yet known as kept here, so
      // the button went «paused», the «download» cloud in its corner, until the new content came. A file that went up from
      // here is ours: it is done
      final boolean wentUpFromHere = this.isSendingMessage || tgx101Uploaded;
      this.messageId = newMessageId;
      this.isSendingMessage = false;
      this.tgx101FailedMessage = !success;
      if (success && wentUpFromHere) tgx101Uploaded = true; // its «done» comes without the cloud's own closing animation
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && success && wentUpFromHere && !TD.isFileLoadedAndExists(file)) {
        org.thunderdog.challegram.Tgx101Diag.mark("file button: sent " + newMessageId + ", its file " + (file != null ? file.id : 0) + " not seen as kept here — shown as done, no cloud");
      }
      setCurrentState(success ? (TD.isFileLoadedAndExists(file) || wentUpFromHere ? TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED : TdlibFilesManager.STATE_PAUSED) : TdlibFilesManager.STATE_FAILED, shouldAnimate());
    }
    if (this.playPauseFile != null && this.playPauseFile.id == oldMessageId) {
      this.playPauseFile.id = newMessageId;
    }
  }

  public void replaceFile (TdApi.File file, @Nullable TdApi.Message message) {
    setFile(file, message);
  }

  public void setPausedIconRes (@DrawableRes int icon) {
    if (this.pausedIconRes != icon) {
      this.pausedIconRes = icon;
      if (currentState == TdlibFilesManager.STATE_PAUSED) {
        setIcon(icon, false);
        setAlpha(icon != 0 ? 1f : 0f, false);
      }
    }
  }

  public void setSimpleListener (@Nullable SimpleListener listener) {
    this.listener = listener;
  }

  public void setDownloadedIconRes (@DrawableRes int icon) {
    setDownloadedIconRes(icon, shouldAnimate());
  }

  public void setDocumentMetadata (TdApi.Document document, boolean needIcon) {
    boolean isTheme = Config.isThemeDoc(document);
    if (needIcon) {
      setDownloadedIconRes(isTheme ? R.drawable.baseline_palette_24 : R.drawable.baseline_insert_drive_file_24);
    }
    flags = BitwiseUtils.setFlag(flags, FLAG_THEME, isTheme);
    flags = BitwiseUtils.setFlag(flags, FLAG_MEDIA_DOCUMENT, MediaItem.isMediaDocument(document));
    this.originalDocument = document;
  }

  public void setHideDownloadedIcon (boolean hide) {
    if (this.hideDownloadedIcon != hide) {
      this.hideDownloadedIcon = hide;
      invalidate();
    }
  }

  public void setDownloadedIconRes (@DrawableRes int icon, boolean animated) {
    if (this.downloadedIconRes != icon) {
      this.downloadedIconRes = icon;
      if (currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
        setIcon(icon, animated);
        setAlpha(icon != 0 ? 1f : 0f, animated);
      }
    }
  }

  public void setMimeType (@Nullable String mimeType) {
    this.mimeType = mimeType;
  }

  @Nullable
  public String getMimeType () {
    return mimeType;
  }

  public void setFile (@Nullable TdApi.File file) {
    setFile(file, null);
  }

  private boolean isSendingMessage;
  // TGx101: the message of this file failed to send — a later «paused» from the file (its preparation or upload
  // stopped) must not hide that: a video whose compression died showed «× size» as if still loading
  private boolean tgx101FailedMessage;

  public void setFile (@Nullable TdApi.File file, @Nullable TdApi.Message message) {
    if (this.file != null && !isLocal) {
      tdlib.files().unsubscribe(this.file.id, this);
    }
    this.file = file;
    if (file != null && file.local != null) {
      this.isDownloaded = file.local.isDownloadingCompleted;
      this.useGenerationProgress = NEED_GENERATION_PROGRESS && !file.local.isDownloadingCompleted && !file.remote.isUploadingCompleted && message != null && !Td.isPhoto(message.content);
    } else {
      this.isDownloaded = this.useGenerationProgress = false;
    }
    if (message != null) {
      isSendingMessage = tdlib.messageSending(message); // TGx101: a sent message's new content ends «sending» too
      tgx101FailedMessage = TD.isFailed(message);
    }
    if (file != null) {
      if (tgx101FailedMessage) {
        // TGx101: a failed message counts as «sending» for Tdlib.messageSending (its sending state is set) —
        // it drew the cancel cross with the size, as if the upload were still on
        setCurrentState(TdlibFilesManager.STATE_FAILED, shouldAnimate());
      } else if (isSendingMessage) {
        setCurrentState(TdlibFilesManager.STATE_IN_PROGRESS, shouldAnimate());
        if (isUploadFinished()) {
          setProgress(1f, 1f);
        }
      } else if (message != null && TD.isFailed(message)) {
        setCurrentState(TdlibFilesManager.STATE_FAILED, shouldAnimate());
      } else if (TD.isFileLoading(file)) {
        setCurrentState(TdlibFilesManager.STATE_IN_PROGRESS, shouldAnimate());
      } else {
        setCurrentState(TD.isFileLoaded(file) ? TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED : TdlibFilesManager.STATE_PAUSED, shouldAnimate());
      }
    } else {
      setCurrentState(TdlibFilesManager.STATE_PAUSED, shouldAnimate());
    }
    if (file != null && !isLocal) {
      if (currentState == TdlibFilesManager.STATE_IN_PROGRESS && file.local != null && file.local.isDownloadingActive && !tdlib.files().hasPendingOperation(file.id)) {
        tdlib.files().downloadFile(file);
      }
      tdlib.files().subscribe(file, this);
    }
  }

  // Modern play/pause API

  private FactorAnimator playPauseAnimator;
  private float playPauseFactor;
  private Path playPausePath;
  private float playPauseDrawFactor;
  private static final int ANIMATOR_PLAY_PAUSE = 3;

  private boolean isPlaying;

  public void setIsPlaying (boolean isPlaying, boolean allowAnimation) {
    if (this.isPlaying != isPlaying) {
      this.isPlaying = isPlaying;
      boolean animated = allowAnimation && shouldAnimate();
      setPlayPauseFactor(isPlaying ? 1f : 0f, animated);
    }
  }

  private void setPlayPauseFactor (float factor, boolean animate) {
    if (animate) {
      if (playPauseAnimator == null) {
        playPauseAnimator = new FactorAnimator(ANIMATOR_PLAY_PAUSE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 138l, this.playPauseFactor);
      }
      playPauseAnimator.animateTo(factor);
    } else {
      if (playPauseAnimator != null) {
        playPauseAnimator.forceFactor(factor);
      }
      setPlayPauseFactor(factor);
    }
  }

  private void setPlayPauseFactor (float factor) {
    if (this.playPauseFactor != factor) {
      this.playPauseFactor = factor;
      layoutProgress(); // FIXME remove
      invalidate();
    }
  }

  public void setPlayPauseFile (@NonNull TdApi.Message playPauseFile, @Nullable TGPlayerController.PlayListBuilder playListBuilder) {
    setPlayPauseFile(playPauseFile, playListBuilder, null);
  }

  public void setPlayPauseFile (@NonNull TdApi.Message playPauseFile, @Nullable TGPlayerController.PlayListBuilder playListBuilder, @Nullable TGPlayerController.TrackListener additionalTrackListener) {
    if (!Config.USE_NEW_PLAYER) {
      throw new RuntimeException("Unsupported API");
    }
    if (file != null) {
      throw new IllegalStateException("setPlayPauseObject called after setFile");
    }
    setDownloadedIconRes(FileProgressComponent.PLAY_ICON);
    setFile(TD.getFile(playPauseFile), playPauseFile);
    this.playPauseFile = playPauseFile;
    this.playListBuilder = playListBuilder;
    this.additionalTrackListener = additionalTrackListener;
    this.playPausePath = new Path();
    checkProgressStyles();
    TdlibManager.instance().player().addTrackListener(tdlib, playPauseFile, this);
    DrawAlgorithms.buildPlayPause(playPausePath, Screen.dp(13f), -1f, playPauseDrawFactor = this.playPauseFactor);
  }

  public TdApi.Message getPlayPauseFile () {
    return playPauseFile;
  }

  @Override
  public void onTrackStateChanged (Tdlib tdlib, long chatId, long messageId, int fileId, int state) {
    if (this.tdlib == tdlib && this.file != null && this.file.id == fileId) {
      setIsPlaying(state == TGPlayerController.STATE_PLAYING, true);
      if (additionalTrackListener != null) {
        additionalTrackListener.onTrackStateChanged(tdlib, chatId, messageId, fileId, state);
      }
    }
  }

  @Override
  public void onTrackPlayProgress (Tdlib tdlib, long chatId, long messageId, int fileId, float progress, long playPosition, long playDuration, boolean isBuffering) {
    if (this.tdlib == tdlib && this.file != null && this.file.id == fileId) {
      if (additionalTrackListener != null) {
        additionalTrackListener.onTrackPlayProgress(tdlib, chatId, messageId, fileId, progress, playPosition, playDuration, isBuffering);
      }
    }
  }

  // File opening

  /** An MP4 / MOV / 3GP file starts with a «ftyp», «moov», «mdat», «wide» or «free» box; a video document without one is broken */
  private static boolean tgx101IsBrokenVideo (@Nullable String path) {
    if (path == null) return false;
    String lower = path.toLowerCase(java.util.Locale.ROOT);
    if (!(lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".m4v") || lower.endsWith(".3gp"))) return false;
    try (java.io.FileInputStream in = new java.io.FileInputStream(path)) {
      byte[] head = new byte[12];
      if (in.read(head) < 12) return true;
      StringBuilder hex = new StringBuilder();
      boolean zeros = true;
      for (byte b : head) {
        hex.append(String.format(java.util.Locale.ROOT, "%02x", b & 0xff));
        if (b != 0) zeros = false;
      }
      org.thunderdog.challegram.Tgx101Diag.mark("file: video head " + hex);
      // (user 2026-11-06 «не открывается файл, который всегда открывался», a 721 MB vid.mp4): only an MP4 box name was taken
      // for a video, a stream of another kind under .mp4 (TS and the like, which the player plays) was called damaged.
      // Damaged now is only a file whose beginning is empty; anything else goes to the player
      return zeros;
    } catch (Throwable t) {
      return false; // can't tell — let it try
    }
  }

  private boolean openFile () {
    if (mimeType == null || file == null || fileType != TdlibFilesManager.DOWNLOAD_FLAG_FILE)
      return false;
    ViewController<?> c = context.navigation().getCurrentStackItem();
    if (c == null)
      return false;
    Runnable after = () -> U.openFile(c, U.getFileName(file.local.path), new File(file.local.path), mimeType, 0);
    return openFile(c, after);
  }

  private void runOnUiThreadOptional (ViewController<?> c, Runnable runnable) {
    c.runOnUiThreadOptional(() -> {
      if (!isDestroyed) {
        runnable.run();
      }
    });
  }

  public boolean openFile (ViewController<?> c, Runnable defaultOpen) {
    if (file != null && fileType == TdlibFilesManager.DOWNLOAD_FLAG_FILE) {
      if (c != null && c.tdlib() == tdlib) {
        if (isLocal) {
          runOnUiThreadOptional(c, defaultOpen);
          return true;
        }
        tdlib.files().downloadFile(file, TdlibFilesManager.PRIORITY_USER_REQUEST_DOWNLOAD, (downloadedFile, error) -> {
          if (error != null) {
            UI.showError(error);
            return;
          }
          if (!TD.isFileLoaded(downloadedFile)) {
            return;
          }
          if (BitwiseUtils.hasFlag(flags, FLAG_THEME)) {
            runOnUiThreadOptional(c, () -> {
              c.tdlib().ui().readCustomTheme(c, file, null, defaultOpen);
            });
          } else if (BitwiseUtils.hasFlag(flags, FLAG_MEDIA_DOCUMENT)) {
            Background.instance().post(() -> {
              // TGx101 (user 2026-10-31, a .mov from a friend that «doesn't open»): a video file without the MP4/MOV header
              // is broken — say so instead of doing nothing
              if (tgx101IsBrokenVideo(downloadedFile.local.path)) {
                org.thunderdog.challegram.Tgx101Diag.mark("file: " + U.getFileName(downloadedFile.local.path) + " has no video header — broken");
                UI.showToast(R.string.Tgx101FileBroken, android.widget.Toast.LENGTH_LONG);
                return;
              }
              MediaItem item = MediaItem.valueOf(context, tdlib, originalDocument, null);
              if (item != null) {
                runOnUiThreadOptional(c, () -> {
                  item.setSourceMessageId(chatId, messageId);
                  MediaViewController.openFromMedia(c, item, new TdApi.SearchMessagesFilterDocument(), true);
                });
              } else {
                runOnUiThreadOptional(c, defaultOpen);
              }
            });
          } else {
            runOnUiThreadOptional(c, defaultOpen);
          }
        });
      }
      return true;
    }
    return false;
  }

  // Layout

  private int left, top, right, bottom;

  public void setBounds (int left, int top, int right, int bottom) {
    if (this.left != left || this.top != top || this.right != right || this.bottom != bottom) {
      this.left = left;
      this.top = top;
      this.right = right;
      this.bottom = bottom;
      layoutProgress();
    }
  }

  private void checkProgressStyles () {
    if (progress != null) {
      boolean isCloud = (Config.useCloudPlayback(playPauseFile) && !noCloud && !tgx101OwnNotComing()) || (isVideoStreaming() && isVideoStreamingCloudNeeded);
      progress.setUseLargerPaint((isVideoStreaming() && isVideoStreamingSmallUi()) ? Screen.dp(1.5f) : !isSendingMessage && isCloud ? Screen.dp(isTrack ? 2f : 1.5f) : Screen.dp(3f));
    }
  }

  /**
   * TGx101 (user 2026-12-13 11:04 «опять белая точка на кнопке плэй после отправки голосового», filmed 11:46 and 11:51: a
   * small white ring at the play's lower right; then «зачем это облако? в эталоне ничего такого нет»). The official app's
   * corner mini button (ChatMessageCell.miniButtonState, hasMiniProgress) is only for music and streamed video — a voice
   * shows its download in the button itself. A voice here: no corner cloud, no corner ring
   */
  private boolean tgx101OwnNotComing () {
    return playPauseFile != null && !isTrack;
  }

  private void layoutProgress () {
    if (progress != null) {
      if ((playPauseFile != null && Config.useCloudPlayback(playPauseFile) && !noCloud && !tgx101OwnNotComing()) || (isVideoStreaming() && isVideoStreamingCloudNeeded)) {
        int centerX = centerX();
        int centerY = centerY();

        int x = centerX;
        int y = centerY;
        int originRadius;

        if (isTrack) {
          int toRadius = Screen.dp(11f);
          originRadius = Screen.dp(7f);
          originRadius += (toRadius - originRadius) * progressFactor;
          progress.setRadius(originRadius);
        } else if (isVideoStreaming()) {
          int radius = Screen.dp(20f); // 28f full
          x += radius;
          y += radius;
          originRadius = Screen.dp(5f);
          progress.setRadius(originRadius - Screen.dp(2f));
        }  else {
          int radius = (right - left) / 2;
          double radians = Math.toRadians(45f);

          x += (int) ((double) radius * Math.sin(radians));
          y += (int) ((double) radius * Math.cos(radians));

          originRadius = Screen.dp(5f);

          progress.setRadius(originRadius - Screen.dp(2f));
        }
        progress.setBounds(x - originRadius, y - originRadius, x + originRadius, y + originRadius);
      } else if (isVideoStreaming()) {
        updateVsRect();
        progress.setRadius(getRadius() - Screen.dp(4f));
        progress.setBounds(vsDownloadRect.left, vsDownloadRect.top, vsDownloadRect.right, vsDownloadRect.bottom);
      } else {
        progress.setRadius(getRadius() - Screen.dp(4f));
        progress.setBounds(left, top, right, bottom);
      }
    }
  }

  public boolean isInside (float x, float y, int padding) {
    return x >= left - padding && x <= right + padding && y >= top - padding && y <= bottom + padding;
  }

  public void toRect (Rect rect) {
    int centerX = centerX();
    int centerY = centerY();
    int radius = getRadius();
    rect.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
  }

  public int centerX () {
    return (left + right) >> 1;
  }

  public int centerY () {
    return (top + bottom) >> 1;
  }

  public int getRadius () {
    if (isVideoStreaming()) {
      return Math.min(Screen.dp(videoStreamingUiMode == STREAMING_UI_MODE_LARGE ? DEFAULT_STREAMING_RADIUS : DEFAULT_SMALL_STREAMING_RADIUS), Math.min(right - left, bottom - top) / 2);
    }

    return Math.min(Screen.dp(fileType == TdlibFilesManager.DOWNLOAD_FLAG_FILE || fileType == TdlibFilesManager.DOWNLOAD_FLAG_MUSIC || fileType == TdlibFilesManager.DOWNLOAD_FLAG_VOICE ? DEFAULT_FILE_RADIUS : DEFAULT_RADIUS), Math.min(right - left, bottom - top) / 2);
  }

  // Current view

  private @Nullable ViewProvider viewProvider;

  public void setViewProvider (@Nullable ViewProvider viewProvider) {
    this.viewProvider = viewProvider;
    if (this.progress != null) {
      this.progress.setViewProvider(viewProvider);
    }
  }

  /*private @Nullable View currentView;

  public void setCurrentView (@Nullable View currentView) {
    if (this.currentView != currentView) {
      this.currentView = currentView;
      if (progress != null) {
        progress.setCurrentView(currentView);
      }
    }
  }*/

  // Touch events

  private boolean isTouchCaught;
  private int startX, startY;

  public boolean onTouchEvent (View view, MotionEvent e) {
    float x = e.getX();
    float y = e.getY();

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        this.startX = (int) x;
        this.startY = (int) y;
        isTouchCaught = x >= left && x <= right && y >= top && y <= bottom && (!isTrack || currentState != TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED);
        // TGx101 (user 2026-11-02 23:12 «файлы не грузятся — нажимаю, ничего»): where the finger landed against the button
        org.thunderdog.challegram.Tgx101Diag.mark("file touch: " + (isTouchCaught ? "caught" : "missed") + " at " + (int) x + "," + (int) y
          + " button " + left + "," + top + "–" + right + "," + bottom + ", state " + currentState + ", file " + (file != null ? file.id : 0) + ", track " + isTrack);
        return isTouchCaught;
      }
      case MotionEvent.ACTION_MOVE: {
        if (isTouchCaught && Math.max(Math.abs(startX - x), Math.abs(startY - y)) > Screen.getTouchSlop()) {
          isTouchCaught = false;
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (isTouchCaught) {
          isTouchCaught = false;
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (isTouchCaught) {
          if (performClick(view) && viewProvider != null) {
            viewProvider.performClickSoundFeedback();
          }
          return true;
        }
        break;
      }
    }

    return isTouchCaught /*|| (x >= left && x <= right && y >= top && y <= bottom)*/;
  }

  public boolean performLongPress (View view) {
    // TODO 3D touch
    isTouchCaught = false;

    return false;
  }

  public boolean performClick (View view) {
    return performClick(view, false);
  }

  public boolean performClick (View view, float x, float y) {
    this.startX = (int) x;
    this.startY = (int) y;
    return performClick(view, false);
  }

  public boolean performClick (View view, boolean ignoreListener) {
    boolean done = tgx101PerformClick(view, ignoreListener);
    org.thunderdog.challegram.Tgx101Diag.mark("file click: state " + currentState + ", file " + (file != null ? file.id + " " + file.size + " B, local " + file.local.downloadedSize + (file.local.isDownloadingActive ? " downloading" : "") + (file.local.canBeDownloaded ? "" : " CAN'T be downloaded") : "none")
      + ", loader clicks " + (ignoreLoaderClicks ? "off" : "on") + ", listener " + (listener != null) + " → " + (done ? "handled" : "nothing"));
    return done;
  }

  /**
   * TGx101 (user 2026-11-02 23:20 «после чистки кэша файлы не грузятся»): after the cache clean TDLib could no longer
   * download some files («#400 Can't download or generate the file», can_be_downloaded false) — the file kept in memory
   * had lost where it lies on the server. The message is asked for again (it brings that back), then the file once more
   */
  private void tgx101RefreshAndDownload () {
    final int fileId = file.id;
    final long chatId = this.chatId, messageId = this.messageId;
    setCurrentState(TdlibFilesManager.STATE_IN_PROGRESS, true);
    org.thunderdog.challegram.Tgx101Diag.mark("files: file " + fileId + " can't be downloaded — asking for message " + chatId + "/" + messageId + " again");
    tdlib.send(new TdApi.GetMessage(chatId, messageId), (message, error) -> tdlib.send(new TdApi.GetFile(fileId), (fresh, error2) -> tdlib.ui().post(() -> {
      boolean can = fresh != null && fresh.local.canBeDownloaded;
      String remoteId = fresh != null ? fresh.remote.id : file != null ? file.remote.id : null;
      org.thunderdog.challegram.Tgx101Diag.mark("files: file " + fileId + " after the message came again — " + (message == null ? "message error " + error + ", " : "") + (fresh == null ? "file error " + error2 : can ? "can be downloaded" : "still can't")
        + (fresh != null ? " (remote id " + (fresh.remote.id.isEmpty() ? "EMPTY" : fresh.remote.id.length() + " chars") + ", unique " + (fresh.remote.uniqueId.isEmpty() ? "EMPTY" : "kept") + ", uploaded " + fresh.remote.isUploadingCompleted + ", local path " + (fresh.local.path.isEmpty() ? "none" : "kept") + ")" : ""));
      if (file == null || file.id != fileId) return;
      if (can) {
        TdApi.File f = file;
        Td.copyTo(fresh, f);
        tdlib.files().downloadFile(f);
      } else if (remoteId != null && !remoteId.isEmpty()) {
        // the server's id is still known: the file is asked for anew by it — TDLib gives a file it can download
        tdlib.send(new TdApi.GetRemoteFile(remoteId, null), (remote, error3) -> tdlib.ui().post(() -> {
          boolean ok = remote != null && remote.local.canBeDownloaded;
          org.thunderdog.challegram.Tgx101Diag.mark("files: file " + fileId + " by its remote id → " + (remote == null ? "error " + error3 : "file " + remote.id + (ok ? ", can be downloaded" : ", still can't")));
          if (file == null || file.id != fileId) return;
          if (ok) {
            setFile(remote);
            tdlib.files().downloadFile(remote);
          } else {
            setCurrentState(TdlibFilesManager.STATE_PAUSED, true);
            org.thunderdog.challegram.tool.UI.showToast(org.thunderdog.challegram.R.string.Tgx101FileGone, android.widget.Toast.LENGTH_SHORT);
          }
        }));
      } else {
        setCurrentState(TdlibFilesManager.STATE_PAUSED, true);
        org.thunderdog.challegram.tool.UI.showToast(org.thunderdog.challegram.R.string.Tgx101FileGone, android.widget.Toast.LENGTH_SHORT);
      }
    })));
  }

  private boolean tgx101PerformClick (View view, boolean ignoreListener) {
    if (ignoreLoaderClicks && !(isVideoStreaming() && vsDownloadClickRect.contains(startX, startY))) {
      return !ignoreListener && listener != null && listener.onClick(this, view, file, messageId);
    }
    // (2026-12-22) a voice or music that failed to send: its play did nothing (never uploaded, see below) — it sends again
    if (!isTrack && !isFailed() && file != null && playPauseFile != null && ((Config.useCloudPlayback(playPauseFile) && !noCloud) || currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED)) {
      /*if (currentState == TGDownloadManager.STATE_PAUSED) {
        TGDownloadManager.instance().downloadFile(file);
      }*/
      if (file.remote.isUploadingCompleted || file.id == -1) {
        if (ignorePlayPauseClicks) {
          if (listener != null) {
            listener.onPlayPauseClick(this, view, file, messageId);
          }
        } else {
          TdlibManager.instance().player().playPauseMessage(tdlib, playPauseFile, playListBuilder);
        }
      }
      return true;
    }
    switch (currentState) {
      case TdlibFilesManager.STATE_PAUSED: {
        if (file != null) {
          if (!file.local.canBeDownloaded && chatId != 0 && messageId != 0) {
            tgx101RefreshAndDownload();
            return true;
          }
          tdlib.files().downloadFile(file);
          return true;
        }
        break;
      }
      case TdlibFilesManager.STATE_IN_PROGRESS: {
        if (file != null) {
          if (tdlib.cancelEditMessageMedia(chatId, messageId)) {
            return true;
          }
          if (file.remote.isUploadingActive || isSendingMessage) {
            tdlib.deleteMessagesIfOk(chatId, new long[] {messageId}, true);
          } else {
            tdlib.files().cancelDownloadOrUploadFile(file, false, true);
          }
          return true;
        }
        break;
      }
      case TdlibFilesManager.STATE_FAILED: {
        // TGx101: a tap on a media that didn't leave sends it again
        if (chatId != 0 && messageId != 0) {
          tdlib.tgx101SendAgain(chatId, messageId);
          return true;
        }
        break;
      }
      case TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED: {
        if (!ignoreListener && listener != null && listener.onClick(this, view, file, messageId)) {
          return true;
        }
        if (openFile()) {
          return true;
        }
        break;
      }
    }
    return false;
  }

  // Factor animation

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BITMAP: {
        setBitmapChangeFactor(factor);
        break;
      }
      case ANIMATOR_ALPHA: {
        setAlpha(factor);
        break;
      }
      case ANIMATOR_PROGRESS: {
        setProgressFactor(factor);
        break;
      }
      case ANIMATOR_PLAY_PAUSE: {
        setPlayPauseFactor(factor);
        break;
      }
      case ANIMATOR_CLOUD_HIDE: {
        setCloudReverseHideFactor(1f - factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BITMAP: {
        if (finalFactor == 1f) {
          if (bitmapAnimator != null) {
            bitmapAnimator.forceFactor(0f);
          }
          bitmapChangeFactor = 0f;
        }
        break;
      }
    }
  }


  // Icon animation

  private int currentBitmapRes;
  // (user's recording 2026-10-30 14:45 «когда голосовое отправилось, кнопка плэй мигнула»): the icon change shrank the old
  // icon away and grew the new one from nothing, so mid-way the button stood empty for a few frames. Now both are drawn
  // at once — the old fades and shrinks while the new fades in and grows
  private int tgx101OldBitmapRes;
  // private Bitmap currentBitmap;

  private void setBitmapChangeFactor (float factor) {
    if (this.bitmapChangeFactor != factor) {
      this.bitmapChangeFactor = factor;
      if (pendingBitmapRes != 0 && factor >= .5f) {
        currentBitmapRes = pendingBitmapRes;
        pendingBitmapRes = 0;
      }
      if (factor == 0f || factor == 1f) tgx101OldBitmapRes = 0;
    }
    invalidate();
  }

  private static final int ANIMATOR_BITMAP = 0;
  // private Bitmap pendingBitmap;
  private int pendingBitmapRes;
  private float bitmapChangeFactor;
  private FactorAnimator bitmapAnimator;

  private static final long CHANGE_DURATION = 210l;
  private static final long TGX101_SENT_DURATION = 460l; // 2026-12-11: as the reference — the cross shrinks away, the play grows from a dot
  private static final long ALPHA_DURATION = 240l;
  private static final long PROGRESS_DURATION = 210l;

  private static final Interpolator DECELERATE_INTERPOLATOR = new DecelerateInterpolator(.72f);

  private boolean ignoreAnimations;

  public void setIgnoreAnimations (boolean ignoreAnimations) {
    this.ignoreAnimations = ignoreAnimations;
  }
  
  private boolean shouldAnimate () {
    return viewProvider != null && viewProvider.hasAnyTargetToInvalidate() && !ignoreAnimations;
  }

  private void setIcon (int iconRes, boolean animated) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && currentBitmapRes != iconRes && (isTrack || playPauseFile != null)) {
      org.thunderdog.challegram.Tgx101Diag.mark("file button: icon " + currentBitmapRes + " → " + iconRes + ", animated " + animated + ", can " + shouldAnimate() + ", alpha " + alpha + ", msg " + messageId);
    }
    if (animated && shouldAnimate() && currentBitmapRes != iconRes && alpha == 1f) {
      this.pendingBitmapRes = iconRes;
      this.tgx101OldBitmapRes = currentBitmapRes;

      if (bitmapAnimator == null) {
        bitmapAnimator = new FactorAnimator(ANIMATOR_BITMAP, this, DECELERATE_INTERPOLATOR, CHANGE_DURATION, this.bitmapChangeFactor);
      } else if (bitmapAnimator.getFactor() > .5f) {
        bitmapAnimator.forceFactor(0f);
        this.bitmapChangeFactor = 0f;
      }
      bitmapAnimator.setDuration(iconRes == PLAY_ICON ? TGX101_SENT_DURATION : CHANGE_DURATION);
      bitmapAnimator.animateTo(1f);
    } else {
      if (bitmapAnimator != null) {
        bitmapAnimator.forceFactor(0f);
      }
      pendingBitmapRes = 0;
      bitmapChangeFactor = 0f;
      this.currentBitmapRes = iconRes;
      invalidate();
    }
  }

  /**
   * TGx101 (2026-12-11, the send of a voice filmed: the play stood full at once): the sent message's new content makes a
   * new button 70 ms into the old one's cross → play change — the new one goes on with that change from where it was
   */
  public void tgx101TakeOver (@Nullable FileProgressComponent old) {
    if (old != null && old != this && old.progressFactor > 0f && !isInProgress && alpha > 0f && currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      // the cross (and its ring) turning into the play is the progress factor going to 0 — it goes on from the old button's
      // (user 2026-12-22 «кружок заполняется, и он мигает повторно», journal 11:44:25.905 and .906): the content came twice
      // 100 ms into the turn, and each new button began it from the start — the ring and the cross flashed again. It goes on
      // from where the old one is, at the same pace: a decelerated turn left at f = (1 − u)² has 420 · √f ms to go
      final float from = Math.min(1f, old.progressFactor);
      currentProgress = visualProgress = 1f;
      checkProgressStyles();
      layoutProgress(); // the ring around the button, not the corner's small one
      setInProgress(true, false);
      progressAnimator = new FactorAnimator(ANIMATOR_PROGRESS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, Math.max(60L, (long) (420L * Math.sqrt(from))), from);
      setProgressFactor(from);
      setInProgress(false, true);
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("file button: new button goes on with cross → play from " + from);
    }
    if (old != null && old != this && (old.progressFactor > 0f || old.tgx101OldBitmapRes != 0 || old.isSendingMessage || old.isUploading())) {
      tgx101FromSend = true; // went up from here: no «download» cloud flashing in its corner (2026-12-11 «мигнуло справа»)
      completeCloud(false);
    }
    if (old != null && old != this && isInProgress && old.isInProgress && tgx101SendingVoice() && old.visualProgress > visualProgress) {
      setProgress(old.currentProgress, old.visualProgress); // still going up: the ring doesn't start over
    }
    if (old == null || old == this || old.bitmapAnimator == null || !old.bitmapAnimator.isAnimating() || old.tgx101OldBitmapRes == 0) return;
    int oldTarget = old.pendingBitmapRes != 0 ? old.pendingBitmapRes : old.currentBitmapRes;
    if (oldTarget != currentBitmapRes || pendingBitmapRes != 0) return;
    float f = old.bitmapChangeFactor;
    if (f <= 0f || f >= 1f) return;
    tgx101OldBitmapRes = old.tgx101OldBitmapRes;
    bitmapChangeFactor = f;
    bitmapAnimator = new FactorAnimator(ANIMATOR_BITMAP, this, DECELERATE_INTERPOLATOR, Math.max(60L, (long) (TGX101_SENT_DURATION * (1f - f))), f);
    bitmapAnimator.animateTo(1f);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("file button: new button goes on with the icon change from " + f);
    invalidate();
  }

  private <T extends View & DrawableProvider> void tgx101DrawIcon (Canvas c, T view, int res, int cx, int cy, float iconAlpha, float scale) {
    if (res == 0 || iconAlpha <= 0f) return;
    int save = Views.save(c);
    if (scale != 1f) c.scale(scale, scale, cx, cy);
    if (res == FileProgressComponent.PLAY_ICON && playPauseFile != null) {
      DrawAlgorithms.drawPlayPause(c, cx, cy, Screen.dp(13f), playPausePath, playPauseDrawFactor, playPauseDrawFactor = this.playPauseFactor, progressFactor, ColorUtils.alphaColor(iconAlpha, 0xffffffff));
    } else {
      Drawable drawable = Drawables.get(res); // own copy: its alpha is changed
      Paint paint = Paints.whitePorterDuffPaint();
      paint.setAlpha((int) (255f * iconAlpha));
      Drawables.draw(c, drawable, cx - drawable.getMinimumWidth() / 2f, cy - drawable.getMinimumHeight() / 2f, paint);
      paint.setAlpha(255);
    }
    Views.restore(c, save);
  }

  private static final int ANIMATOR_ALPHA = 1;
  private float alpha;
  private FactorAnimator alphaAnimator;

  private void setAlpha (float alpha, boolean animated) {
    if (animated && shouldAnimate() && (this.alpha != alpha || alphaAnimator != null)) {
      if (alphaAnimator == null) {
        alphaAnimator = new FactorAnimator(ANIMATOR_ALPHA, this, AnimatorUtils.DECELERATE_INTERPOLATOR, ALPHA_DURATION, this.alpha);
      }
      alphaAnimator.animateTo(alpha);
    } else {
      if (alphaAnimator != null) {
        alphaAnimator.forceFactor(alpha);
      }
      setAlpha(alpha);
    }
  }

  private void setAlpha (float alpha) {
    if (this.alpha != alpha) {
      this.alpha = alpha;
      invalidate();
    }
  }

  private static final int ANIMATOR_PROGRESS = 2;
  private float progressFactor;
  private FactorAnimator progressAnimator;
  private boolean isInProgress;
  private @Nullable ProgressComponent progress;

  private void setProgressFactor (float factor) {
    if (progressFactor != factor) {
      progressFactor = factor;
      if (isTrack) {
        layoutProgress();
      }
      invalidate();
    }
  }

  private int getProgressColor () {
    if (isTrack) {
      return ColorUtils.alphaColor(progressFactor * alpha, Theme.getColor(backgroundColor));
    } else {
      return ((int) (255f * progressFactor * alpha) << 24) | 0xffffff;
    }
  }

  private void setInProgress (boolean inProgress, boolean animated) {
    if (this.isInProgress != inProgress) {
      this.isInProgress = inProgress;

      if (progress == null) {
        progress = new ProgressComponent(context, Screen.dp(22f));
        progress.setProgress(currentProgress, false);
        progress.setIsPrecise();
        progress.forceColor(getProgressColor());
        checkProgressStyles();
        layoutProgress();
        if (useStupidInvalidate) {
          progress.setUseStupidInvalidate();
        }
        progress.setViewProvider(viewProvider);
      }

      if (animated && alpha > 0f) {
        if (progressAnimator == null) {
          progressAnimator = new FactorAnimator(ANIMATOR_PROGRESS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, PROGRESS_DURATION, progressFactor);
        }
        if (inProgress) progressAnimator.setDuration(PROGRESS_DURATION);
        progressAnimator.animateTo(inProgress ? 1f : 0f);
      } else {
        if (progressAnimator != null) {
          progressAnimator.forceFactor(inProgress ? 1f : 0f);
        }
        setProgressFactor(inProgress ? 1f : 0f);
      }
    }
  }

  public void notifyInvalidateTargetsChanged () {
    if (progress != null) {
      progress.restartAnimationIfNeeded();
    }
  }

  private float currentProgress, visualProgress;

  private boolean tgx101SendingVoice () {
    return isSendingMessage && fileType == TdlibFilesManager.DOWNLOAD_FLAG_VOICE;
  }

  /**
   * TGx101 (user 2026-12-16 and 2026-12-22, the send filmed: the ring filled nearly up, then began anew): a voice being
   * sent lies on the phone whole, and between its preparation and its upload the file is «loaded» — read as 100 %. The
   * ring shows the upload alone
   */
  private float tgx101SendProgress (float progress) {
    if (!isSendingMessage || file == null || file.remote == null || file.remote.isUploadingCompleted || file.remote.isUploadingActive) return progress;
    // (2026-12-22) the same for a document, music, a photo or a video whose file is whole here; one still being prepared
    // keeps the progress of its preparation
    return tgx101SendingVoice() || (file.local != null && file.local.isDownloadingCompleted) ? 0f : progress;
  }

  public void setProgress (float progress, float visualProgress) {
    if (tgx101SendingVoice() && currentState == TdlibFilesManager.STATE_IN_PROGRESS && visualProgress < this.visualProgress) return; // never back
    if (this.currentProgress != progress || this.visualProgress != visualProgress) {
      if (Log.isEnabled(Log.TAG_TDLIB_FILES) && Log.checkLogLevel(Log.LEVEL_INFO)) {
        Log.i(Log.TAG_TDLIB_FILES, "setProgress id=%d done=%d->%d%% visual=%d->%d%%", file != null ? file.id : 0, (int) (currentProgress * 100f), (int) (progress * 100f), (int) (this.visualProgress * 100f), (int) (visualProgress * 100f));
      }
      this.currentProgress = progress;
      this.visualProgress = visualProgress;
      if (this.progress != null) {
        this.progress.setProgress(visualProgress, shouldAnimate() && alpha > 0f);
      }
      if (listener != null && currentState == TdlibFilesManager.STATE_IN_PROGRESS) {
        listener.onProgress(file, progress);
      }
    }
  }

  public interface FallbackFileProvider {
    TdApi.File provideFallbackFile (TdApi.File file);
  }

  private @TdlibFilesManager.FileDownloadState int currentState;
  private boolean tgx101RingWait;

  public void setCurrentState (@TdlibFilesManager.FileDownloadState int state, boolean animated) {
    boolean needResetFile = false;
    if (isVideoStreaming() && vsOnDownloadedAnimator != null && (state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED || state == TdlibFilesManager.STATE_PAUSED || state == TdlibFilesManager.STATE_FAILED)) {
      vsOnDownloadedAnimator.setValue(state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED, animated && !isVideoStreamingCloudNeeded);
    }
    if (this.currentState == TdlibFilesManager.STATE_IN_PROGRESS && state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      boolean ringBehind = visualProgress < .97f && animated && shouldAnimate() && alpha > 0f;
      setProgress(1f, 1f);
      if (ringBehind && !tgx101RingWait) {
        // (2026-12-11 the reference's send: its ring runs to the full circle, then the button changes; ours jumped at once)
        tgx101RingWait = true;
        final int want = state;
        UI.post(() -> {
          tgx101RingWait = false;
          if (this.currentState == TdlibFilesManager.STATE_IN_PROGRESS) setCurrentState(want, true);
        }, 180);
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("file button: ring runs to full first, file " + (file != null ? file.id : 0));
        return;
      }
    } else if (
        (this.currentState != TdlibFilesManager.STATE_IN_PROGRESS && state == TdlibFilesManager.STATE_IN_PROGRESS) ||
        (this.currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED && state == TdlibFilesManager.STATE_PAUSED)
      ) {
      float progress = tgx101SendProgress(TD.getFileProgress(file));
      float fullProgress = tgx101SendProgress(TD.getFileProgress(file, true));
      setProgress(progress, progress);
      if (fullProgress != progress) {
        setProgress(fullProgress, fullProgress);
      }
      needResetFile = state == TdlibFilesManager.STATE_PAUSED;
    }
    int oldState = currentState;
    this.currentState = state;
    if (this.listener != null) {
      this.listener.onStateChanged(file, state);
    }
    animated = animated && shouldAnimate();
    switch (state) {
      case TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED: {
        // (user's video 2026-11-06 15:53 «облако мелькает»): a file just sent showed the «downloaded» cloud for a frame in its
        // button; a file that has just been uploaded is ours already — no cloud for it
        completeCloud(animated && !tgx101Uploaded);
        tgx101Uploaded = false;
        if (downloadedIconRes != 0) {
          setIcon(downloadedIconRes, animated);
          if (animated && playPauseFile != null && isInProgress) {
            // (2026-12-11, the reference's send filmed: its cross turns into the play over ~0.4 s, ours over 0.2 s)
            if (progressAnimator == null) progressAnimator = new FactorAnimator(ANIMATOR_PROGRESS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, PROGRESS_DURATION, progressFactor);
            progressAnimator.setDuration(420L);
          }
          setInProgress(false, animated);
        } else {
          setAlpha(0f, animated);
        }
        if (animated) {
          invalidateContent();
        }
        break;
      }
      case TdlibFilesManager.STATE_FAILED: {
        completeCloud(false);
        setInProgress(false, animated);
        setIcon(R.drawable.baseline_replay_24, animated);
        setAlpha(1f, animated); // TGx101: hidden by «downloaded» before (a photo or a video whose file is on the device)
        // TODO setIcon();
        break;
      }
      case TdlibFilesManager.STATE_IN_PROGRESS: {
        completeCloud(false);
        if (isUploading()) tgx101Uploaded = true;
        setIcon(getCancelIcon(), animated);
        setInProgress(true, animated);
        setAlpha(1f, animated);
        break;
      }
      case TdlibFilesManager.STATE_PAUSED: {
        completeCloud(false);
        if (oldState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
          invalidateContent();
        }
        setIcon(pausedIconRes, animated);
        setInProgress(false, animated);
        setAlpha(1f, animated);
        break;
      }
    }
    if (needResetFile && fallbackFileProvider != null) {
      TdApi.File newFile = fallbackFileProvider.provideFallbackFile(file);
      if (newFile != null) {
        setFile(newFile);
      }
    }
  }

  private int getCancelIcon() {
    if (isVideoStreaming()) {
      if (isVideoStreamingSmallUi()) {
        return R.drawable.deproko_baseline_close_10;
      } else {
        return R.drawable.deproko_baseline_close_18;
      }
    } else {
      return R.drawable.deproko_baseline_close_24;
    }
  }

  // Drawing

  private boolean useStupidInvalidate;

  public void setUseStupidInvalidate () {
    useStupidInvalidate = true;
    if (progress != null) {
      progress.setUseStupidInvalidate();
    }
  }

  public void invalidate () {
    if (viewProvider != null) {
      if (useStupidInvalidate) {
        viewProvider.invalidate();
      } else {
        int radius = getRadius();
        int cx = centerX();
        int cy = centerY();
        viewProvider.invalidate(cx - radius / 2, cy - radius / 2, cx + radius / 2, cy + radius / 2);
      }
    }
  }

  public void invalidateContent () {
    if (invalidateContentReceiver) {
      if ((viewProvider == null || !viewProvider.invalidateContent(this))) {
        Log.i("Warning: FileProgressComponent.invalidateContent ignored");
      }
    }
  }

  private static final float MIN_SCALE = .65f;

  public float getBackgroundAlpha () {
    return this.alpha * requestedAlpha;
  }

  private @Nullable TGMessage backgroundColorProvider;

  public void setBackgroundColorProvider (@NonNull TGMessage msg) {
    this.backgroundColorProvider = msg;
  }

  private float calculateCloudHideFactor () {
    if (currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      return 1f * (1f - cloudReverseHideFactor);
    } else {
      return 0f;
    }
  }

  private float calculateCloudDoneFactor () {
    if (currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      if (bitmapAnimator != null && bitmapAnimator.isAnimating()) {
        return bitmapChangeFactor <= .5f ? 0f : (bitmapChangeFactor - .5f) / .5f;
      }
      return 1f;
    }
    return 0f;
  }

  private float cloudReverseHideFactor;
  private boolean tgx101FromSend; // made in place of the sending button: its file is ours, no cloud while it stays downloaded
  private boolean tgx101Uploaded; // the file went up from here: its «done» is a sent file, not a downloaded one
  private FactorAnimator cloudHideAnimator;
  private static final int ANIMATOR_CLOUD_HIDE = 4;

  private void setCloudReverseHideFactor (float factor) {
    if (this.cloudReverseHideFactor != factor) {
      this.cloudReverseHideFactor = factor;
      invalidate();
    }
  }

  private void completeCloud (boolean animated) {
    if (playPauseFile == null) {
      return;
    }
    if (animated) {
      if (cloudHideAnimator == null) {
        cloudHideAnimator = new FactorAnimator(ANIMATOR_CLOUD_HIDE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
        cloudHideAnimator.setStartDelay(2000l);
      } else {
        cloudHideAnimator.forceFactor(0f);
      }
      cloudReverseHideFactor = 1f;
      cloudHideAnimator.animateTo(1f);
    } else {
      if (cloudHideAnimator != null) {
        cloudHideAnimator.forceFactor(0f);
      }
      cloudReverseHideFactor = 0f;
    }
  }

  private float calculateCloudFactor () {
    if (currentState == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      return 1f - cloudReverseHideFactor;
    } else {
      return progressFactor;
    }
  }

  private static Path triangleSmall, triangleBig;

  private void drawCloudState (Canvas c, float alpha) {
    float hideFactor = calculateCloudHideFactor();
    if (hideFactor == 1f) {
      return;
    }
    // (user 2026-11-24 «зачем облако, если в кнопке и так бежит бегунок с крестиком»): a voice note or track being sent
    // shows its progress in the button itself — the cloud only for a file coming down (a sent one whose copy is gone
    // is downloaded again: there the cloud alone says so, it stays)
    if (tgx101OwnNotComing() || isSendingMessage || isUploading() || (tgx101Uploaded && currentState != TdlibFilesManager.STATE_PAUSED) || (tgx101FromSend && currentState != TdlibFilesManager.STATE_PAUSED)
      // (user 2026-12-11 22:1x «что там снизу появляется на иконке плэй после отправки?», filmed: the button is made once
      // more after the send, without the mark above — the cloud ran its «done» in the corner): our own sent voice whose
      // file lies on the phone never needs the cloud
      || (playPauseFile != null && playPauseFile.isOutgoing && file != null && file.local.isDownloadingCompleted)
      // (user 2026-12-13 11:04 «опять белая точка на кнопке плэй», filmed 11:46: the server's copy of the sent voice comes
      // as a new file whose local part is not filled yet — the corner circle stood ~2 s) our own voice shows the cloud
      // only while it is really coming down again
      || (playPauseFile != null && playPauseFile.isOutgoing && currentState != TdlibFilesManager.STATE_IN_PROGRESS)) {
      return;
    }

    // alpha *= (1f - hideFactor);

    // int radius = (right - left) / 2;
    int centerX = centerX();
    int centerY = centerY();

    // float cloudFactor = calculateCloudFactor();

    int x = centerX;
    int y = centerY;

    int originRadius;
    int fillingPadding;

    if (isTrack) {
      int toRadius = Screen.dp(12f);
      originRadius = Screen.dp(7f);
      originRadius += (toRadius - originRadius) * progressFactor;
      fillingPadding = 0;
    } else if (isVideoStreaming()) {
      int radius = Screen.dp(20f); // 28f full
      x += radius;
      y += radius;
      originRadius = Screen.dp(5f);
      fillingPadding = (int) (Screen.dp(1.5f) * alpha * (1f - hideFactor));
    } else {
      double radians = Math.toRadians(45f);
      int radius = (right - left) / 2;

      x += (int) ((double) radius * Math.sin(radians));
      y += (int) ((double) radius * Math.cos(radians));

      originRadius = Screen.dp(5f);
      fillingPadding = (int) (Screen.dp(1.5f) * alpha * (1f - hideFactor));
    }

    int cloudColor;
    if (backgroundColorIsId) {
      cloudColor = Theme.getColor(backgroundColor);
    } else {
      float colorFactor = playPauseFactor;
      int activeColor = colorFactor != 0f ? Theme.getColor(ColorId.file) : 0;
      int inactiveColor = colorFactor != 1f ? (backgroundColorProvider != null ? backgroundColorProvider.getDecentIconColor() : Theme.getColor(ColorId.iconLight)) : 0;
      cloudColor = ColorUtils.fromToArgb(inactiveColor, activeColor, colorFactor);
    }
    int fillingColor;
    if (backgroundColorProvider != null) {
      fillingColor = backgroundColorProvider.getContentReplaceColor();
    } else {
      fillingColor = ColorUtils.alphaColor(alpha, Theme.fillingColor());
    }

    if (!isTrack || progressFactor <= 1f) {
      float circleFactor = 1f - (alpha * (1f - hideFactor)) * (isTrack ? 1f - progressFactor : 1f);
      int radius = (int) (originRadius * (1f - hideFactor));
      DrawAlgorithms.drawCloud(c, x, y, radius, circleFactor, ColorUtils.alphaColor(alpha, cloudColor), fillingPadding, fillingColor, isVideoStreaming());

      if (isTrack) {
        int color = Theme.fillingColor();
        c.drawCircle(x, y, (radius + Screen.dp(1f)) * progressFactor, Paints.fillingPaint(color));
        // c.drawCircle(x, y, (radius - Screen.dp(1f)), Paints.strokeBigPaint(U.alphaColor(progressFactor, color)));
      }
    }

    if (isTrack) {
      int size = (int) (Screen.dp(6.5f) * (progressFactor));
      int left = x - size / 2;
      int top = y - size / 2;
      c.drawLine(left, top, left + size, top + size, Paints.getProgressPaint(cloudColor, Screen.dp(2f)));
      c.drawLine(left, top + size, left + size, top, Paints.getProgressPaint(cloudColor, Screen.dp(2f)));
    }

    alpha *= (1f - progressFactor) * (1f - hideFactor);

    if (alpha == 0f) {
      return;
    }

    switch (currentState) {
      case TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED: {
        float factor = calculateCloudDoneFactor();
        if (factor == 0f) {
          break;
        }

        int size, h1max, w2max;

        if (isTrack) {
          size = Screen.dp(2f);
          h1max = Screen.dp(2.5f) + size;
          w2max = Screen.dp(5.5f);
        } else {
          size = Screen.dp(2f);
          h1max = Screen.dp(2f) + size;
          w2max = Screen.dp(4.5f);
        }

        int totalDistance = (int) ((h1max + w2max) * factor);

        int h = totalDistance < h1max ? totalDistance : h1max;
        int w = totalDistance >= h1max ? totalDistance - h1max : 0;

        int cx = x; int cy = y;

        int progressColor = isTrack ? ColorUtils.alphaColor(alpha, Theme.fillingColor()) : ((int) (255f * alpha) << 24) | 0xffffff;

        if (totalDistance > 0) {
          c.save();
          int tx = -Screen.dp(2f);
          int ty = isTrack ? Screen.dp(2.25f) : Screen.dp(2.15f);
          float scale = 1f - hideFactor;
          if (scale != 1f) {
            c.scale(scale, scale, x, y);
          }
          c.translate(tx, ty);
          c.rotate(-45f, cx + tx, cy + ty);
          c.drawRect(cx, cy, cx + size, cy + h, Paints.fillingPaint(progressColor));
          if (w > 0) {
            c.drawRect(cx + size, cy + h - size, cx + size + w, cy + h, Paints.fillingPaint(progressColor));
          }
          c.restore();
        }

        break;
      }
      default: {
        int color;
        Path path;

        int length, cy;
        if (isTrack) {
          color = ColorUtils.alphaColor(alpha, Theme.fillingColor());
          if (triangleBig == null) {
            int width = Screen.dp(9f);
            int height = Screen.dp(4f);
            triangleBig = new Path();
            triangleBig.setFillType(Path.FillType.EVEN_ODD);
            triangleBig.moveTo(-width / 2, 0);
            triangleBig.lineTo(width / 2, 0);
            triangleBig.lineTo(0, height);
            triangleBig.close();
          }
          path = triangleBig;

          length = Screen.dp(3.5f);
          cy = y - (length / 2 + Screen.dp(1f)) + Screen.dp(.2f);
        } else {
          color = ColorUtils.color((int) (255f * alpha), 0xffffffff);
          if (triangleSmall == null) {
            int width = Screen.dp(7f);
            int height = Screen.dp(3f);
            triangleSmall = new Path();
            triangleSmall.setFillType(Path.FillType.EVEN_ODD);
            triangleSmall.moveTo(-width / 2, 0);
            triangleSmall.lineTo(width / 2, 0);
            triangleSmall.lineTo(0, height);
            triangleSmall.close();
          }
          path = triangleSmall;

          length = Screen.dp(2.5f);
          cy = y - (length / 2 + Screen.dp(1f)) + Screen.dp(.2f);
        }

        c.drawRect(x - length / 2, cy, x + length / 2, cy + length, Paints.fillingPaint(color));

        c.save();
        c.translate(x, cy + length);
        c.drawPath(path, Paints.fillingPaint(color));
        c.restore();
        break;
      }
    }

  }

  private boolean isTrack, isTrackCurrent;

  public void setIsTrackCurrent (boolean isCurrent) {
    if (this.isTrackCurrent != isCurrent) {
      this.isTrackCurrent = isCurrent;
      if (isTrackCurrent) {
        setPlayPauseFactor(isPlaying ? 1f : 0f, false);
      }
    }
  }

  public void setIsTrack (boolean detachListener) {
    isTrack = true;
    checkProgressStyles();
    layoutProgress(); // TGx101: music keeps the corner ring (a voice has none)
    if (detachListener) {
      TdlibManager.instance().player().removeTrackListener(tdlib, playPauseFile, this);
    }
  }

  public boolean isTrack () {
    return isTrack;
  }

  public void drawPlayPause (Canvas c, int cx, int cy, float alpha, boolean applyNewFactor) {
    float drawFactor = playPauseDrawFactor;
    float factor;
    if (applyNewFactor || (playPauseFactor > 0f && playPauseFactor < 1f)) {
      factor = this.playPauseDrawFactor = this.playPauseFactor;
    } else if (drawFactor == -1f) {
      factor = this.playPauseDrawFactor = 1f;
    } else {
      factor = drawFactor;
    }
    DrawAlgorithms.drawPlayPause(c, cx, cy, Screen.dp(13f), playPausePath, drawFactor, factor, progressFactor, ColorUtils.alphaColor(alpha, 0xffffffff));
  }

  public <T extends View & DrawableProvider> void drawClipped (T view, final Canvas c, RectF clipRect, float translateDx) {
    vsTranslateDx = translateDx;
    vsClipRect.set(clipRect);
    draw(view, c);
  }

  public void setPaddingCompensation (int selectionPadding) {
    vsPadding = selectionPadding;
  }

  public <T extends View & DrawableProvider> void draw (T view, final Canvas c) {
    // (user 2026-12-22) a voice or music that failed to send shows «send again» as a video does, not the play
    final boolean cloudPlayback = Config.useCloudPlayback(playPauseFile) && !noCloud && !isFailed();
    final float playPauseAlpha = this.alpha * requestedAlpha;
    final float alpha = this.alpha * (isVideoStreaming() ? cloudAlpha : requestedAlpha);
    final boolean drawContent = file != null && alpha > 0f && !isTrack;
    boolean isCanvasAltered = false;
    if (drawContent) {
      int cx = centerX();
      int cy = centerY();

      if (isVideoStreaming()) {
        if (vsDownloadRect.width() == 0) {
          updateVsRect();
        }

        cx = vsDownloadRect.centerX();
        cy = vsDownloadRect.centerY();
      }

      final int fillingColor;
      if (playPauseAlpha == 1f) {
        fillingColor = backgroundColorIsId ? Theme.getColor(backgroundColor) : backgroundColor;
      } else {
        fillingColor = ColorUtils.alphaColor(playPauseAlpha, backgroundColorIsId ? Theme.getColor(backgroundColor) : backgroundColor);
      }

      if (isVideoStreaming()) {
        c.drawCircle(centerX(), centerY(), Screen.dp(videoStreamingUiMode == STREAMING_UI_MODE_LARGE ? DEFAULT_RADIUS : DEFAULT_STREAMING_RADIUS), Paints.fillingPaint(fillingColor));
        drawPlayPause(c, centerX(), centerY(), playPauseAlpha, true);

        if (!vsClipRect.isEmpty() && !isVideoStreamingCloudNeeded) {
          c.save();
          c.clipRect(vsClipRect);
          c.translate(vsTranslateDx, 0);
          isCanvasAltered = true;
        }

        if (isVideoStreamingCloudNeeded) {
          drawCloudState(c, playPauseAlpha);
        }
      } else {
        c.drawCircle(cx, cy, getRadius(), Paints.fillingPaint(fillingColor));
      }

      if (cloudPlayback && tgx101OldBitmapRes != 0 && bitmapChangeFactor > 0f && bitmapChangeFactor < 1f) {
        // (2026-12-11, the send filmed: the play stood full at once — this way draws it, not the icon change) the cross
        // shrinks away, the play grows from a dot, as the reference
        float out = Math.min(1f, bitmapChangeFactor / .6f), in = Math.max(0f, (bitmapChangeFactor - .3f) / .7f);
        tgx101DrawIcon(c, view, tgx101OldBitmapRes, cx, cy, playPauseAlpha * (1f - out), 1f - .8f * out);
        int save = Views.save(c);
        float sc = .2f + .8f * in;
        c.scale(sc, sc, cx, cy);
        drawPlayPause(c, cx, cy, playPauseAlpha * Math.min(1f, in * 1.5f), true);
        Views.restore(c, save);
        invalidate();
      } else if (cloudPlayback) {
        drawPlayPause(c, cx, cy, playPauseAlpha, true);
      } else if (currentBitmapRes != 0 && (currentBitmapRes != downloadedIconRes || !hideDownloadedIcon) && !(isVideoStreaming() && isVideoStreamingCloudNeeded)) {
        boolean ignoreScale = isVideoStreaming() && !isVideoStreamingSmallUi() && vsOnDownloadedAnimator != null && vsOnDownloadedAnimator.isAnimating();
        Paint bitmapPaint = Paints.whitePorterDuffPaint();

        final boolean crossFade = tgx101OldBitmapRes != 0 && bitmapChangeFactor > 0f && bitmapChangeFactor < 1f;
        final float initScaleFactor = crossFade ? 0f : bitmapChangeFactor <= .5f ? (bitmapChangeFactor / .5f) : (1f - (bitmapChangeFactor - .5f) / .5f);
        if (crossFade) {
          // old icon: out; new icon: in — overlapping, so the button is never empty
          int newRes = pendingBitmapRes != 0 ? pendingBitmapRes : currentBitmapRes;
          // (2026-12-11 the reference's send: the cross shrinks to nothing first, the play grows from a dot after it)
          float out = Math.min(1f, bitmapChangeFactor / .6f), in = Math.max(0f, (bitmapChangeFactor - .3f) / .7f);
          tgx101DrawIcon(c, view, tgx101OldBitmapRes, cx, cy, alpha * (1f - out), ignoreScale ? 1f : 1f - .8f * out);
          tgx101DrawIcon(c, view, newRes, cx, cy, alpha * Math.min(1f, in * 1.5f), ignoreScale ? 1f : .2f + .8f * in);
        } else {
        final float scaleFactor = (ignoreScale) ? 0f : initScaleFactor;
        final float bitmapAlpha = alpha * (1f - initScaleFactor);

        if (bitmapAlpha != 1f) {
          bitmapPaint.setAlpha((int) (255f * bitmapAlpha));
        }
        int saveCount = -1;

        final boolean needRestore = scaleFactor != 0f;
        if (needRestore) {
          saveCount = Views.save(c);
          final float scale = MIN_SCALE + (1f - MIN_SCALE) * (1f - scaleFactor);
          c.scale(scale, scale, cx, cy);
        }

        if (currentBitmapRes == FileProgressComponent.PLAY_ICON && playPauseFile != null) {
          DrawAlgorithms.drawPlayPause(c, cx, cy, Screen.dp(13f), playPausePath, playPauseDrawFactor, playPauseDrawFactor = this.playPauseFactor, progressFactor, ColorUtils.alphaColor(bitmapAlpha, 0xffffffff));
        } else {
          Drawable drawable;

          // need unique icon ref because of mutate() workaround
          if (bitmapAlpha != 1f) {
            if (vsUniqueIconRef != null && vsUniqueIconRefId == currentBitmapRes) {
              drawable = vsUniqueIconRef;
            } else {
              vsUniqueIconRefId = currentBitmapRes;
              drawable = vsUniqueIconRef = Drawables.get(currentBitmapRes);
            }
          } else {
            // clear ref
            vsUniqueIconRefId = 0;
            vsUniqueIconRef = null;
            drawable = view.getSparseDrawable(currentBitmapRes, 0);
          }

          Icons.drawBitmapOrVector(
            c,
            currentBitmapRes,
            drawable,
            needRestore,
            cx - drawable.getMinimumWidth() / 2f,
            cy - drawable.getMinimumHeight() / 2f,
            bitmapPaint
          );
        }

        if (bitmapAlpha != 1f) {
          bitmapPaint.setAlpha(255);
        }

        if (needRestore) {
          Views.restore(c, saveCount);
        }
        }
      }
    }
    if (cloudPlayback) {
      drawCloudState(c, playPauseAlpha);
    }
    if (progress != null && !isVideoStreamingProgressHidden) {
      progress.setAlpha(alpha);
      progress.forceColor(getProgressColor());
      progress.draw(c);
    }
    if (isCanvasAltered) {
      c.restore();
    }
  }

  // Video streaming UI stuff

  private void updateVsRect () {
    int startX = left + Screen.dp(videoStreamingUiMode == STREAMING_UI_MODE_EXTRA_SMALL ? 4f : videoStreamingUiMode == STREAMING_UI_MODE_SMALL ? 8f : 14f) - vsPadding;
    int startY = top + Screen.dp(videoStreamingUiMode == STREAMING_UI_MODE_EXTRA_SMALL ? 3f : videoStreamingUiMode == STREAMING_UI_MODE_SMALL ? 6f : 12f) + (isVideoStreamingOffsetNeeded ? Screen.dp(16f) : 0) - vsPadding;
    vsDownloadRect.set(
      startX, startY, startX + (getRadius() * 2), startY + (getRadius() * 2)
    );
  }

  // Download stuff

  public boolean downloadAutomatically (long chatId) {
    if (file != null) {
      TdApi.Chat chat = tdlib.chat(chatId);
      if (chat != null) {
        return downloadAutomatically(chat.type);
      }
    }
    return false;
  }

  public void downloadIfNeeded () {
    if (file != null && (currentState == TdlibFilesManager.STATE_PAUSED || !tdlib.files().hasPendingOperation(file.id))) {
      tdlib.files().downloadFile(file);
    }
  }

  public boolean downloadAutomatically () {
    return downloadAutomatically(null);
  }

  public boolean downloadAutomatically (@Nullable TdApi.ChatType chatType) {
    // TGx101 (user 2026-10-27): a channel's own «Media in this channel» rules come first
    if (file != null && chatId != 0) {
      Boolean own = org.thunderdog.challegram.data.Tgx101ChatMedia.download(tdlib, chatId, fileType, file.size);
      if (own != null) {
        if (!own) return false;
        if (!TD.isFileLoaded(file)) tdlib.files().downloadFile(file);
        return true;
      }
    }
    return file != null && tdlib.files().downloadAutomatically(file, chatType, fileType, currentState == TdlibFilesManager.STATE_PAUSED);
  }

  public void pauseDownload (boolean weak) {
    if (file != null && currentState == TdlibFilesManager.STATE_IN_PROGRESS) {
      tdlib.files().cancelDownloadOrUploadFile(file, weak, false);
    }
  }

  @Override
  public void performDestroy () {
    isDestroyed = true;
    if (file != null) {
      tdlib.files().unsubscribe(file.id, this);
    }
    if (playPauseFile != null) {
      TdlibManager.instance().player().removeTrackListener(tdlib, playPauseFile, this);
    }
    /*setCurrentView(null);*/
  }

  private static final boolean NEED_GENERATION_PROGRESS = false;
  private static final float GENERATION_PROGRESS_PART = .35f;

  private float getVisualProgress (float progress) {
    if (useGenerationProgress) {
      if (progress > 0f) {
        return GENERATION_PROGRESS_PART + progress * (1f - GENERATION_PROGRESS_PART);
      } else if (!StringUtils.isEmpty(file.local.path)) {
        VideoGen.Entry entry = tdlib.filegen().getVideoProgress(file.local.path);
        float localProgress = entry != null ? (float) entry.getProgress() : 1f;
        return localProgress == 1f ? GENERATION_PROGRESS_PART + progress * (1f - GENERATION_PROGRESS_PART) : localProgress * GENERATION_PROGRESS_PART;
      } else {
        return 0f;
      }
    }
    return progress;
  }

  @Override
  public void onFileLoadProgress (TdApi.File file) {
    boolean triggerGenerationFinish = !isDownloaded && file.local.isDownloadingCompleted;
    Td.copyTo(file, this.file);
    final float progress = tgx101SendProgress(TD.getFileProgress(file));
    float visualProgress = getVisualProgress(progress);
    handler.sendMessage(Message.obtain(handler, SET_PROGRESS, Float.floatToIntBits(progress), Float.floatToIntBits(visualProgress), this));
    if (triggerGenerationFinish) {
      isDownloaded = true;
      if (invalidateContentReceiver) {
        handler.sendMessage(Message.obtain(handler, INVALIDATE_CONTENT_RECEIVER, this));
      }
    }
  }

  @Override
  public void onFileLoadStateChanged (Tdlib tdlib, int fileId, @TdlibFilesManager.FileDownloadState int state, @Nullable TdApi.File downloadedFile) {
    boolean isUI = Looper.getMainLooper() == Looper.myLooper();
    if (state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      if (downloadedFile != null) {
        if (file != null) {
          Td.copyTo(downloadedFile, file);
        }
        if (invalidateContentReceiver) {
          handler.sendMessage(Message.obtain(handler, INVALIDATE_CONTENT_RECEIVER, this));
        }
      }
    } else if (downloadedFile != null && file != null) {
      Td.copyTo(downloadedFile, file);
    }
    // (2026-12-22: «downloaded» too — a failed video's file is here, and after a restart its «send again» was gone)
    if (tgx101FailedMessage && (state == TdlibFilesManager.STATE_PAUSED || state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED)) {
      state = TdlibFilesManager.STATE_FAILED;
    }
    if (isUI) {
      setCurrentState(state, shouldAnimate());
    } else {
      handler.sendMessage(Message.obtain(handler, CHANGE_CURRENT_STATE, state, 0, this));
    }
  }

  /*@Override
  public void onFileGenerationProgress (int fileId, int ready, int size) {
    if (file != null && file.id == fileId) {
      file.local.downloadedSize = ready; // .localSize = ready;
      file.size = size;
      // if (useGenerationProgress) {
        onFileLoadProgress(file);
      // }
    }
  }*/

  @Override
  public void onFileGenerationFinished (@NonNull TdApi.File file) {
    if (this.file != null) {
      Td.copyTo(file, this.file);
      if (invalidateContentReceiver) {
        handler.sendMessage(Message.obtain(handler, INVALIDATE_CONTENT_RECEIVER, this));
      }
    }
  }
}
