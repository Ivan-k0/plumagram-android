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
 * File created on 14/12/2016
 */
package org.thunderdog.challegram.filegen;

import static tgx.flavor.VideoTransformer.getVideoFrameRate;
import static tgx.flavor.VideoTransformer.legacyConvertVideoComplex;

import android.media.MediaMetadataRetriever;
import android.os.Build;
import android.os.Message;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.WorkerThread;
import androidx.media3.common.C;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.effect.FrameDropEffect;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.DefaultEncoderFactory;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;
import androidx.media3.transformer.VideoEncoderSettings;

import com.googlecode.mp4parser.BasicContainer;
import com.googlecode.mp4parser.authoring.Movie;
import com.googlecode.mp4parser.authoring.Track;
import com.googlecode.mp4parser.authoring.builder.DefaultMp4Builder;
import com.googlecode.mp4parser.authoring.container.mp4.MovieCreator;
import com.googlecode.mp4parser.authoring.tracks.AppendTrack;
import com.googlecode.mp4parser.authoring.tracks.CroppedTrack;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.BaseThread;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.mediaview.crop.CropEffectFactory;
import org.thunderdog.challegram.mediaview.crop.CropState;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import kotlin.collections.ArrayDeque;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.RunnableData;
import me.vkryl.core.lambda.RunnableLong;
import me.vkryl.core.unit.ByteUnit;
import okio.Okio;
import okio.Source;

public class VideoGen {
  public static final int MESSAGE_START_CONVERSION = 0;

  public static class Queue extends BaseThread {
    private final VideoGen context;

    public Queue (VideoGen context) {
      super("VideoGenQueue");
      this.context = context;
    }

    @Override
    protected void process (Message msg) {
      switch (msg.what) {
        case MESSAGE_START_CONVERSION: {
          context.startConversion((VideoGenerationInfo) msg.obj);
          break;
        }
      }
    }
  }

  public static class Entry {
    private final AtomicBoolean transcodeFinished = new AtomicBoolean(false);
    private final AtomicBoolean sendOriginal = new AtomicBoolean(false);
    private final AtomicBoolean canceled = new AtomicBoolean(false);
    private double transcodeProgress;
    private long readyBytes;
    private long reportedBytesCount, reportedExpectedBytesCount;

    private int inputVideoRotation;
    private int tgx101Retries;
    private long tgx101StartedMs;
    /** TGx101: the compressed file is uploaded while it is written — its expected size (TDLib picks the part size by it) */
    private volatile long tgx101ExpectedSize;
    private volatile boolean tgx101Streaming;

    private final VideoGen context;
    private final long generationId;
    private Future<Void> task;
    private Transformer transformer;

    public void setTask (Future<Void> task) {
      this.task = task;
    }

    private Entry (VideoGen context, long generationId) {
      this.context = context;
      this.generationId = generationId;
    }

    public void onTranscodeProgress (double progress, long expectedSize) {
      org.thunderdog.challegram.service.Tgx101SendAwake.onGenerationProgress(context.tdlib.accountId(), generationId, progress);
      if (this.transcodeProgress != progress) {
        this.transcodeProgress = progress;
        reportBytes(expectedSize, this.reportedBytesCount);
      }
    }

    public void reportBytes (long expectedSize, long uploadBytesCount) {
      if (this.reportedExpectedBytesCount != expectedSize || (uploadBytesCount < this.reportedBytesCount || uploadBytesCount - this.reportedBytesCount >= ByteUnit.KIB.toBytes(5))) {
        this.reportedExpectedBytesCount = expectedSize;
        this.reportedBytesCount = uploadBytesCount;
        context.tdlib.client().send(new TdApi.SetFileGenerationProgress(generationId, expectedSize, uploadBytesCount), context.tdlib.silentHandler());
      }
    }

    public void resetProgress (long expectedSize) {
      this.readyBytes = 0;
      reportBytes(expectedSize, 0);
    }

    public long getReadyBytesCount () {
      return readyBytes;
    }

    public long getEstimatedTotalBytesCount () {
      return transcodeProgress == 0 ? -1 : (long) ((double) readyBytes / transcodeProgress);
    }

    public double getProgress () {
      return transcodeProgress;
    }

    public void cancel () {
      if (task != null && !task.isDone()) {
        task.cancel(true);
      }
      if (transformer != null) {
        transformer.cancel();
      }
    }
  }

  private final Tdlib tdlib;
  private final Queue queue;
  private final HashMap<String, Entry> entries;

  public VideoGen (Tdlib tdlib) {
    this.tdlib = tdlib;
    this.entries = new HashMap<>();
    this.queue = new Queue(this);
  }

  public Queue getQueue () {
    return queue;
  }

  // Internal

  private static long getBytesCount (String path, boolean needStream) {
    try {
      RandomAccessFile file = new RandomAccessFile(path, "r");
      return file.length();
    } catch (IOException ignored) {
      if (needStream) {
        try (InputStream stream = U.openInputStream(path)) {
          return stream.available();
        } catch (Throwable ignored2) { }
      }
    }
    return 0;
  }

  public interface ProgressCallback {
    void onTranscodeProgress (double progress, long expectedSize);
    void onReadyToUpload (long bytesCount, long expectedSize);
  }

  @WorkerThread
  private void startConversion (final VideoGenerationInfo info) {
    final Entry entry = new Entry(this, info.generationId);
    entries.put(info.getDestinationPath(), entry);
    convertVideo(info, entry);
  }

  @WorkerThread
  private void convertVideo (final VideoGenerationInfo info, final Entry entry) {
    final String sourcePath = info.getOriginalPath();
    final String destinationPath = info.getDestinationPath();

    boolean sendOriginalInCaseFileSizeGrows = !Config.MODERN_VIDEO_TRANSCODING_ENABLED && info.canTakeSimplePath() && (entry.inputVideoRotation == 0 || !Config.TRANSCODE_ROTATED_VIDEOS_FOR_IOS_CLIENT);

    long sourceSize = getBytesCount(sourcePath, true);
    ProgressCallback onProgress = new ProgressCallback() {
      @Override
      public void onTranscodeProgress (double progress, long expectedSize) {
        synchronized (entry) {
          if (entry.transcodeFinished.get() || entry.sendOriginal.get() || progress <= 0) {
            return;
          }
          if (sourceSize != 0 && expectedSize > sourceSize && sendOriginalInCaseFileSizeGrows) {
            if (!entry.sendOriginal.getAndSet(true)) {
              entry.cancel();
            }
          } else {
            entry.onTranscodeProgress(progress, expectedSize);
          }
        }
      }

      @Override
      public void onReadyToUpload (long bytesCount, long expectedSize) {
        synchronized (entry) {
          if (entry.transcodeFinished.get() || entry.sendOriginal.get() || bytesCount <= 0) {
            return;
          }
          if (sourceSize != 0 && bytesCount > sourceSize && sendOriginalInCaseFileSizeGrows) {
            if (!entry.sendOriginal.getAndSet(true)) {
              entry.cancel();
            }
          } else {
            if (!entry.tgx101Streaming) {
              entry.tgx101Streaming = true;
              org.thunderdog.challegram.service.Tgx101SendAwake.onGenerationStreaming(tdlib.accountId(), info.generationId);
              org.thunderdog.challegram.Tgx101Diag.mark("video send " + info.generationId + ": upload started while compressing, " + (android.os.SystemClock.elapsedRealtime() - entry.tgx101StartedMs) + " ms after the start, " + (bytesCount / 1024) + " KB ready of ~" + (expectedSize / 1024) + " KB");
            }
            entry.reportBytes(Math.max(expectedSize, bytesCount), bytesCount);
          }
        }
      }
    };
    Runnable onComplete = () -> {
      synchronized (entry) {
        if (!entry.transcodeFinished.getAndSet(true)) {
          tdlib.filegen().finishGeneration(info);
          entries.remove(destinationPath);
        }
      }
    };
    RunnableData<String> onCancel = message -> {
      synchronized (entry) {
        if (!entry.transcodeFinished.getAndSet(true)) {
          if (!entry.canceled.get() && entry.sendOriginal.get()) {
            sendOriginal(info, entry);
          } else {
            StringBuilder b = new StringBuilder("Video conversion has been cancelled");
            if (entry.canceled.get()) {
              b.append(" by TDLib");
            }
            if (!StringUtils.isEmpty(message)) {
              b.append(": ").append(message);
            }
            String error = b.toString();
            tdlib.filegen().failGeneration(info, -1, error);
            entries.remove(destinationPath);
          }
        }
      }
    };
    info.setOnCancel(() -> {
      synchronized (entry) {
        entry.canceled.set(true);
        entry.transcodeFinished.set(true);
        entries.remove(destinationPath);
      }
      try {
        Log.i("Cancelling video generation");
        entry.cancel();
      } catch (Throwable t) {
        Log.i(t);
      }
    });
    final java.util.concurrent.atomic.AtomicReference<RunnableData<Throwable>> tgx101Failure = new java.util.concurrent.atomic.AtomicReference<>();
    final ProgressCallback tgx101Progress = onProgress;
    RunnableData<Throwable> onFailure = t -> {
      // TGx101 (user 2026-11-11 22:39): a compression that ran a while and then died was killed under it — the phone froze
      // the app with the screen off and the codec was gone on waking («Muxer error»). It starts again, up to two times,
      // once the screen is on, instead of failing the send
      if (t != null && !entry.canceled.get() && !entry.transcodeFinished.get() && entry.tgx101Retries < 2
        && android.os.SystemClock.elapsedRealtime() - entry.tgx101StartedMs > 5000) {
        entry.tgx101Retries++;
        org.thunderdog.challegram.Tgx101Diag.mark("file prep " + info.generationId + ": compression died after " + ((android.os.SystemClock.elapsedRealtime() - entry.tgx101StartedMs) / 1000) + " s (" + t.getClass().getSimpleName() + ": " + t.getMessage() + ") — again when the screen is on, try " + (entry.tgx101Retries + 1));
        org.thunderdog.challegram.service.Tgx101SendAwake.whenScreenOn(() -> queue.post(() -> {
          if (entry.canceled.get() || entry.transcodeFinished.get()) return;
          entry.tgx101StartedMs = android.os.SystemClock.elapsedRealtime();
          awaitOrConvertVideo(sourcePath, destinationPath, info, entry, tgx101Progress, onComplete, onCancel, tgx101Failure.get());
        }, 0));
        return;
      }
      synchronized (entry) {
        if (!entry.transcodeFinished.getAndSet(true)) {
          if (t != null) {
            Log.e("Failed to generate video: %s", t, sourcePath);
          } else {
            Log.i("No need to transcode video: %s", sourcePath);
          }
          if (!entry.canceled.get() && sendOriginalInCaseFileSizeGrows) {
            sendOriginal(info, entry);
          } else {
            tdlib.filegen().failGeneration(info, -1, Lang.getString(R.string.SendVideoError));
            entries.remove(destinationPath);
          }
        }
      }
    };

    if (!Config.MODERN_VIDEO_TRANSCODING_ENABLED && info.disableTranscoding()) {
      // Send original file only in case Transformer isn't used.
      sendOriginal(info, entry);
      return;
    }
    if (Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
      // TGx101 (user 2026-11-28 «видео уходит сразу, без подготовки, как в эталоне»): a video that needs no compression
      // goes as it is — its upload starts at once, no «Preparing the video»
      String decision = tgx101Decide(info, sourcePath);
      org.thunderdog.challegram.Tgx101Diag.mark("video send " + info.generationId + ": " + decision);
      if (decision.startsWith("original")) {
        sendOriginal(info, entry);
        return;
      }
    }

    tgx101Failure.set(onFailure);
    entry.tgx101StartedMs = android.os.SystemClock.elapsedRealtime();
    awaitOrConvertVideo(sourcePath, destinationPath, info, entry, onProgress, onComplete, onCancel, onFailure);
  }

  private final AtomicInteger runningVideoGenerations = new AtomicInteger();
  private final ArrayDeque<Runnable> pendingVideoGenerations = new ArrayDeque<>();

  private int maxParallelVideoGenerations () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      return MathUtils.clamp(Runtime.getRuntime().availableProcessors(), 1, 8);
    } else {
      return 1;
    }
  }

  private void awaitOrConvertVideo (String sourcePath, String destinationPath, VideoGenerationInfo info, Entry entry, ProgressCallback onProgress, Runnable onComplete, RunnableData<String> onCancel, RunnableData<Throwable> onFailure) {
    Runnable act = () -> {
      if (entry.canceled.get()) {
        return; // taken back while it waited its turn
      }
      runningVideoGenerations.incrementAndGet();
      // TGx101 (user 2026-12-21 21:54 «видео не отправлялось и висела бесконечная загрузка»): the place is given back once,
      // however the compression ends. A failed or cancelled one kept it, and after 8 of them every video waited forever
      final AtomicBoolean placeFreed = new AtomicBoolean();
      convertVideo(sourcePath, destinationPath, info, entry, onProgress, onComplete, onCancel, onFailure, () -> {
        if (placeFreed.getAndSet(true)) return;
        runningVideoGenerations.decrementAndGet();
        queue.post(this::checkPostponedVideoGenerations, 0);
      });
    };
    pendingVideoGenerations.add(act);
    checkPostponedVideoGenerations();
  }

  private void checkPostponedVideoGenerations () {
    int maxParallelOps = maxParallelVideoGenerations();
    while (!pendingVideoGenerations.isEmpty() && runningVideoGenerations.get() < maxParallelOps) {
      Runnable act = pendingVideoGenerations.removeFirst();
      act.run();
    }
  }

  private void convertVideo (String sourcePath, String destinationPath, VideoGenerationInfo info, Entry entry, ProgressCallback onProgress, Runnable onComplete, RunnableData<String> onCancel, RunnableData<Throwable> onFailure, Runnable after) {
    try {
      if (Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
        convertVideoComplexV2(sourcePath, destinationPath, info, entry, onProgress, onComplete, onCancel, onFailure, after);
      } else if (Config.LEGACY_VIDEO_TRANSCODING_ENABLED) {
        legacyConvertVideoComplex(this, AppContext.get(), sourcePath, destinationPath, info, entry, onProgress, onComplete, onCancel, onFailure, after);
      } else {
        onFailure.runWithData(new RuntimeException());
        U.run(after);
      }
    } catch (Throwable t) {
      Log.e(t);
      onFailure.runWithData(t);
      U.run(after);
    }
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private void convertVideoComplexV2 (String sourcePath, String destinationPath, VideoGenerationInfo info, Entry entry, ProgressCallback onProgress, Runnable onComplete, RunnableData<String> onCancel, RunnableData<Throwable> onFailure, Runnable after) throws FileNotFoundException {
    MediaMetadataRetriever retriever = U.openRetriever(sourcePath);
    if (retriever == null)
      throw new NullPointerException();

    final int inputVideoWidth, inputVideoHeight;
    int inputVideoRotation;
    final long inputVideoBitrate, inputDurationMs;
    try {
      inputVideoWidth = StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
      inputVideoHeight = StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
        inputVideoRotation = StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION));
      } else {
        inputVideoRotation = 0;
      }
      entry.inputVideoRotation = inputVideoRotation;
      inputVideoBitrate = StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE));
      inputDurationMs = StringUtils.parseLong(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
    } finally {
      U.closeRetriever(retriever);
    }

    Settings.VideoLimit videoLimit = info.getVideoLimit();
    if (videoLimit == null)
      videoLimit = new Settings.VideoLimit();

    int inputVideoFrameRate = getVideoFrameRate(AppContext.get(), sourcePath);
    int outputVideoFrameRate = videoLimit.getOutputFrameRate(inputVideoFrameRate);

    int outputVideoSquare;
    int outputHeightLimit;
    if (!info.disableTranscoding() && !videoLimit.size.isUnlimited() && (inputVideoWidth * inputVideoHeight) > (videoLimit.size.majorSize * videoLimit.size.minorSize)) {
      if (U.isRotated(inputVideoRotation)) {
        outputHeightLimit = inputVideoWidth > inputVideoHeight ? videoLimit.size.majorSize : videoLimit.size.minorSize;
      } else {
        outputHeightLimit = inputVideoHeight > inputVideoWidth ? videoLimit.size.majorSize : videoLimit.size.minorSize;
      }
      outputVideoSquare = videoLimit.size.majorSize * videoLimit.size.minorSize;
    } else {
      outputHeightLimit = 0;
      outputVideoSquare = inputVideoWidth * inputVideoHeight;
    }
    long outputVideoBitrate = Math.min(
      (videoLimit.bitrate != Settings.VideoLimit.BITRATE_UNKNOWN ? videoLimit.bitrate :
      (int) Math.round(outputVideoSquare * outputVideoFrameRate * Settings.VideoLimit.BITRATE_SCALE)),
      inputVideoBitrate
    );

    MediaItem.Builder mediaItemBuilder = new MediaItem.Builder()
      // a file's path is no link: «#» or «?» in its name cut it (user 2026-12-21 21:54)
      .setUri(sourcePath.startsWith("content://") ? android.net.Uri.parse(sourcePath) : android.net.Uri.fromFile(new File(sourcePath)));
    if (info.needTrim()) {
      mediaItemBuilder.setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder()
        .setStartPositionMs(TimeUnit.MICROSECONDS.toMillis(info.getStartTimeUs()))
        .setEndPositionMs(info.getEndTimeUs() == -1 ? C.TIME_END_OF_SOURCE : TimeUnit.MICROSECONDS.toMillis(info.getEndTimeUs()))
        .build()
      );
    }
    MediaItem mediaItem = mediaItemBuilder.build();

    EditedMediaItem.Builder editedMediaItemBuilder = new EditedMediaItem.Builder(mediaItem)
      .setRemoveAudio(info.needMute());

    List<Effect> videoEffects = new ArrayList<>();
    if (outputVideoFrameRate != inputVideoFrameRate) {
      videoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(outputVideoFrameRate));
    }
    if (outputHeightLimit > 0) {
      videoEffects.add(Presentation.createForHeight(outputHeightLimit));
    }
    CropState cropState = info.getCrop();
    if (CropEffectFactory.needScaleAndRotateEffect(cropState, info.getRotate())) {
      videoEffects.add(CropEffectFactory.createScaleAndRotateEffect(cropState, info.getRotate()));
    }
    if (CropEffectFactory.needCropRegionEffect(cropState)) {
      videoEffects.add(CropEffectFactory.createCropRegionEffect(cropState));
    }

    if (!videoEffects.isEmpty()) {
      editedMediaItemBuilder.setEffects(new Effects(
        Collections.emptyList(),
        videoEffects
      ));
    } else if (Config.TRANSCODE_ROTATED_VIDEOS_FOR_IOS_CLIENT && inputVideoRotation != 0) {
      editedMediaItemBuilder.setEffects(new Effects(
        Collections.emptyList(),
        Collections.emptyList()
      ));
    }

    EditedMediaItem editedMediaItem = editedMediaItemBuilder.build();

    // Transformer
    final AtomicBoolean transformFinished = new AtomicBoolean();
    Transformer.Builder transformerBuilder = new Transformer.Builder(AppContext.get())
      .setVideoMimeType(MimeTypes.VIDEO_H264)
      .addListener(new Transformer.Listener() {
        @Override
        public void onCompleted (@NonNull Composition composition, @NonNull ExportResult exportResult) {
          synchronized (transformFinished) {
            transformFinished.set(true);
            onComplete.run();
          }
          U.run(after);
        }

        @Override
        public void onError (@NonNull Composition composition, @NonNull ExportResult exportResult,
                             @NonNull ExportException exportException) {
          synchronized (transformFinished) {
            transformFinished.set(true);
            onFailure.runWithData(exportException);
          }
          U.run(after);
        }
      });
    if (!editedMediaItem.removeAudio) {
      transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC);
    }
    if (inputVideoBitrate > outputVideoBitrate) {
      VideoEncoderSettings videoEncoderSettings = new VideoEncoderSettings.Builder()
        .setBitrate((int) outputVideoBitrate)
        .build();
      transformerBuilder.setEncoderFactory(new DefaultEncoderFactory.Builder(AppContext.get())
        .setRequestedVideoEncoderSettings(videoEncoderSettings)
        .build());
    }

    // TGx101 (user 2026-11-28 «видео уходит сразу, без подготовки»): the compressed file is written so that its written
    // part never changes, and TDLib uploads it while the rest is compressed. TDLib picks the part size by the expected
    // size, so it is estimated at once (by the bitrate and the length) and refined by the progress
    long outputDurationMs = inputDurationMs;
    if (info.needTrim() && inputDurationMs > 0) {
      long endMs = info.getEndTimeUs() == -1 ? inputDurationMs : Math.min(inputDurationMs, TimeUnit.MICROSECONDS.toMillis(info.getEndTimeUs()));
      outputDurationMs = Math.max(0, endMs - TimeUnit.MICROSECONDS.toMillis(Math.max(0, info.getStartTimeUs())));
    }
    long estimateBitrate = (videoEffects.isEmpty() && inputVideoBitrate > 0 ? inputVideoBitrate : outputVideoBitrate) + (info.needMute() ? 0 : 128_000);
    long estimate = (long) (estimateBitrate / 8.0 * (outputDurationMs / 1000.0) * 1.15) + 64 * 1024;
    long sourceBytes = getBytesCount(sourcePath, true);
    if (sourceBytes > 0 && inputDurationMs > 0 && videoEffects.isEmpty()) {
      estimate = Math.max(estimate, (long) (sourceBytes * ((double) outputDurationMs / inputDurationMs) * 1.05));
    }
    entry.tgx101ExpectedSize = estimate;
    entry.tgx101Streaming = false;
    if (entry.reportedBytesCount > 0) {
      // a second try (the compression died): what TDLib took is gone, its upload starts over
      entry.resetProgress(estimate);
    }
    final long tgx101GenerationId = info.generationId;
    boolean streamable = tgx.flavor.StreamingMuxer.installStreamingMuxer(transformerBuilder,
      bytesCount -> onProgress.onReadyToUpload(bytesCount, entry.tgx101ExpectedSize),
      reason -> org.thunderdog.challegram.Tgx101Diag.mark("video send " + tgx101GenerationId + ": written whole, not while compressing (" + reason + ")")
    );
    org.thunderdog.challegram.Tgx101Diag.mark("video send " + info.generationId + ": compressing " + inputVideoWidth + "x" + inputVideoHeight + " " + (inputVideoBitrate / 1000) + " kbps → " + (outputHeightLimit > 0 ? "height " + outputHeightLimit : "same size") + ", " + (outputVideoBitrate / 1000) + " kbps, " + outputVideoFrameRate + " fps, " + (videoEffects.isEmpty() ? "no effects" : videoEffects.size() + " effects") + ", ~" + (estimate / 1024) + " KB" + (streamable ? ", uploading while compressing" : ""));

    entry.transformer = transformerBuilder.build();

    ProgressHolder progressHolder = new ProgressHolder();
    File outFile = new File(destinationPath);
    Runnable progressRunner = new Runnable() {
      // TGx101 (user 2026-10-30 09:10 «почему медиа не отправилось»: a 19 s screen recording stayed at «0 %» — the
      // conversion took a track it doesn't know, «Unsupported track type: -1», and never moved): a conversion that hasn't
      // moved for 20 s is dropped and the video goes as it is
      private int lastPercent = -1;
      private long movedAt = android.os.SystemClock.uptimeMillis();

      @Override
      public void run () {
        if (entry.transcodeFinished.get() || entry.canceled.get()) {
          U.run(after); // a cancelled Transformer calls nobody
          return;
        }
        synchronized (transformFinished) {
          if (transformFinished.get()) {
            return;
          }
          @Transformer.ProgressState int progressState = entry.transformer.getProgress(progressHolder);
          if (progressState == Transformer.PROGRESS_STATE_AVAILABLE) {
            double progress = (double) progressHolder.progress / 100.0;
            long fileSize = outFile.length();
            if (entry.tgx101Streaming) {
              // TGx101: the expected size by what is written so far, once there is enough of it
              if (progress >= 0.1 && fileSize > 0) {
                entry.tgx101ExpectedSize = Math.max(fileSize, (long) (fileSize / progress * 1.05));
              }
              onProgress.onTranscodeProgress(progress, entry.tgx101ExpectedSize);
            } else {
              onProgress.onTranscodeProgress(progress, fileSize);
            }
          }
          int percent = progressState == Transformer.PROGRESS_STATE_AVAILABLE ? progressHolder.progress : -1;
          long now = android.os.SystemClock.uptimeMillis();
          if (percent != lastPercent) {
            lastPercent = percent;
            movedAt = now;
          } else if (now - movedAt > 20_000L) {
            transformFinished.set(true);
            org.thunderdog.challegram.Tgx101Diag.mark("video send: conversion stuck at " + percent + " % for 20 s (state " + progressState + ") — sending the original");
            try {
              entry.transformer.cancel();
            } catch (Throwable ignored) { }
            synchronized (entry) {
              if (!entry.transcodeFinished.getAndSet(true) && !entry.canceled.get()) {
                sendOriginal(info, entry);
              }
            }
            U.run(after);
            return;
          }
          queue.post(this, 500L);
        }
      }
    };

    entry.transformer.start(editedMediaItem, destinationPath);
    progressRunner.run();
  }

  public void sendOriginal (VideoGenerationInfo info, Entry entry) {
    final long generationId = info.getGenerationId();
    final String sourcePath = info.getOriginalPath();
    final String destinationPath = info.getDestinationPath();

    entry.transcodeFinished.set(false);

    if (info.needTrim() || info.needMute() || info.getRotate() != 0 || info.hasCrop()) {
      entry.resetProgress(0);
      boolean success = false;
      try {
        success = convertVideoSimple(sourcePath, destinationPath, info, entry.canceled, null);
      } catch (Throwable t) {
        Log.w(Log.TAG_VIDEO, "Cannot trim video", t);
      }
      synchronized (entry) {
        if (!entry.transcodeFinished.getAndSet(true)) {
          if (success) {
            tdlib.filegen().finishGeneration(info);
          } else {
            tdlib.filegen().failGeneration(info, -1, Lang.getString(R.string.SendVideoError));
          }
          entries.remove(destinationPath);
        }
      }
      return;
    }

    long bytesCount = getBytesCount(sourcePath, true);
    entry.resetProgress(bytesCount);

    tdlib.filegen().getContentExecutor().execute(() -> {
      boolean success = false;
      try {
        File file = new File(sourcePath);
        try (Source in = Okio.source(file)) {
          success = tdlib.filegen().copy(generationId, sourcePath, in, destinationPath, file.length(), entry.canceled);
        }
      } catch (Throwable t) {
        Log.e("Cannot copy file, fromPath: %s", t, sourcePath);
      }
      synchronized (entry) {
        if (!entry.canceled.get()) {
          if (success) {
            tdlib.filegen().finishGeneration(info);
          } else {
            tdlib.filegen().failGeneration(info, -1, "Failed to copy file, make sure there's enough disk space");
          }
        }
        entries.remove(destinationPath);
      }
    });
  }

  /**
   * TGx101 (user 2026-11-28 «видео уходит сразу, без подготовки, как в эталоне»): «original…» when the video may go as
   * it is (its upload starts at once), «compress…» when it must be compressed — with why. It goes as it is when
   * «without compression» is on, or when it is already within the chosen quality: an MP4 with H.264 (and AAC) whose
   * size, frame rate and bitrate are not above what the compression would give. A crop and a trim always compress
   * (a trim without it would start at the key frame before the chosen point). A rotated video compresses too, as
   * before: Telegram for iOS shows a video turned by the file's rotation wrong ({@link Config#TRANSCODE_ROTATED_VIDEOS_FOR_IOS_CLIENT}).
   */
  private String tgx101Decide (VideoGenerationInfo info, String sourcePath) {
    if (info.hasCrop()) {
      return "compress (crop)";
    }
    if (info.disableTranscoding()) {
      return "original (without compression)";
    }
    if (info.needTrim()) {
      return "compress (trim)";
    }
    MediaMetadataRetriever retriever = null;
    android.media.MediaExtractor extractor = null;
    try {
      retriever = U.openRetriever(sourcePath);
      if (retriever == null) {
        return "compress (can't read the file)";
      }
      String container = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE);
      int rotation = Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 ? StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)) : 0;
      long bitrate = StringUtils.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE));
      long durationMs = StringUtils.parseLong(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
      if (!"video/mp4".equals(container)) {
        return "compress (container " + container + ")";
      }
      if (Config.TRANSCODE_ROTATED_VIDEOS_FOR_IOS_CLIENT && (rotation != 0 || info.getRotate() != 0)) {
        return "compress (rotated " + rotation + (info.getRotate() != 0 ? " + " + info.getRotate() : "") + ")";
      }

      extractor = new android.media.MediaExtractor();
      extractor.setDataSource(sourcePath);
      int width = 0, height = 0, videoTracks = 0;
      for (int i = 0; i < extractor.getTrackCount(); i++) {
        android.media.MediaFormat format = extractor.getTrackFormat(i);
        String mime = format.getString(android.media.MediaFormat.KEY_MIME);
        if (mime == null) {
          return "compress (a track without type)";
        }
        if (mime.startsWith("video/")) {
          if (!"video/avc".equals(mime)) {
            return "compress (video " + mime + ")";
          }
          videoTracks++;
          width = format.getInteger(android.media.MediaFormat.KEY_WIDTH);
          height = format.getInteger(android.media.MediaFormat.KEY_HEIGHT);
        } else if (mime.startsWith("audio/")) {
          if (!info.needMute() && !"audio/mp4a-latm".equals(mime)) {
            return "compress (audio " + mime + ")";
          }
        } else {
          return "compress (a " + mime + " track)";
        }
      }
      if (videoTracks != 1 || width <= 0 || height <= 0) {
        return "compress (" + videoTracks + " video tracks)";
      }

      Settings.VideoLimit videoLimit = info.getVideoLimit();
      if (videoLimit == null)
        videoLimit = new Settings.VideoLimit();
      String what = width + "x" + height;
      if (!videoLimit.size.isUnlimited() && (Math.max(width, height) > videoLimit.size.majorSize || Math.min(width, height) > videoLimit.size.minorSize)) {
        return "compress (" + what + " above " + videoLimit.size.majorSize + "x" + videoLimit.size.minorSize + ")";
      }
      int frameRate = getVideoFrameRate(AppContext.get(), sourcePath);
      int outputFrameRate = videoLimit.getOutputFrameRate(frameRate);
      what += " " + frameRate + " fps";
      if (frameRate > 0 && outputFrameRate < frameRate) {
        return "compress (" + what + " above " + outputFrameRate + " fps)";
      }
      if (bitrate <= 0 && durationMs > 0) {
        bitrate = getBytesCount(sourcePath, true) * 8 * 1000 / durationMs;
      }
      long targetBitrate = videoLimit.bitrate != Settings.VideoLimit.BITRATE_UNKNOWN ? videoLimit.bitrate :
        Math.round((double) width * height * (frameRate > 0 ? outputFrameRate : Settings.DEFAULT_FRAME_RATE) * Settings.VideoLimit.BITRATE_SCALE);
      what += " " + (bitrate / 1000) + " kbps";
      // the bitrate read is the whole file's: the sound's part (up to ~160 kbps) is allowed on top of the video's
      if (bitrate <= 0 || bitrate > targetBitrate + 160_000) {
        return "compress (" + what + " above " + (targetBitrate / 1000) + " kbps)";
      }
      return "original (" + what + ", within the chosen quality)";
    } catch (Throwable t) {
      return "compress (" + t.getClass().getSimpleName() + ": " + t.getMessage() + ")";
    } finally {
      if (extractor != null) {
        try {
          extractor.release();
        } catch (Throwable ignored) { }
      }
      if (retriever != null) {
        U.closeRetriever(retriever);
      }
    }
  }

  public Entry getProgressEntry (String path) {
    return entries.get(path);
  }

  private boolean convertVideoSimple (String sourcePath, String destinationPath, VideoGenerationInfo info, @Nullable AtomicBoolean isCancelled, RunnableLong onProgress) throws Throwable {
    if (info.hasCrop()) {
      return false;
    }
    VideoData videoData = new VideoData(sourcePath);
    try {
      return info.needTrim() ?
        videoData.editMovie(destinationPath, info.needMute(), info.getRotate(), (double) info.getStartTimeUs() / 1_000_000.0, info.getEndTimeUs() == -1 ? -1 : (double) info.getEndTimeUs() / 1_000_000.0, onProgress, isCancelled) :
        videoData.editMovie(destinationPath, info.needMute(), info.getRotate(), onProgress, isCancelled);
    } finally {
      videoData.release(); // TGx101: the source stayed open after every video
    }
  }

  public static void appendTwoVideos(String firstVideoPath, String secondVideoPath, String output, boolean needTrimFirstVideo, double startTime, double endTime) throws IOException {
    Movie[] inMovies = new Movie[2];

    inMovies[0] = MovieCreator.build(firstVideoPath);
    inMovies[1] = MovieCreator.build(secondVideoPath);

    List<Track> videoTracks = new LinkedList<>();
    List<Track> audioTracks = new LinkedList<>();

    for (int a = 0; a < 2; a++) {
      final Movie m = inMovies[a];
      for (Track track : m.getTracks()) {
        final Track outputTrack;
        if (needTrimFirstVideo && a == 0 && startTime != -1 && endTime != -1) {
          long currentSample = 0;
          double currentTime = 0;
          double lastTime = -1;
          long startSample = -1;
          long endSample = -1;
          long timescale = track.getTrackMetaData().getTimescale();
          for (long delta : track.getSampleDurations()) {
            if (currentTime > lastTime && currentTime <= startTime) {
              // current sample is still before the new starttime
              startSample = currentSample;
            }
            if (currentTime > lastTime && currentTime <= endTime) {
              // current sample is after the new start time and still before the new endtime
              endSample = currentSample;
            }
            lastTime = currentTime;
            currentTime += (double) delta / (double) timescale;
            currentSample++;
          }
          if (startSample != -1 && endSample == -1) {
            endSample = startSample + 1;
          }
          if (startSample == -1 || endSample == -1)
            throw new IllegalArgumentException();
          outputTrack = new CroppedTrack(track, startSample, endSample);
        } else {
          outputTrack =track;
        }

        if (track.getHandler().equals("soun")) {
          audioTracks.add(outputTrack);
        }
        if (track.getHandler().equals("vide")) {
          videoTracks.add(outputTrack);
        }
      }
    }

    Movie result = new Movie();
    if (!audioTracks.isEmpty()) {
      result.addTrack(new AppendTrack(audioTracks.toArray(new Track[audioTracks.size()])));
    }
    if (!videoTracks.isEmpty()) {
      result.addTrack(new AppendTrack(videoTracks.toArray(new Track[videoTracks.size()])));
    }

    BasicContainer out = (BasicContainer) new DefaultMp4Builder().build(result);
    try (RandomAccessFile f = new RandomAccessFile(output, "rw")) {
      try (FileChannel fc = f.getChannel()) {
        out.writeContainer(fc);
      }
    }
  }
}
