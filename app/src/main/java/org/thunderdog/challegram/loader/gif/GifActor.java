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
 * File created on 01/03/2016 at 12:16
 */
package org.thunderdog.challegram.loader.gif;

import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessageSticker;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.ui.EmojiMediaListController;
import org.thunderdog.challegram.ui.StickersListController;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.ViewUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.reference.ReferenceList;
import tgx.td.Td;

@SuppressWarnings ("JniMissingFunction")
public class GifActor implements GifState.Callback, TGPlayerController.TrackChangeListener {
  private static final int FLAG_CANCELLED = 1;
  private static final int FLAG_LOADING_FILE = 1 << 1;
  private static final int FLAG_AWAITING = 1 << 2;
  private static final int FLAG_AWAITING_FROM_RESTART = 1 << 3;

  private static final int LOTTIE_CACHE_NONE = 0;
  private static final int LOTTIE_CACHE_CREATING = 1;
  private static final int LOTTIE_CACHE_CREATED = 2;
  private static final int LOTTIE_CACHE_ERROR = 3;

  private volatile int flags;
  private volatile long nativePtr;
  private final GifFile file;
  private final Object gifLock = new Object();
  private @Nullable GifState gif;
  private final long[] metadata;
  private final double[] lottieMetadata;
  private final GifThread thread;
  private final boolean isLottie;
  private int lottieCacheState = LOTTIE_CACHE_NONE;

  public boolean isLottie () {
    return isLottie;
  }

  private final Client.ResultHandler remoteFileHandler;
  private final Client.ResultHandler fileLoadHandler;

  private final double maxFrameRate;

  private final boolean isPlayOnce;

  public GifActor (final GifFile file, GifThread thread) {
    this.isPlayOnce = file.isPlayOnce();
    file.setVibrationPattern(Emoji.VIBRATION_PATTERN_NONE);
    // TGx101 (user 2026-12-10 «сколько кадров в секунду рисуешь смайлики?»): the panels' previews were meant to go up to
    // 60 fps, but every optimised file was capped at 30 right here — and its lottie cache kept only every other frame
    int mode = file.getOptimizationMode();
    boolean panel = (mode == GifFile.OptimizationMode.STICKER_PREVIEW || mode == GifFile.OptimizationMode.EMOJI_PREVIEW) && !tgx101LowRam();
    this.maxFrameRate = (file.hasOptimizations() && !panel) || Settings.instance().getNewSetting(Settings.SETTING_FLAG_LIMIT_STICKERS_FPS) ? REDUCED_MAX_FRAME_RATE : DEFAULT_MAX_FRAME_RATE;
    this.isLottie = file.getGifType() == GifFile.TYPE_TG_LOTTIE;
    this.metadata = new long[N.DECODER_METADATA_ARRAY_SIZE];
    this.lottieMetadata = new double[3];
    this.thread = thread;
    this.file = file;
    this.isPlaybackFrozen = isFrozen(file);

    this.remoteFileHandler = new Client.ResultHandler() {
      @Override
      public void onResult (TdApi.Object object) {
        switch (object.getConstructor()) {
          case TdApi.File.CONSTRUCTOR: {
            TdApi.File resultFile = (TdApi.File) object;
            Td.copyTo(resultFile, file.getFile());
            if (resultFile.local.isDownloadingCompleted) {
              dispatchFileLoaded(resultFile);
            } else {
              flags |= FLAG_LOADING_FILE;
              if (!resultFile.local.isDownloadingActive) {
                if (!Config.DEBUG_DISABLE_DOWNLOAD) {
                  file.tdlib().client().send(new TdApi.DownloadFile(resultFile.id, TdlibFilesManager.PRIORITY_GIFS, 0, 0, false), fileLoadHandler);
                }
              }
            }
            break;
          }
          case TdApi.Error.CONSTRUCTOR: {
            Log.e(Log.TAG_GIF_LOADER, "GetFileRemote failed: %s", TD.toErrorString(object));
            break;
          }
        }
      }
    };
    this.fileLoadHandler = object -> {
      switch (object.getConstructor()) {
        case TdApi.File.CONSTRUCTOR: {
          TdApi.File resultFile = (TdApi.File) object;
          Td.copyTo(resultFile, file.getFile());
          if (resultFile.local.isDownloadingCompleted) {
            dispatchFileLoaded(resultFile);
          } else if (!resultFile.local.isDownloadingActive) {
            Log.e(Log.TAG_GIF_LOADER, "DownloadFile ignored: %s", resultFile);
          }
          break;
        }
        case TdApi.Ok.CONSTRUCTOR: {
          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          Log.e(Log.TAG_GIF_LOADER, "DownloadFile failed: %s", TD.toErrorString(object));
          break;
        }
      }
    };

    if (file.isRoundVideo()) {
      isPlayingRoundVideo = TdlibManager.instance().player().isPlayingRoundVideo();
      TdlibManager.instance().player().addTrackChangeListener(this);
    }

    addFreezeCallback(this);
  }

  private void setPlaybackFrozen (boolean isFrozen) {
    if (this.isPlaybackFrozen != isFrozen) {
      this.isPlaybackFrozen = isFrozen;
      if (!isFrozen) {
        onRequestNextFrame();
      }
    }
  }

  private volatile boolean isPlayingRoundVideo, isPlaybackFrozen, seekToStart;

  @Override
  public void onTrackChanged (Tdlib tdlib, @Nullable TdApi.Message newTrack, int fileId, int state, float progress, boolean byUser) {
    boolean newIsFrozen = state != TGPlayerController.STATE_NONE;
    if (isPlayingRoundVideo != newIsFrozen || newIsFrozen) {
      isPlayingRoundVideo = newIsFrozen;
      GifState gif = this.gif;
      if (gif != null) {
        gif.setFrozen(isPlayingRoundVideo && lastTimeStamp == 0);
      }
      onRequestNextFrame();
    }
  }

  // GifBridge thread
  // called only once
  public void act () {
    TdApi.File file = this.file.getFile();

    boolean isLoaded = this.file.tdlib() == null ? TD.isFileLoaded(file) : TD.isFileLoadedAndExists(file);
    if (isLoaded) {
      onLoad(file);
      return;
    }

    setHoldsTdlib(true);
    if (this.file instanceof GifFileRemote) {
      this.file.tdlib().client().send(new TdApi.GetRemoteFile(file.remote.id, new TdApi.FileTypeAnimation()), remoteFileHandler);
    } else {
      flags |= FLAG_LOADING_FILE;
      if (!Config.DEBUG_DISABLE_DOWNLOAD) {
        this.file.tdlib().client().send(new TdApi.DownloadFile(file.id, TdlibFilesManager.PRIORITY_GIFS, 0, 0, false), fileLoadHandler);
      }
    }
  }

  // GifBridge thread
  // called only once
  public void cancel () {
    synchronized (this) {
      flags |= FLAG_CANCELLED;
      if ((flags & FLAG_LOADING_FILE) != 0) {
        file.tdlib().client().send(new TdApi.CancelDownloadFile(file.getFileId(), false), fileLoadHandler);
        flags &= ~FLAG_LOADING_FILE;
      } else {
        thread.onDestroy(this);
      }
    }
    setHoldsTdlib(false);
  }

  private boolean holdsTdlib;

  private void setHoldsTdlib (boolean holds) {
    Tdlib tdlib = file.tdlib();
    synchronized (this) {
      if (tdlib == null || holdsTdlib == holds) {
        return;
      }
      holdsTdlib = holds;
      if (holds) {
        tdlib.incrementFileReferenceCount();
      } else {
        tdlib.decrementFileReferenceCount();
      }
    }
  }

  // GifBridge thread
  public void watcherJoined (GifWatcherReference reference) {
    if (lastProgress != 0f && (flags & FLAG_LOADING_FILE) != 0) {
      reference.gifProgress(file, lastProgress);
    } else if (gif != null) {
      reference.gifLoaded(file, gif);
    }
  }

  private float lastProgress;
  private void cacheProgress (float progress) {
    if (progress != 0f) {
      lastProgress = progress;
    }
  }

  // GifBridge thread
  private @Nullable String decodingPath;
  private int decodingStarts;

  public void onUpdateFile (TdApi.File file) {
    if (isCancelled()) {
      return;
    }
    if (file.local.isDownloadingActive || file.remote.isUploadingActive) {
      float progress = TD.getFileProgress(file);
      cacheProgress(progress);
      GifBridge.instance().dispatchProgress(this.file, progress);
    }
    if (TD.isFileLoaded(file)) {
      onLoad(file);
    } else {
      decodingPath = null;
    }
  }

  // GifBridge thread
  public void onLoad (TdApi.File file) {
    synchronized (this) {
      flags &= ~FLAG_LOADING_FILE;
    }
    if (!isCancelled()) {
      setHoldsTdlib(this.file.isKeyOfInstance());
    }

    TdApi.File localFile = this.file.getFile();
    Td.copyTo(file, localFile);

    if ((flags & FLAG_CANCELLED) == 0 && !file.local.path.equals(decodingPath)) {
      boolean restart = decodingStarts != 0;
      if (restart) {
        synchronized (this) {
          synchronized (gifLock) {
            gif = null;
          }
        }
      }
      decodingPath = file.local.path;
      decodingStarts++;
      thread.startDecoding(this, decodingPath, decodingStarts);
    }
  }

  // TG thread
  // CancelDownloadFile or DownloadFile

  private void dispatchFileLoaded (TdApi.File file) {
    GifBridge.instance().getBaseThread().post(() -> {
      if (!isCancelled()) {
        onLoad(file);
      }
    }, 0);
  }

  /*@Override
  public void onResult (TdApi.Object object) {
    if (isCancelled()) {
      return;
    }
    switch (object.getConstructor()) {
      case TdApi.File.CONSTRUCTOR: {
        TdApi.File resultFile = (TdApi.File) object;


        TD.copyFileData(, file.getFile());
        GifBridge.instance().getBaseThread().post(new Runnable() {
          @Override
          public void run () {
            if (!isCancelled()) {
              if (TD.isFileLoadedAndExists(file.getFile())) {
                onLoad(file.getFile());
              } else {
                flags |= FLAG_LOADING_FILE;
                TG.getClientInstance().send(new TdApi.DownloadFile(file.getFileId(), 1), GifActor.this);
              }
            }
          }
        }, 0);
        break;
      }
    }
  }*/

  private boolean isCancelled () {
    return (flags & FLAG_CANCELLED) != 0;
  }

  // Decoding stuff

  private final Object nativeSync = new Object();

  private void destroyDecoder () {
    destroyDecoder(false);
  }

  private void destroyDecoder (boolean restart) {
    if (nativePtr != 0) {
      if (isLottie) {
        final boolean deleteLottieCacheFile;
        N.cancelLottieDecoder(nativePtr);
        synchronized (nativeSync) {
          deleteLottieCacheFile = N.destroyLottieDecoder(nativePtr);
          nativePtr = 0;
        }
        if (lottieCacheFile != null) {
          if (!restart) {
            LottieCache.instance().checkFile(file,
              lottieCacheFile,
              deleteLottieCacheFile || file.isOneTimeCache(),
              lottieCacheFileSize,
              file.getFitzpatrickType()
            );
          } else if (deleteLottieCacheFile || file.isOneTimeCache()) {
            // At once, as the next decoder makes it again at the same path
            lottieCacheFile.delete();
          }
        }
      } else {
        N.destroyDecoder(nativePtr);
        nativePtr = 0;
      }
    }
  }

  // Decoder thread
  public void startDecoding (String path, int start) {
    synchronized (this) {
      if (isCancelled()) {
        return;
      }
    }
    if (start > 1) {
      destroyDecoder(true);
      lottieCacheState = LOTTIE_CACHE_NONE;
    }
    if (nativePtr != 0) {
      throw new IllegalStateException();
    }
    int width, height;
    boolean error;
    if (isLottie) {
      String json = U.gzipFileToString(path);
      if (StringUtils.isEmpty(json)) {
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("lottie: file " + file.getFileId() + " read empty, no picture");
        return;
      }
      nativePtr = N.createLottieDecoder(path, json, lottieMetadata, file.getFitzpatrickType());
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && nativePtr == 0) org.thunderdog.challegram.Tgx101Diag.mark("lottie: file " + file.getFileId() + " did not open, no picture");
      totalFrameCount = (long) lottieMetadata[0];
      file.setTotalFrameCount(totalFrameCount);
      frameRate = lottieMetadata[1];
      double durationSeconds = lottieMetadata[2];
      final int resolution;
      switch (file.getOptimizationMode()) {
        case GifFile.OptimizationMode.EMOJI:
          resolution = Math.min(100, Screen.dp(20f));
          break;
        case GifFile.OptimizationMode.STICKER_PREVIEW:
          resolution = Math.min(Math.max(EmojiMediaListController.getEstimateColumnResolution(), StickersListController.getEstimateColumnResolution()), 160);
          break;
        case GifFile.OptimizationMode.EMOJI_PREVIEW:
          resolution = Math.min(Screen.dp(40), 120);
          break;
        case GifFile.OptimizationMode.NONE:
          resolution = Math.min(Screen.dp(TGMessageSticker.MAX_STICKER_SIZE), 384);
          break;
        default:
          throw new UnsupportedOperationException();
      }
      width = height = file.tgx101ExactSize() ? file.getRequestedSize() : file.getRequestedSize() != 0 ? Math.min(file.getRequestedSize(), resolution) : resolution;
      error = totalFrameCount <= 0 || frameRate <= 0 || (durationSeconds <= 0 && totalFrameCount > 1);
      if (totalFrameCount == 1) {
        file.setIsStill(true);
      }
    } else {
      // TGx101 (user 2026-10-31 «видит один и тот же фрагмент начала видео… это убого»): a video playing by itself goes
      // on from where it stood when it left the screen — the decoder jumps to the keyframe before that place, once
      double mediaStart = file.getStartMediaTimestamp();
      if (mediaStart == 0 && !file.isStill()) {
        long at = tgx101Position(file.getFileId());
        if (at > 0) mediaStart = at / 1000.0;
        tgx101JumpTo.remove(file.getFileId()); // starts there already
      }
      tgx101Path = path;
      nativePtr = N.createDecoder(path, metadata, mediaStart, file.getMaxSourceSize());
      width = (int) metadata[0];
      height = (int) metadata[1];
      error = (width <= 0 || height <= 0);
      if (!error && mediaStart > 0 && nativePtr != 0) {
        tgx101DecodeTo(nativePtr, width, height, (long) (mediaStart * 1000.0));
      }
    }
    if (error) {
      org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " type " + file.getGifType() + " didn't open — " + width + "x" + height + ", " + tgx101WhyNot(path)); // TGx101 (user 2026-10-31 «гифка так и не играет»)
      destroyDecoder();
    }
    if (nativePtr == 0) {
      return;
    }
    int rotation = !isLottie ? U.getVideoRotation(path) : 0;
    int queueSize = file.isStill() ? 1 : isLottie ? 2 : GifState.DEFAULT_QUEUE_SIZE;
    GifState gif = new GifState(width, height, rotation, this, queueSize);
    gif.setFrozen(isPlayingRoundVideo);
    boolean success = false;
    try {
      success = gif.init(frame -> {
        if (isLottie) {
          long startFrame = file.needDecodeLastFrame() || file.hasLooped() ? totalFrameCount - 1 : 0;
          synchronized (nativeSync) {
            if (nativePtr != 0 && N.getLottieFrame(nativePtr, frame.bitmap, (long) (lastFrameNo = startFrame))) {
              frame.no = startFrame;
              return true;
            }
          }
          return false;
        } else {
          int ret = N.getVideoFrame(nativePtr, frame.bitmap, metadata);
          frame.no = lastTimeStamp = metadata[3];
          if (tgx101Positions.size() > 500) tgx101Positions.clear(); // the last few hundred videos are enough
          if (!tgx101JumpTo.containsKey(file.getFileId())) tgx101Positions.put(file.getFileId(), lastTimeStamp);
          return ret == 1 && !N.isVideoBroken(nativePtr);
        }
      }, 1, Bitmap.Config.ARGB_8888);
    } catch (OutOfMemoryError e) {
      Log.w(Log.TAG_GIF_LOADER, "Cannot start decoding gif", e);
    }

    if (!success) {
      gif.recycle();
      destroyDecoder();
      return;
    }

    if (isPlayingRoundVideo) {
      lastTimeStamp = 0;
    }
    GifBridge.instance().getBaseThread().post(() -> {
      if (start == decodingStarts) {
        GifBridge.instance().onGifLoaded(file, gif);
      } else {
        gif.recycle();
      }
    }, 0);
  }

  private volatile long lastTimeStamp;

  // TGx101 (user 2026-10-30, «в офф клиенте видео продолжается, а у нас заново»): where a video playing by itself in a
  // feed stands, by file — the viewer opened on it starts there
  private static final java.util.Map<Integer, Long> tgx101Positions = new java.util.concurrent.ConcurrentHashMap<>();

  /** Why a video didn't open, for the log: is it on the disk, readable, what codec Android reads in it */
  private static String tgx101WhyNot (String path) {
    try {
      java.io.File f = new java.io.File(path);
      StringBuilder b = new StringBuilder();
      b.append(f.exists() ? "on disk " + f.length() + " B" : "not on disk").append(f.canRead() ? ", readable" : ", not readable");
      if (f.exists() && f.canRead()) {
        android.media.MediaExtractor x = new android.media.MediaExtractor();
        try {
          x.setDataSource(path);
          for (int i = 0; i < x.getTrackCount(); i++) {
            android.media.MediaFormat format = x.getTrackFormat(i);
            String mime = format.getString(android.media.MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("video/")) b.append(", codec ").append(mime);
          }
        } finally {
          x.release();
        }
      }
      return b.toString();
    } catch (Throwable t) {
      return "check failed: " + t.getClass().getSimpleName();
    }
  }

  /** where the viewer left this file's video — the feed's copy goes on from there */
  public static void tgx101SetPosition (int fileId, long positionMs) {
    tgx101Positions.put(fileId, positionMs);
    tgx101JumpTo.put(fileId, positionMs); // a copy playing now jumps there with its next frame
    tgx101JumpRetryAt.remove(fileId);
    tgx101JumpFirstTry.remove(fileId);
    tgx101JumpFailedAtBytes.remove(fileId);
  }

  /** TGx101 (user 2026-11-19 «последний кадр не так встанет»): the decoder starts at the keyframe before the place — the
   *  frames up to it are decoded and dropped here, so the first frame shown is the one the viewer left on, not one a
   *  second or two earlier (the picture jumped back as the video went on in its post) */
  private void tgx101DecodeTo (long ptr, int width, int height, long targetMs) {
    if (ptr == 0 || width <= 0 || height <= 0 || targetMs <= 0) return;
    long interval = metadata[2] > 0 ? Math.max(8, 1000000L / metadata[2]) : 33;
    Bitmap scratch;
    try {
      scratch = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    } catch (Throwable t) {
      return;
    }
    long started = android.os.SystemClock.uptimeMillis();
    int skipped = 0;
    long at = -1;
    try {
      while (skipped < 400 && android.os.SystemClock.uptimeMillis() - started < 400) {
        if (N.getVideoFrame(ptr, scratch, metadata) != 1) break;
        at = metadata[3];
        skipped++;
        if (at >= targetMs - interval * 3 / 2) break; // the next frame is the one at the place
      }
    } finally {
      scratch.recycle();
    }
    org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " decoded on to " + at + " ms for " + targetMs + " (" + skipped + " frames, " + (android.os.SystemClock.uptimeMillis() - started) + " ms)");
  }

  /** a jump to where the viewer left this file's video is still waiting for its copy in the feed */
  public static boolean tgx101JumpPending (int fileId) {
    return tgx101JumpTo.containsKey(fileId);
  }

  // TGx101: where the viewer left a file's video, until the copy in the feed has jumped there
  private static final java.util.Map<Integer, Long> tgx101JumpTo = new java.util.concurrent.ConcurrentHashMap<>();
  private static final java.util.Map<Integer, Long> tgx101JumpRetryAt = new java.util.concurrent.ConcurrentHashMap<>();
  private static final java.util.Map<Integer, Long> tgx101JumpFirstTry = new java.util.concurrent.ConcurrentHashMap<>();
  public static final long TGX101_JUMP_WAIT_MS = 15000;
  private static final java.util.Map<Integer, Long> tgx101JumpFailedAtBytes = new java.util.concurrent.ConcurrentHashMap<>();

  /** what of the file is on the device now: TDLib's count, else the partial file's length */
  private long tgx101DownloadedBytes () {
    TdApi.File tf = file.getFile();
    if (tf != null && tf.local != null && tf.local.downloadedSize > 0) return tf.local.downloadedSize;
    return tgx101Path != null ? new java.io.File(tgx101Path).length() : 0;
  }
  private volatile @Nullable String tgx101Path;

  /** the last frame shown of this file's video playing by itself, ms; 0 — none */
  public static long tgx101Position (int fileId) {
    Long jump = tgx101JumpTo.get(fileId);
    if (jump != null) return jump;
    Long at = tgx101Positions.get(fileId);
    return at != null ? at : 0;
  }
  private volatile double lastFrameNo;
  private long totalFrameCount;
  private double frameRate;

  // A clock of frames further from now restarts from it, e.g. after a pause
  private static final long MAX_FRAME_CLOCK_DRIFT_MS = 100;
  // Lower rates, 0 too, would skip frames that are shown
  private static final double MIN_SCREEN_FRAME_RATE = 30.0;
  private volatile double nextFrameTime;
  private volatile long nextFrameRequestTime;
  private long videoDrawTime;

  // GifStage thread
  public void onGifLoaded (GifState gif) {
    synchronized (gifLock) {
      this.gif = gif;
    }
    if (!isPlaybackFrozen) {
      scheduleNext(false);
      requestNextFrame();
    } else {
      GifBridge.instance().dispatchGifFrameChanged(file, gif, false);
    }
  }

  private double findLastFrameNo () {
    final double delta = frameDelta();
    double frameNo = 0;
    while (frameNo + delta < totalFrameCount) {
      frameNo += delta;
    }
    return frameNo;
  }

  @Nullable
  private static Bitmap getShownFirstFrame (GifState gif) {
    GifState.Frame frame = gif.getDrawFrame(false);
    return frame != null && frame.no == 0 ? frame.bitmap : null;
  }

  public boolean seekToStart () {
    if (!seekToStart && lastTimeStamp != 0) {
      seekToStart = true;
      onRequestNextFrame();
      return true;
    }
    return seekToStart;
  }

  // Decoder thread
  public void prepareStartFrame () {
    if (gif == null) {
      return;
    }
    boolean res = N.seekVideoToStart(nativePtr);
    if (res) {
      prepareNextFrame();
    }
  }

  private static final double DEFAULT_MAX_FRAME_RATE = 60.0;
  private static final double REDUCED_MAX_FRAME_RATE = 30.0;

  private File lottieCacheFile;
  private int lottieCacheFileSize;

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    LottieCacheStatus.OK,
    LottieCacheStatus.NEED_CREATE,
    LottieCacheStatus.ERROR,
    LottieCacheStatus.CANCELED
  })
  public @interface LottieCacheStatus {
    int OK = 0, NEED_CREATE = 1, ERROR = 2, CANCELED = 3;
  }

  // Decoder thread
  public void prepareNextFrame () {
    GifState gif;
    synchronized (gifLock) {
      gif = this.gif;
    }
    if (gif == null) {
      return;
    }
    boolean gifRestarted = false;
    boolean success = false;
    boolean async = false;
    final GifState.Frame free = gif.takeFree();
    if (free != null) {
      double desiredNextFrameNo;
      if (isLottie) {
        double frameDelta = frameDelta();
        double lateDelta = frameDelta * countLateLottieFrames();
        if (isPlayOnce) {
          double framesLeft = totalFrameCount - 1 - lastFrameNo - frameDelta;
          lateDelta = Math.max(0,
            Math.min(lateDelta, frameDelta * Math.floor(framesLeft / frameDelta)));
        }
        desiredNextFrameNo = lastFrameNo + frameDelta + lateDelta;
        if ((long) desiredNextFrameNo >= totalFrameCount) {
          file.onLoop();
          // On the steps of frameDelta, e.g. a cache without odd frames
          desiredNextFrameNo = lateDelta > 0 ?
            frameDelta * Math.floor(desiredNextFrameNo % totalFrameCount / frameDelta) : 0;
          file.onFrameChange(0, 0);
        } else {
          if ((long) (desiredNextFrameNo + frameDelta) >= totalFrameCount && isPlayOnce) {
            file.setLooped(true);
          }
          file.onFrameChange(desiredNextFrameNo - lateDelta, frameDelta + lateDelta);
        }
      } else {
        desiredNextFrameNo = 0;
      }
      if (!isLottie && !seekToStart && tgx101Path != null) {
        // TGx101 (user 2026-11-12 «если я вручную перематываю видео, то это не учитывается для повторного
        // воспроизведения — возвращает в место, где видео само дошло»): the viewer closed somewhere else (a seek, or
        // just further on) — this copy, which went on by itself from where it was, jumps there; the viewer opened on it
        // again starts there too
        Long jump = tgx101JumpTo.get(file.getFileId());
        Long retryAt = jump != null ? tgx101JumpRetryAt.get(file.getFileId()) : null;
        if (jump != null && retryAt != null && android.os.SystemClock.uptimeMillis() < retryAt) {
          jump = null; // (user 2026-12-14) waits for the place to be downloaded — tries again a bit later
        } else if (jump != null && retryAt != null && tgx101JumpFailedAtBytes.get(file.getFileId()) != null && tgx101DownloadedBytes() <= tgx101JumpFailedAtBytes.get(file.getFileId())) {
          // (user 2026-12-14 «латки убрать, приложение лёгкое»): a new decoder was opened every 400 ms for up to 15 s —
          // now only when more of the file came in since the last try (one file size read in between)
          long now = android.os.SystemClock.uptimeMillis();
          Long first = tgx101JumpFirstTry.get(file.getFileId());
          if (first != null && now - first >= TGX101_JUMP_WAIT_MS) {
            tgx101JumpTo.remove(file.getFileId());
            tgx101JumpFirstTry.remove(file.getFileId());
            tgx101JumpRetryAt.remove(file.getFileId());
            tgx101JumpFailedAtBytes.remove(file.getFileId());
            org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " gives up the jump to " + jump + " ms after " + (now - first) + " ms — nothing more came in");
          } else {
            tgx101JumpRetryAt.put(file.getFileId(), now + 400);
          }
          jump = null;
        } else if (jump != null) {
          tgx101JumpTo.remove(file.getFileId());
        }
        if (jump != null) {
          long jumped = N.createDecoder(tgx101Path, metadata, jump / 1000.0, 0);
          if (jumped != 0) {
            tgx101DecodeTo(jumped, (int) metadata[0], (int) metadata[1], jump);
            synchronized (nativeSync) {
              long old = nativePtr;
              nativePtr = jumped;
              if (old != 0) N.destroyDecoder(old);
            }
            gif.clearBusy();
            gifRestarted = true;
            Long first = tgx101JumpFirstTry.remove(file.getFileId());
            tgx101JumpRetryAt.remove(file.getFileId());
            tgx101JumpFailedAtBytes.remove(file.getFileId());
            org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " jumps to " + jump + " ms, where the viewer left it" + (first != null ? " (after " + (android.os.SystemClock.uptimeMillis() - first) + " ms of waiting for it)" : ""));
          } else {
            // (user 2026-12-14 «почему у них ничего не прыгает»): with the cache cleared the place the viewer left wasn't on the
            // device yet — the copy went on with its own scene and the post's picture jumped. It keeps the place and tries
            // again while that part comes in (Tgx101VideoResume asks for it), the post holding the viewer's frame meanwhile
            long now = android.os.SystemClock.uptimeMillis();
            Long first = tgx101JumpFirstTry.get(file.getFileId());
            if (first == null) tgx101JumpFirstTry.put(file.getFileId(), first = now);
            if (now - first < TGX101_JUMP_WAIT_MS) {
              tgx101JumpTo.putIfAbsent(file.getFileId(), jump);
              tgx101JumpRetryAt.put(file.getFileId(), now + 400);
              tgx101JumpFailedAtBytes.put(file.getFileId(), tgx101DownloadedBytes());
            } else {
              tgx101JumpFirstTry.remove(file.getFileId());
              tgx101JumpRetryAt.remove(file.getFileId());
              tgx101JumpFailedAtBytes.remove(file.getFileId());
            }
            java.io.File f = tgx101Path != null ? new java.io.File(tgx101Path) : null;
            TdApi.File tf = file.getFile();
            org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " couldn't jump to " + jump + " ms" + (now - first < TGX101_JUMP_WAIT_MS ? " — tries again (" + (now - first) + " ms)" : " — gives up after " + (now - first) + " ms") + "; path " + (f == null ? "none" : f.exists() ? f.length() + " B" : "missing") + (tf != null && tf.local != null ? ", here " + tf.local.downloadedSize + " B, prefix " + tf.local.downloadedPrefixSize + " of " + tf.size + ", path changed " + !String.valueOf(tf.local.path).equals(tgx101Path) : ""));
          }
        }
      }
      if (seekToStart && !isLottie) {
        gif.clearBusy();
        seekToStart = false;
        N.seekVideoToStart(nativePtr);
        desiredNextFrameNo = 0;
        gifRestarted = true;
      }
      final double nextFrameNo = desiredNextFrameNo;

      if (isLottie) {
        switch (lottieCacheState) {
          case LOTTIE_CACHE_NONE: {
            lottieCacheFile = file.tgx101IsLive() ? null : LottieCache.getCacheFile(
              file,
              file.isOneTimeCache(),
              lottieCacheFileSize = Math.max(free.getWidth(), free.getHeight()),
              file.getFitzpatrickType(),
              file.getOptimizationMode() == GifFile.OptimizationMode.EMOJI ? TimeUnit.MINUTES.toMillis(30) : TimeUnit.MINUTES.toMillis(2),
              8
            );
            // final boolean cacheExisted = lottieCacheFile != null && lottieCacheFile.exists();
            int status;
            boolean skipOddFrames = frameRate == 60.0 && maxFrameRate == 30.0;
            // final long startTime = SystemClock.uptimeMillis();
            synchronized (nativeSync) {
              status =
                nativePtr == 0 ? LottieCacheStatus.CANCELED :
                lottieCacheFile == null ? LottieCacheStatus.ERROR :
                N.createLottieCache(nativePtr, lottieCacheFile.getPath(), gif.getBitmap(false), free.bitmap, false, skipOddFrames);
            }
            switch (status) {
              case LottieCacheStatus.OK: {
                // Log.i("validated lottie cache file in %dms", SystemClock.uptimeMillis() - startTime);
                lottieCacheState = LOTTIE_CACHE_CREATED;
                synchronized (nativeSync) {
                  if (nativePtr != 0) {
                    N.getLottieFrame(nativePtr, free.bitmap, free.no = (long) (lastFrameNo = nextFrameNo));
                    success = true;
                  }
                }
                break;
              }
              case LottieCacheStatus.NEED_CREATE: {
                /*if (cacheExisted) {
                  Log.e("failed lottie cache file in %dms", SystemClock.uptimeMillis() - startTime);
                }*/
                lottieCacheState = LOTTIE_CACHE_CREATING;
                async = true;
                LottieCache.instance().thread(file.getOptimizationMode()).post(() -> {
                  int newStatus;
                  synchronized (nativeSync) {
                    // Not for the next decoder of a restart, which comes with its own frames
                    if (nativePtr == 0 || this.gif != gif)
                      return;
                    // long elapsed = SystemClock.uptimeMillis();
                    newStatus = N.createLottieCache(nativePtr, lottieCacheFile.getPath(),
                      getShownFirstFrame(gif), free.bitmap, true, skipOddFrames);
                    // Log.i("created lottie cache in %dms, skipOdd:%b, resolution:%d", SystemClock.uptimeMillis() - elapsed, skipOddFrames, lottieCacheFileSize);
                  }
                  if (newStatus == 0) {
                    free.no = (long) (lastFrameNo = findLastFrameNo());
                    lottieCacheState = LOTTIE_CACHE_CREATED;
                    if (free.no != nextFrameNo) {
                      synchronized (nativeSync) {
                        if (nativePtr == 0 || this.gif != gif)
                          return;
                        N.getLottieFrame(nativePtr, free.bitmap, free.no = (long) (lastFrameNo = nextFrameNo));
                      }
                    }
                    gif.addBusy(free);
                    GifBridge.instance().nextFrameReady(this, false);
                  } else {
                    gif.addFree(free);
                  }
                }, 0);
                break;
              }
              case LottieCacheStatus.ERROR:
              default: {
                lottieCacheState = LOTTIE_CACHE_ERROR;
                // This very frame is drawn without the cache too, else nobody asks for the next one and the picture stands still
                synchronized (nativeSync) {
                  if (nativePtr != 0) {
                    N.getLottieFrame(nativePtr, free.bitmap, free.no = (long) (lastFrameNo = nextFrameNo));
                    success = true;
                  }
                }
                break;
              }
            }
            break;
          }
          case LOTTIE_CACHE_CREATED:
          case LOTTIE_CACHE_ERROR: {
            synchronized (nativeSync) {
              if (nativePtr != 0) {
                N.getLottieFrame(nativePtr, free.bitmap, free.no = (long) (lastFrameNo = nextFrameNo));
                success = true;
              }
            }
            break;
          }
        }
      } else {
        int ret = decodeVideoFrame(free.bitmap, !gifRestarted && !isPlayingRoundVideo);
        if (ret != 0) {
          free.no = metadata[3];
          success = true;
        }
        if (ret == 2) {
          if (isPlayOnce) {
            file.setLooped(true);
          } else {
            file.onLoop();
          }
        }
      }
      if (!async) {
        if (success) {
          gif.addBusy(free);
        } else {
          gif.addFree(free);
        }
      }
    }
    if (isCancelled()) {
      return;
    }
    if (success) {
      GifBridge.instance().nextFrameReady(this, gifRestarted);
    }
  }

  // GifStage thread
  public void nextFrameReady (boolean restarted) {
    synchronized (this) {
      if (BitwiseUtils.hasFlag(flags, FLAG_AWAITING)) {
        boolean fromRestart = BitwiseUtils.hasFlag(flags, FLAG_AWAITING_FROM_RESTART);
        flags &= ~FLAG_AWAITING;
        flags &= ~FLAG_AWAITING_FROM_RESTART;
        onNextFrame(false, fromRestart || restarted);
      }
    }
  }

  private double frameDelta () {
    return Math.max(1.0, frameRate / maxFrameRate());
  }

  private static Boolean tgx101LowRam;

  private static boolean tgx101LowRam () {
    if (tgx101LowRam == null) {
      boolean low = true;
      try {
        android.app.ActivityManager am = (android.app.ActivityManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.ACTIVITY_SERVICE);
        low = android.os.Build.VERSION.SDK_INT < 19 || am == null || am.isLowRamDevice();
      } catch (Throwable ignored) { }
      tgx101LowRam = low;
    }
    return tgx101LowRam;
  }

  private void requestNextFrame () {
    nextFrameRequestTime = SystemClock.uptimeMillis();
    thread.prepareNextFrame(this);
  }

  private int decodeVideoFrame (Bitmap bitmap, boolean skipLateFrames) {
    final double startFrameTime = nextFrameTime;
    double frameTime = startFrameTime;
    if (!skipLateFrames || frameTime == 0) {
      return N.getVideoFrame(nativePtr, bitmap, metadata);
    }
    long startTime = SystemClock.uptimeMillis();
    final long requestDelay = startTime - nextFrameRequestTime;
    // Decoded first and drawn only if not skipped. Skipped when even the next frame is due before
    // it can be drawn and shown, while the decoder keeps up, for one frame of time at most
    int ret = N.getVideoFrame(nativePtr, null, metadata);
    final double showDelay = videoDrawTime + 1000.0 / screenFrameRate();
    final long skipStartTime = SystemClock.uptimeMillis();
    long now = skipStartTime;
    while (ret == 1 && frameTime + 2 * metadata[4] <= now + showDelay &&
      requestDelay < metadata[4] && now - startTime < metadata[4] &&
      now - skipStartTime < metadata[4]) {
      startTime = now;
      ret = N.getVideoFrame(nativePtr, null, metadata);
      frameTime += metadata[4];
      now = SystemClock.uptimeMillis();
    }
    advanceFrameTime(startFrameTime, frameTime);
    if (ret == 0) {
      return 0;
    }
    ret = N.getVideoFrame(nativePtr, bitmap, metadata);
    videoDrawTime = SystemClock.uptimeMillis() - now;
    return ret;
  }

  private static double screenFrameRate () {
    final double rate = Screen.refreshRate();
    return rate > MIN_SCREEN_FRAME_RATE ? rate : MIN_SCREEN_FRAME_RATE;
  }

  private int countLateLottieFrames () {
    final double screenFrameRateDelay = 1000.0 / screenFrameRate();
    final double frameDelay = Math.max(screenFrameRateDelay,
      1000.0 / Math.min(maxFrameRate(), frameRate));
    final double startFrameTime = nextFrameTime;
    double frameTime = startFrameTime;
    int count = 0;
    if (frameTime != 0) {
      // As for videos, a lag of one frame is kept
      final long now = SystemClock.uptimeMillis();
      while (frameTime + 2 * frameDelay <= now + screenFrameRateDelay) {
        frameTime += frameDelay;
        count++;
      }
      advanceFrameTime(startFrameTime, frameTime);
    }
    return count;
  }

  private void advanceFrameTime (double from, double to) {
    synchronized (this) {
      // Unless scheduleNext moved it meanwhile
      if (to != from && nextFrameTime == from) {
        nextFrameTime = to;
      }
    }
  }

  private double maxFrameRate () {
    double maxFrameRate = Math.min(screenFrameRate(), this.maxFrameRate);
    if (Settings.instance().getNewSetting(Settings.SETTING_FLAG_LIMIT_STICKERS_FPS)) {
      maxFrameRate = Math.min(maxFrameRate, REDUCED_MAX_FRAME_RATE);
    }
    if (file.getOptimizationMode() != GifFile.OptimizationMode.NONE) {
      // TGx101 (user 2026-12-10 «стикеры и смайлики в меню выбора проигрываются с 30% герцовкой, сделай плавнее, 60 или
      // 90»): the stickers' and emoji's panels go up to 60 fps; emoji in messages (many at once) and a weak phone keep 30
      int mode = file.getOptimizationMode();
      boolean panel = (mode == GifFile.OptimizationMode.STICKER_PREVIEW || mode == GifFile.OptimizationMode.EMOJI_PREVIEW) && !tgx101LowRam();
      maxFrameRate = Math.min(panel ? 60.0 : 30.0, maxFrameRate);
    }
    return maxFrameRate;
  }

  private int tgx101Scheduled;

  // GifStage thread
  private void scheduleNext (boolean force) {
    // TGx101: «Turn off animations» — a looping animation stops after its first frame
    if (!isPlayOnce && !force && org.thunderdog.challegram.unsorted.Settings.instance().tgx101NoAnimation() && tgx101Scheduled++ >= 1) {
      return;
    }
    final double frameDelay;
    final long nextTimeStamp;

    final double screenFrameRateDelay = 1000.0 / screenFrameRate();

    final double avgFrameRate;
    if (isLottie) {
      avgFrameRate = Math.min(maxFrameRate(), frameRate);
    } else {
      avgFrameRate = metadata[2] != 0 ? (double) metadata[2] / 1000.0 : 25.0;
    }
    final double avgFrameRateDelay = 1000.0 / avgFrameRate;
    if (isLottie) {
      frameDelay = Math.max(screenFrameRateDelay, avgFrameRateDelay);
      nextTimeStamp = 0;
    } else {
      nextTimeStamp = metadata[3];
      frameDelay = metadata[4] > 0 ? metadata[4] : avgFrameRateDelay;
    }

    final long now = SystemClock.uptimeMillis();
    double frameTime = this.nextFrameTime;
    if (force || Math.abs(now - frameTime) > MAX_FRAME_CLOCK_DRIFT_MS) {
      frameTime = now;
    }
    frameTime += frameDelay;

    final long frameDelayMs = Math.max(file.hasOptimizations() ? 5 : frameRate <= 30.0 ? 4 : 1,
      (long) (frameTime - now - Math.floor(screenFrameRateDelay)));

    synchronized (this) {
      if ((flags & FLAG_CANCELLED) == 0) {
        if (GifBridge.instance().scheduleNextFrame(this, file.getFileId(), force ? 0 : frameDelayMs, force)) {
          this.nextFrameTime = frameTime;
          if (gif == null || !gif.isFrozen()) {
            this.lastTimeStamp = nextTimeStamp;
            if (!isLottie && nextTimeStamp > 0 && !tgx101JumpTo.containsKey(file.getFileId())) tgx101Positions.put(file.getFileId(), nextTimeStamp); // where it stands now
          }
        }
      }
    }
  }

  // GifStage thread
  public void onNextFrame (boolean allowAwait, boolean restarted) {
    synchronized (this) {
      if ((flags & FLAG_CANCELLED) == 0 && gif != null) {
        if (gif.hasNext()) {
          GifBridge.instance().dispatchGifFrameChanged(file, gif, restarted);
        } else if (allowAwait) {
          flags |= FLAG_AWAITING;
          if (restarted) {
            flags |= FLAG_AWAITING_FROM_RESTART;
          }
        }
      }
    }
  }

  private boolean awaitingResume;

  @Override
  public boolean onDraw (long frameNo) {
    if (awaitingResume && !file.hasLooped()) {
      awaitingResume = false;
      return true;
    }
    return false;
  }

  private static final int VIBRATE_MAIN = 3;
  private static final int VIBRATE_SIMPLE = 2;
  private static final int VIBRATE_NONE = 0;

  private long lastAppliedFrameNo = -1;

  @Override
  public void onApplyNextFrame (long frameNo) {
    if (isLottie) {
      final long lastFrameNo = lastAppliedFrameNo;
      lastAppliedFrameNo = frameNo;
      int vibrationPattern = file.getVibrationPattern();
      if (vibrationPattern == Emoji.VIBRATION_PATTERN_NONE)
        return;
      // Each frame advanced since the last one applied, as skipped ones may hold a vibration
      int vibrateMode = VIBRATE_NONE;
      long fromFrameNo = lastFrameNo < 0 ? frameNo : lastFrameNo + 1;
      if (frameNo < lastFrameNo) {
        for (long no = fromFrameNo; no < totalFrameCount; no++) {
          vibrateMode = Math.max(vibrateMode, vibrateMode(vibrationPattern, no));
        }
        fromFrameNo = 0;
      }
      for (long no = Math.max(fromFrameNo, frameNo - (long) frameRate); no <= frameNo; no++) {
        vibrateMode = Math.max(vibrateMode, vibrateMode(vibrationPattern, no));
      }
      if (vibrateMode != VIBRATE_NONE) {
        View view = GifBridge.instance().findAnyView(file);
        if (view != null) {
          ViewUtils.hapticVibrate(view, vibrateMode == VIBRATE_MAIN, true);
        }
      }
    }
  }

  private int vibrateMode (int vibrationPattern, long frameNo) {
    double ms = (frameNo % frameRate) / frameRate;
    double seconds = (int) (frameNo / frameRate);
    switch (vibrationPattern) {
      case Emoji.VIBRATION_PATTERN_HEARTBEAT:
        return ms == 0 || ms == .2 ? VIBRATE_SIMPLE : VIBRATE_NONE;
      case Emoji.VIBRATION_PATTERN_HEART_CUPID:
        if (seconds == 1) {
          return ms == .2 ? 5 : ms == .8 || ms == .6 ? VIBRATE_SIMPLE : VIBRATE_NONE;
        }
        return VIBRATE_NONE;
      case Emoji.VIBRATION_PATTERN_BROKEN_HEART:
        if (seconds == 0) {
          return ms == .8 ? VIBRATE_SIMPLE : VIBRATE_NONE;
        } else if (seconds == 1) {
          return ms == .6 ? VIBRATE_MAIN : VIBRATE_NONE;
        }
        return VIBRATE_NONE;
      case Emoji.VIBRATION_PATTERN_CAT_IN_LOVE:
        return (seconds == 0 && (ms == .2 || ms == .4)) ||
          (seconds == 1 && (ms == 0 || ms == .2 || ms == .8)) ||
          (seconds == 2 && ms == 0) ? VIBRATE_SIMPLE : VIBRATE_NONE;
    }
    return VIBRATE_NONE;
  }

  @UiThread
  @Override
  public boolean onRequestNextFrame () {
    synchronized (this) {
      if ((flags & FLAG_CANCELLED) == 0) {
        if (seekToStart && lastTimeStamp == 0) {
          seekToStart = false;
        }
        if (isPlaybackFrozen && !seekToStart) {
          return false;
        }
        if (isPlayOnce && file.hasLooped()) {
          awaitingResume = true;
          return false;
        }
        if (isPlayingRoundVideo) {
          if (TdlibManager.instance().player().isPlayingMessage(file.getChatId(), file.getMessageId())) {
            thread.prepareStartFrame(this);
            if (lastTimeStamp != 0) {
              scheduleNext(true);
            }
          }
          return false;
        }
        if (GifBridge.instance().canScheduleNextFrame(this, file.getFileId())) {
          scheduleNext(false);
          requestNextFrame();
          return true;
        }
      }
    }
    return false;
  }

  // Decoder thread
  public void onDestroy () {
    destroyDecoder();
    if (file != null && file.isRoundVideo()) {
      TdlibManager.instance().player().removeTrackChangeListener(this);
    }
    synchronized (gifLock) {
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && file != null && !isLottie) {
        GifState.Frame f = gif != null ? gif.getFrame() : null;
        org.thunderdog.challegram.Tgx101Diag.mark("gif: file " + file.getFileId() + " closes, type " + file.getGifType() + ", rotation " + (gif != null ? gif.getRotation() : -1) + ", frame " + (f == null ? "none" : f.no + (f.isRecycled() ? " (recycled)" : "")));
      }
      if (gif != null && file != null && !isLottie && !file.isRoundVideo() && !file.isStill() && file.getGifType() == GifFile.TYPE_MPEG4) {
        // TGx101 (group 2026-12-19 10:31 «когда возвращаешься в чат… первое, что показывается — это превью, а должно
        // показываться продолжение»): the copy goes on from its place, but until its first frame the cover stood there.
        // The frame it stood on is kept small, and stands in the preview until the new copy gets there
        GifState.Frame shown = gif.getFrame();
        if (shown != null && shown.no > 0 && !shown.isRecycled()) {
          org.thunderdog.challegram.mediaview.Tgx101InlineVideo.rememberLeftFrame(file.getFileId(), shown.bitmap, shown.no, gif.getRotation());
        }
      }
      if (gif != null) {
        gif.recycle();
        gif = null;
      }
    }
    removeFreezeCallback(this);
  }

  private static int mFreezeReasonCount;

  private static ReferenceList<GifActor> activeActors;

  private static void addFreezeCallback (GifActor actor) {
    if (activeActors == null) {
      synchronized (GifActor.class) {
        if (activeActors == null) {
          activeActors = new ReferenceList<>(true);
        }
      }
    }
    activeActors.add(actor);
  }

  private static void removeFreezeCallback (GifActor actor) {
    if (activeActors == null) {
      synchronized (GifActor.class) {
        if (activeActors == null) {
          return;
        }
      }
    }
    activeActors.remove(actor);
  }

  private static List<GifFile> freezeWhiteList;

  public static void addFreezeReason (GifFile file, boolean add) { // Specific reason to lock all animated stuff, except this one
    synchronized (GifActor.class) {
      boolean notify;
      if (add) {
        if (freezeWhiteList == null)
          freezeWhiteList = new ArrayList<>();
        notify = !isWhiteListed(freezeWhiteList, file);
        freezeWhiteList.add(file);
      } else {
        if (freezeWhiteList == null)
          return;
        notify = freezeWhiteList.remove(file);
      }
      if (notify) {
        mFreezeReasonCount += add ? 1 : -1;
        checkFrozenActors();
      }
    }
  }

  private static void checkFrozenActors () {
    if (activeActors != null) {
      for (GifActor actor : activeActors) {
        actor.setPlaybackFrozen(isFrozenImpl(actor.file));
      }
    }
  }

  public static void addFreezeReason (int delta) {
    synchronized (GifActor.class) {
      boolean oldFrozen = mFreezeReasonCount != 0;
      mFreezeReasonCount += delta;
      boolean isFrozen = mFreezeReasonCount != 0;
      if (oldFrozen != isFrozen) {
        checkFrozenActors();
      }
    }
  }

  private static boolean isFrozen (GifFile file) {
    synchronized (GifActor.class) {
      return isFrozenImpl(file);
    }
  }

  private static boolean isFrozenImpl (GifFile file) {
    return file.isStill() || (mFreezeReasonCount != 0 && !isWhiteListed(freezeWhiteList, file));
  }

  private static boolean isWhiteListed (List<GifFile> whiteList, GifFile file) {
    if (whiteList == null || whiteList.isEmpty())
      return false;
    return whiteList.contains(file);
  }

  public static void restartGif (@NonNull GifFile gifFile) {
    restartGif(gifFile, null);
  }

  private static Map<String, List<Runnable>> restartCallbacks = null;

  public static void restartGif (@NonNull GifFile gifFile, @Nullable Runnable after) {
    if (gifFile.isStill() || gifFile.isRoundVideo() || gifFile.isLottie()) {
      U.run(after);
      return;
    }
    boolean fail = false;
    if (activeActors == null) {
      synchronized (GifActor.class) {
        if (activeActors == null) {
          fail = true;
        }
      }
    }
    if (fail) {
      U.run(after);
      return;
    }
    boolean seekToStart = false;
    String key = gifFile.toString();
    List<Runnable> callbacks = null;
    if (after != null) {
      synchronized (GifActor.class) {
        callbacks = restartCallbacks != null ? restartCallbacks.get(key) : null;
        if (callbacks == null) {
          callbacks = new ArrayList<>();
          if (restartCallbacks == null) {
            restartCallbacks = new HashMap<>();
          }
          restartCallbacks.put(key, callbacks);
        }
        callbacks.add(after);
      }
    }
    for (GifActor actor : activeActors) {
      if (actor.file.toString().equals(key)) {
        if (actor.seekToStart()) {
          seekToStart = true;
        }
      }
    }
    if (after != null && !seekToStart) {
      synchronized (GifActor.class) {
        callbacks.remove(after);
        if (callbacks.isEmpty()) {
          restartCallbacks.remove(key);
          if (restartCallbacks.isEmpty()) {
            restartCallbacks = null;
          }
        }
      }
      U.run(after);
    }
  }

  static void onGifRestarted (@NonNull GifFile gifFile) {
    String key = gifFile.toString();
    List<Runnable> callbacks;
    synchronized (GifActor.class) {
      if (restartCallbacks == null) {
        return;
      }
      callbacks = restartCallbacks.remove(key);
      if (restartCallbacks.isEmpty()) {
        restartCallbacks = null;
      }
    }
    if (callbacks != null) {
      for (Runnable callback : callbacks) {
        callback.run();
      }
    }
  }
}
