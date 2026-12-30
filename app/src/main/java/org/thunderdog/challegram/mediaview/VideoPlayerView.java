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
 * File created on 12/12/2016
 */
package org.thunderdog.challegram.mediaview;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.media3.common.C;
import androidx.media3.common.Effect;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.exoplayer.DecoderReuseEvaluation;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer;
import androidx.media3.exoplayer.source.ClippingMediaSource;
import androidx.media3.exoplayer.source.MediaSource;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.mediaview.crop.CropEffectFactory;
import org.thunderdog.challegram.mediaview.crop.CropState;
import org.thunderdog.challegram.mediaview.crop.CroppedLayout;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.telegram.CallManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibDataSource;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import tgx.player.OriginalVideoFailures;
import tgx.player.SoftwareVideo;
import tgx.player.SoftwareVideos;
import tgx.player.SystemVideoFormatSupport;
import tgx.player.VideoDecoderChoice;
import tgx.player.VideoDecoderOption;
import tgx.player.VideoDecoderOptions;
import tgx.player.VideoDecoderSelector;
import tgx.player.VideoDecoderSupport;
import tgx.player.VideoDecoders;
import tgx.player.VideoFailure;
import tgx.player.VideoFailureReason;
import tgx.player.VideoFrameMonitor;
import tgx.player.VideoFrameSample;
import tgx.td.data.HlsVideo;

public class VideoPlayerView implements Player.Listener, CallManager.CurrentCallListener, Runnable {
  private final Context context;
  private final Handler seekHandler;
  // private final TrackSelector selector;
  // private final LoadControl loadControl;
  private @Nullable ExoPlayer player;
  private String appliedEffectsId;
  private TextureView renderView;
  private CroppedLayout croppedLayout;
  private View targetView;

  private boolean noProgressUpdates;
  private boolean isLooping, forceLooping;

  private final ViewGroup parentView;
  private final int addIndex;
  private final boolean enableCropping;

  public interface ErrorHandler {
    void onError (
      @NonNull PlaybackException exception,
      @Nullable MediaItem item,
      boolean needsConnection
    );
  }

  public static String getErrorText (
    Context context,
    @NonNull PlaybackException error,
    @Nullable MediaItem item,
    boolean needsConnection
  ) {
    if (needsConnection) {
      return Lang.getString(R.string.VideoPlaybackNeedsConnection);
    }
    boolean isGif = item != null && item.isGifType();
    String exceededFormat = SoftwareVideos.exceededVideoFormatName(context, error);
    if (exceededFormat != null) {
      int exceededRes = isGif ? R.string.GifPlaybackExceeds : R.string.VideoPlaybackExceeds;
      return Lang.getString(exceededRes, exceededFormat);
    }
    if (U.isUnsupportedFormat(error)) {
      return Lang.getString(
        isGif ? R.string.GifPlaybackUnsupported : R.string.VideoPlaybackUnsupported
      );
    }
    return Lang.getString(isGif ? R.string.GifPlaybackError : R.string.VideoPlaybackError);
  }

  private final ErrorHandler errorHandler;

  private static final class Failure {
    private final PlaybackException error;
    private final @Nullable MediaItem item;
    private final boolean needsConnection;
    private boolean isAwaited;

    private Failure (PlaybackException error, @Nullable MediaItem item, boolean needsConnection) {
      this.error = error;
      this.item = item;
      this.needsConnection = needsConnection;
    }
  }

  // Shown again by its controls until another video is set
  private @Nullable Failure failure;

  public VideoPlayerView (Context context, ViewGroup parentView, int addIndex, boolean enableCropping, ErrorHandler onError) {
    this.context = context;
    this.parentView = parentView;
    this.addIndex = addIndex;
    this.seekHandler = new Handler(Looper.getMainLooper(), msg -> {
      updateTimes();
      return false;
    });
    this.enableCropping = !APPLY_CROP_EFFECTS && enableCropping;
    this.errorHandler = onError;
  }

  /** TGx101: the frame on screen now (smaller), for the closing animation — null when there's none */
  public @androidx.annotation.Nullable android.graphics.Bitmap tgx101CurrentFrame () {
    if (renderView == null || !renderView.isAvailable() || renderView.getWidth() <= 0) return null;
    try {
      float scale = Math.min(1f, 720f / Math.max(renderView.getWidth(), renderView.getHeight()));
      return renderView.getBitmap(Math.max(1, Math.round(renderView.getWidth() * scale)), Math.max(1, Math.round(renderView.getHeight() * scale)));
    } catch (Throwable t) {
      return null;
    }
  }

  /** TGx101: the frame on screen now, 192 px at most — the bird's «Досмотреть» shows it */
  private @androidx.annotation.Nullable android.graphics.Bitmap tgx101BirdFrame () {
    if (Build.VERSION.SDK_INT < 21) return null; // 2.6 s of the main thread on Lenovo S820 (2026-12-30); the bird goes without the picture
    if (renderView == null || !renderView.isAvailable() || renderView.getWidth() <= 0) return null;
    try {
      float scale = Math.min(1f, 192f / Math.max(renderView.getWidth(), renderView.getHeight()));
      return renderView.getBitmap(Math.max(1, Math.round(renderView.getWidth() * scale)), Math.max(1, Math.round(renderView.getHeight() * scale)));
    } catch (Throwable t) {
      return null;
    }
  }

  /** TGx101: the current frame shrunk into {@code into} (a few dozen pixels) — for the glow behind the video */
  public boolean tgx101GrabInto (android.graphics.Bitmap into) {
    if (renderView == null || !renderView.isAvailable() || renderView.getWidth() <= 0) return false;
    try {
      return renderView.getBitmap(into) != null;
    } catch (Throwable t) {
      return false;
    }
  }

  private int tgx101Rotation;
  private android.view.Surface tgx101CopySurface;
  private android.graphics.SurfaceTexture tgx101CopyFor;
  private boolean tgx101CopyFailed;

  /** The rotation the decoder's frames still need on screen (the TextureView turns them; a copy of the raw frame does not) */
  public int tgx101Rotation () {
    return tgx101Rotation;
  }

  public boolean tgx101CanCopyAsync () {
    return Build.VERSION.SDK_INT >= 26 && !tgx101CopyFailed && renderView != null && renderView.isAvailable();
  }

  /**
   * TGx101 (Xiaomi 2026-12-08: TextureView.getBitmap took 24 ms of the main thread for a 48-px picture — on every video frame
   * the glow cost a quarter of the frames): the video's last frame copied by the GPU straight from its own queue, scaled into
   * {@code into}, the main thread never waits. The frame comes as the decoder gave it — not turned, see {@link #tgx101Rotation()}.
   * {@code done} gets true when the picture is there; false — and this path is off for this view — if the system refused it.
   */
  public boolean tgx101CopyAsync (android.graphics.Bitmap into, Handler on, androidx.core.util.Consumer<Boolean> done) {
    if (!tgx101CanCopyAsync()) return false;
    try {
      android.graphics.SurfaceTexture st = renderView.getSurfaceTexture();
      if (st == null) return false;
      if (tgx101CopySurface == null || tgx101CopyFor != st) {
        if (tgx101CopySurface != null) tgx101CopySurface.release();
        tgx101CopySurface = new android.view.Surface(st);
        tgx101CopyFor = st;
      }
      final android.view.Surface surface = tgx101CopySurface;
      // Up to Android 13 PixelCopy.request copies right in the calling thread and only posts the result
      // (Xiaomi 2026-12-08: «frame read» 25 ms, the main thread still slow) — so the request itself goes to the glow thread.
      on.post(() -> {
        try {
          if (!surface.isValid()) { done.accept(false); return; }
          android.view.PixelCopy.request(surface, into, result -> {
            boolean ok = result == android.view.PixelCopy.SUCCESS;
            if (!ok && result != android.view.PixelCopy.ERROR_SOURCE_NO_DATA) {
              tgx101CopyFailed = true;
              org.thunderdog.challegram.Tgx101Diag.mark("glow: the GPU copy of the frame refused (" + result + ") — back to the slow read, rarely");
            }
            done.accept(ok);
          }, on);
        } catch (Throwable t) {
          done.accept(false);
        }
      });
      return true;
    } catch (Throwable t) {
      tgx101CopyFailed = true;
      org.thunderdog.challegram.Tgx101Diag.mark("glow: the GPU copy of the frame failed — " + t.getClass().getSimpleName());
      return false;
    }
  }

  public float tgx101FrameRatio () {
    return renderView != null && renderView.getHeight() > 0 ? (float) renderView.getWidth() / renderView.getHeight() : 0f;
  }

  public void prepareTextureView () {
    if (renderView == null) {
      this.renderView = new TextureView(context);
      this.renderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (enableCropping) {
      if (croppedLayout == null) {
        croppedLayout = new CroppedLayout(context);
        croppedLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        croppedLayout.addView(renderView);
        croppedLayout.setTag(this);
      }
      targetView = croppedLayout;
    } else {
      targetView = renderView;
    }
  }

  public View getTargetView () {
    return targetView;
  }

  public void forceLooping (boolean force) {
    this.forceLooping = force;
  }

  /** TGx101: the player settings' «Repeat» switched while a video plays */
  // TGx101 (user 2026-10-05): subtitles — the video's own text tracks (mkv / mp4) or an external .srt file

  /** Where the current cues go (the viewer's subtitle line); null text — nothing to show */
  public static @Nullable me.vkryl.core.lambda.RunnableData<CharSequence> tgx101CueSink;

  @Override
  public void onCues (@NonNull androidx.media3.common.text.CueGroup cueGroup) {
    if (tgx101CueSink == null) return;
    StringBuilder b = new StringBuilder();
    for (androidx.media3.common.text.Cue cue : cueGroup.cues) {
      if (cue.text == null) continue;
      if (b.length() > 0) b.append('\n');
      b.append(cue.text);
    }
    tgx101CueSink.runWithData(b.length() > 0 && org.thunderdog.challegram.unsorted.Settings.instance().tgx101Subtitles() ? b : null);
  }

  private @Nullable MediaItem tgx101QualityItem;
  private boolean tgx101PlayingStream;
  private @Nullable MediaItem tgx101StreamFailed;

  /** TGx101 (user 2026-10-27 «качество видео — значок HD вверху»): the stream's quality — «Auto» (the player's own
   *  choice by the network) or the one picked in the viewer (Settings, kept for the next videos when they have it) */
  public void tgx101ApplyQuality () {
    if (player == null) return;
    int quality = org.thunderdog.challegram.unsorted.Settings.instance().tgx101VideoQuality();
    TdApi.AlternativeVideo v = quality > 0 && tgx101QualityItem != null ? tgx101QualityItem.tgx101Alternative(quality) : null;
    androidx.media3.common.TrackSelectionParameters.Builder b = player.getTrackSelectionParameters().buildUpon();
    if (v != null) {
      b.setMaxVideoSize(v.width, v.height).setMinVideoSize(v.width, v.height);
    } else {
      b.clearVideoSizeConstraints().setMinVideoSize(0, 0);
    }
    player.setTrackSelectionParameters(b.build());
  }

  /** The subtitle setting changed: pick (or drop) a text track */
  public void tgx101ApplySubtitles () {
    if (player == null) return;
    boolean on = org.thunderdog.challegram.unsorted.Settings.instance().tgx101Subtitles();
    player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
      .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !on)
      .setPreferredTextLanguages("ru", "uk", "en")
      .setSelectUndeterminedTextLanguage(true)
      .build());
    if (!on && tgx101CueSink != null) tgx101CueSink.runWithData(null);
    tgx101SubKick();
  }

  // An external subtitle file is parsed here (SRT / VTT timings) and shown by the playback position — no extra media
  // source (merging it with the playing video failed at runtime on some videos)
  private final java.util.ArrayList<long[]> tgx101SubTimes = new java.util.ArrayList<>();
  private final java.util.ArrayList<String> tgx101SubTexts = new java.util.ArrayList<>();
  private String tgx101SubShown;

  private final Runnable tgx101SubTick = new Runnable() {
    @Override
    public void run () {
      if (player == null || tgx101SubTimes.isEmpty()) return;
      long pos = player.getCurrentPosition();
      String text = null;
      for (int i = 0; i < tgx101SubTimes.size(); i++) {
        long[] t = tgx101SubTimes.get(i);
        if (pos >= t[0] && pos <= t[1]) { text = tgx101SubTexts.get(i); break; }
      }
      if (!org.thunderdog.challegram.unsorted.Settings.instance().tgx101Subtitles()) text = null;
      if (!StringUtils.equalsOrBothEmpty(text, tgx101SubShown)) {
        tgx101SubShown = text;
        if (tgx101CueSink != null) tgx101CueSink.runWithData(text);
      }
      if (isPlaying) seekHandler.postDelayed(this, 150); // a paused video's line changes only by a seek: tgx101SubKick()
    }
  };

  private void tgx101SubKick () {
    if (tgx101SubTimes.isEmpty()) return;
    seekHandler.removeCallbacks(tgx101SubTick);
    seekHandler.post(tgx101SubTick);
  }

  private static long tgx101ParseTime (String t) {
    // 00:01:02,345 or 01:02.345
    t = t.trim().replace(',', '.');
    String[] parts = t.split(":");
    double seconds = 0;
    for (String part : parts) seconds = seconds * 60 + Double.parseDouble(part.trim());
    return (long) (seconds * 1000);
  }

  public boolean tgx101LoadSubtitles (android.net.Uri uri, String name) {
    if (player == null) return false;
    tgx101SubTimes.clear();
    tgx101SubTexts.clear();
    try (java.io.InputStream in = context.getContentResolver().openInputStream(uri)) {
      if (in == null) return false;
      java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in, java.nio.charset.Charset.forName("UTF-8")));
      String line;
      long[] time = null;
      StringBuilder text = new StringBuilder();
      while ((line = reader.readLine()) != null) {
        line = line.replace("\uFEFF", "");
        int arrow = line.indexOf("-->");
        if (arrow != -1) {
          if (time != null && text.length() > 0) { tgx101SubTimes.add(time); tgx101SubTexts.add(text.toString().trim()); }
          String end = line.substring(arrow + 3).trim();
          int space = end.indexOf(' ');
          if (space != -1) end = end.substring(0, space);
          time = new long[] {tgx101ParseTime(line.substring(0, arrow)), tgx101ParseTime(end)};
          text.setLength(0);
        } else if (line.trim().isEmpty()) {
          if (time != null && text.length() > 0) { tgx101SubTimes.add(time); tgx101SubTexts.add(text.toString().trim()); }
          time = null;
          text.setLength(0);
        } else if (time != null) {
          if (text.length() > 0) text.append('\n');
          text.append(line.replaceAll("<[^>]+>", "").replaceAll("\\{[^}]*\\}", ""));
        }
      }
      if (time != null && text.length() > 0) { tgx101SubTimes.add(time); tgx101SubTexts.add(text.toString().trim()); }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: subtitles file failed " + t.getClass().getSimpleName());
      return false;
    }
    if (tgx101SubTimes.isEmpty()) return false;
    org.thunderdog.challegram.unsorted.Settings.instance().setTgx101Subtitles(true);
    seekHandler.removeCallbacks(tgx101SubTick);
    seekHandler.post(tgx101SubTick);
    org.thunderdog.challegram.Tgx101Diag.mark("player: subtitles file loaded, " + tgx101SubTimes.size() + " lines");
    return true;
  }

  public void tgx101ApplyLooping () {
    setLooping(forceLooping || org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerLoop() || (currentItem != null && (currentItem.isSecret() || currentItem.isGifType())));
  }

  private void setLooping (boolean isLooping) {
    this.isLooping = isLooping;
  }

  public void setNoProgressUpdates (boolean noProgressUpdates) {
    this.noProgressUpdates = noProgressUpdates;
  }

  // ExoPlayer stuff

  private @Nullable MediaItem currentItem;

  private static final OriginalVideoFailures originalFailures = new OriginalVideoFailures();

  // HLS of the original that plays, while it may still give way to it
  private @Nullable HlsVideo alternativesOfOriginal;
  private boolean hasOriginalFailed;
  private boolean isPlayingOriginal;

  private @Nullable MediaItem downloadedAlternativesItem;
  private @Nullable HlsVideo downloadedAlternatives;

  private final VideoDecoderSelector decoderSelector = new VideoDecoderSelector();
  private @Nullable MediaItem failedDecodersItem;
  private boolean hasFailedDecodersOfHls;

  private @Nullable String videoDecoderName;
  private @Nullable Format videoFormat;
  private boolean hasRenderedFrame;
  // Of software or of a failure, once per video
  private boolean hasWarned;
  private boolean awaitsDecoders;

  private static final long FRAMES_CHECK_MS = 1_000L;
  // With FRAMES_CHECK_MS less than the longest step of VideoFrameMonitor
  private static final long FRAMES_RETRY_MS = 1_000L;
  private final VideoFrameMonitor frameMonitor = new VideoFrameMonitor();
  private long framesCheckTimeMs;

  private @Nullable VideoDecoderOption chosenDecoder;
  private @Nullable String chosenMimeType;
  private @Nullable VideoFailure chosenDecoderFailure;

  public @Nullable String getVideoDecoderName () {
    return videoDecoderName;
  }

  public List<VideoDecoderOption> getVideoDecoders () {
    if (videoFormat == null) {
      return Collections.emptyList();
    }
    return VideoDecoderOptions.findVideoDecoders(
      videoFormat,
      decoderSelector,
      new SystemVideoFormatSupport(context),
      videoDecoderName
    );
  }

  public void chooseVideoDecoder (VideoDecoderOption decoder) {
    if (player != null && currentItem != null && videoFormat != null) {
      chosenDecoderFailure = null;
      setChosenDecoder(decoder);
      chosenMimeType = videoFormat.sampleMimeType;
      restartVideo();
    }
  }

  private void setChosenDecoder (@Nullable VideoDecoderOption decoder) {
    chosenDecoder = decoder;
    chosenMimeType = null;
    decoderSelector.setChosenDecoder(
      decoder != null && !decoder.isExtension ? decoder.name : null
    );
  }

  private int getVideoExtensionMode () {
    if (chosenDecoder == null) {
      return U.getExtensionMode(preferVideoExtensions);
    }
    return chosenDecoder.isExtension ?
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER :
      DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF;
  }

  private void restartVideo () {
    MediaItem mediaItem = currentItem;
    long positionMs = player.getCurrentPosition();
    // A new player, as the old one may still report its errors
    releasePlayer();
    currentItem = null;
    setVideo(mediaItem, hasOriginalFailed);
    if (player != null) {
      player.seekTo(positionMs);
    }
  }

  public void checkSoftwareVideo () {
    showChosenDecoderFailure();
    checkSoftwareVideo(player);
    if (player != null) {
      checkVideoTracks(player.getCurrentTracks());
    }
  }

  private boolean isChosenDecoder (@Nullable String decoderName) {
    return chosenDecoder != null && chosenDecoder.name.equals(decoderName);
  }

  private void checkSoftwareVideo (ExoPlayer decodingPlayer) {
    // A software decoder that fails too gives way to the alert of the failure
    if (decodingPlayer != player || callback == null || currentItem == null || awaitsDecoders ||
      hasWarned || !hasRenderedFrame || currentItem.isGifType() || videoDecoderName == null ||
      videoFormat == null || isChosenDecoder(videoDecoderName)) {
      return;
    }
    SoftwareVideo softwareVideo = SoftwareVideos.findSoftwareVideo(
      videoDecoderName,
      videoFormat,
      decoderSelector,
      new SystemVideoFormatSupport(context)
    );
    if (softwareVideo != null && callback.onSoftwareVideo(softwareVideo)) {
      hasWarned = true;
    }
  }

  @Override
  public void onTracksChanged (@NonNull Tracks tracks) {
    checkVideoTracks(tracks);
  }

  private void checkVideoTracks (Tracks tracks) {
    // ExoPlayer plays the sound alone, without an error
    if (callback == null || currentItem == null || currentItem.isGifType() || hasWarned ||
      !tracks.containsType(C.TRACK_TYPE_VIDEO) ||
      tracks.isTypeSupported(C.TRACK_TYPE_VIDEO, true)) {
      return;
    }
    if (alternativesOfOriginal != null && !VideoDecoders.areVideoDecodersQueried()) {
      // Whether its alternatives would play is known only once the decoders are queried
      ExoPlayer tracksPlayer = player;
      VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
        if (tracksPlayer == player && player != null) {
          checkVideoTracks(player.getCurrentTracks());
        }
      }));
      return;
    }
    if (replaceFailedOriginal(null)) {
      return;
    }
    VideoFailureReason reason = needsConnection() ?
      VideoFailureReason.NEEDS_CONNECTION : VideoFailureReason.NO_DECODER;
    for (Tracks.Group group : tracks.getGroups()) {
      if (group.getType() == C.TRACK_TYPE_VIDEO) {
        warnOfFailure(new VideoFailure(
          reason,
          group.getTrackFormat(0),
          null,
          null,
          Collections.emptyList(),
          null,
          null
        ));
        break;
      }
    }
  }

  private void warnOfFailure (VideoFailure failure) {
    if (callback.onVideoFailure(failure)) {
      hasWarned = true;
    }
  }

  private void showChosenDecoderFailure () {
    // Once the default decoder shows a frame, so that it isn't offered and the menu has closed
    VideoFailure failure = chosenDecoderFailure;
    if (failure == null || callback == null || !hasRenderedFrame || videoDecoderName == null) {
      return;
    }
    List<VideoDecoderOption> otherDecoders = new ArrayList<>();
    for (VideoDecoderOption decoder : VideoDecoderOptions.findVideoDecoders(
      failure.format,
      decoderSelector,
      new SystemVideoFormatSupport(context),
      videoDecoderName
    )) {
      if (!decoder.name.equals(videoDecoderName)) {
        otherDecoders.add(decoder);
      }
    }
    if (callback.onVideoFailure(new VideoFailure(
      failure.reason,
      failure.format,
      failure.decoderName,
      failure.decoder,
      otherDecoders,
      null,
      failure.error
    ))) {
      chosenDecoderFailure = null;
      hasWarned = true;
    }
  }

  private void checkVideoFrames () {
    long timeMs = SystemClock.elapsedRealtime();
    if (timeMs - framesCheckTimeMs < FRAMES_CHECK_MS) {
      return;
    }
    framesCheckTimeMs = timeMs;
    VideoFrameSample sample = createFrameSample(timeMs);
    if (sample == null) {
      frameMonitor.reset();
      return;
    }
    VideoFailureReason reason = frameMonitor.add(sample);
    if (reason != null) {
      checkFailedDecoder(reason, sample);
      if (!hasWarned) {
        // E.g. Picture-in-Picture, which hides the warning
        framesCheckTimeMs = timeMs + FRAMES_RETRY_MS;
      }
    }
  }

  private @Nullable VideoFrameSample createFrameSample (long timeMs) {
    boolean isShown = renderView.isAvailable() &&
      UI.getContext(context).getActivityState() == UI.State.RESUMED;
    if (!isShown || callback == null || currentItem == null || currentItem.isGifType() ||
      hasWarned || awaitsDecoders || videoDecoderName == null || videoFormat == null ||
      isChosenDecoder(videoDecoderName) ||
      decoderSelector.findDecoder(videoDecoderName, videoFormat) == null) {
      return null;
    }
    DecoderCounters counters = player.getVideoDecoderCounters();
    if (counters == null) {
      return null;
    }
    counters.ensureUpdated();
    long positionMs = player.getCurrentPosition();
    long bufferedPositionMs = player.getBufferedPosition();
    long durationMs = player.getDuration();
    return new VideoFrameSample(
      timeMs,
      positionMs,
      durationMs != C.TIME_UNSET ? durationMs : 0L,
      bufferedPositionMs - positionMs,
      durationMs != C.TIME_UNSET && bufferedPositionMs >= durationMs,
      player.isPlaying(),
      player.getPlaybackState() == Player.STATE_BUFFERING && player.getPlayWhenReady(),
      videoDecoderName,
      Math.max(videoFormat.frameRate, 0f),
      counters.queuedInputBufferCount,
      counters.renderedOutputBufferCount,
      counters.skippedOutputBufferCount,
      counters.droppedBufferCount,
      counters.droppedInputBufferCount
    );
  }

  private void checkFailedDecoder (VideoFailureReason reason, VideoFrameSample sample) {
    List<VideoDecoderOption> otherDecoders = new ArrayList<>();
    VideoDecoderOption current = null;
    for (VideoDecoderOption decoder : getVideoDecoders()) {
      if (decoder.name.equals(videoDecoderName)) {
        current = decoder;
      } else if (decoder.isExtension && decoder.claimsFormat) {
        // Ours, as another decoder of the system may fail too
        otherDecoders.add(0, decoder);
      } else {
        otherDecoders.add(decoder);
      }
    }
    String counters = "rendered " + sample.rendered + ", dropped " + sample.dropped +
      ", skipped " + sample.skipped + ", queued " + sample.queued;
    if (reason == VideoFailureReason.NO_OUTPUT) {
      if (!hasRenderedFrame && !isFormatClaimed(current, otherDecoders)) {
        failWithoutPicture(current, counters);
        return;
      }
      reason = VideoFailureReason.NO_FRAMES;
    }
    // A decoder that says it's too slow for the video drops frames as it should
    boolean isExpected = reason == VideoFailureReason.DROPS_FRAMES &&
      current != null && !current.claimsFormat;
    if (!otherDecoders.isEmpty() && !isExpected) {
      warnOfFailure(new VideoFailure(
        reason,
        videoFormat,
        videoDecoderName,
        current,
        otherDecoders,
        counters,
        null
      ));
    }
  }

  private boolean isFormatClaimed (
    @Nullable VideoDecoderOption current,
    List<VideoDecoderOption> otherDecoders
  ) {
    // Also by decoders that failed on it, e.g. for a while
    if (current == null || current.claimsFormat) {
      return true;
    }
    for (VideoDecoderOption decoder : otherDecoders) {
      if (decoder.claimsFormat) {
        return true;
      }
    }
    SystemVideoFormatSupport support = new SystemVideoFormatSupport(context);
    for (MediaCodecInfo decoder : decoderSelector.decodersOf(videoFormat)) {
      if (support.claimsFormat(decoder, videoFormat)) {
        return true;
      }
    }
    return false;
  }

  private void failWithoutPicture (VideoDecoderOption decoder, String counters) {
    if (!VideoDecoders.areVideoDecodersQueried()) {
      // Its text names the format once they're queried, at one of the next steps
      VideoDecoders.prefetchVideoDecoders();
      return;
    }
    if (replaceFailedOriginal(null)) {
      return;
    }
    if (needsConnection()) {
      warnOfFailure(new VideoFailure(
        VideoFailureReason.NEEDS_CONNECTION,
        videoFormat,
        videoDecoderName,
        decoder,
        Collections.emptyList(),
        counters,
        null
      ));
      return;
    }
    int rendererIndex = C.INDEX_UNSET;
    String rendererName = "VideoRenderer";
    for (int i = 0; i < player.getRendererCount(); i++) {
      Renderer renderer = player.getRenderer(i);
      if (renderer.getTrackType() == C.TRACK_TYPE_VIDEO &&
        renderer.getState() != Renderer.STATE_DISABLED) {
        rendererIndex = i;
        rendererName = renderer.getName();
        break;
      }
    }
    ExoPlaybackException error = SoftwareVideos.noVideoPictureError(
      videoDecoderName + " shows no frame: " + counters,
      rendererName,
      rendererIndex,
      videoFormat
    );
    if (callback.onVideoFailure(new VideoFailure(
      VideoFailureReason.NO_OUTPUT,
      videoFormat,
      videoDecoderName,
      decoder,
      Collections.emptyList(),
      counters,
      error
    ))) {
      Log.e(Log.TAG_VIDEO, "Unable to play video", error);
      stopAtFailure(new Failure(error, currentItem, false));
    }
  }

  private static boolean hasFailedInHardware (HlsVideo hlsVideo) {
    return originalFailures.isRemembered(hlsVideo.video.video.remote.uniqueId);
  }

  private static boolean allowsHls (@Nullable HlsVideo hlsVideo) {
    return hlsVideo != null && hlsVideo.hasSupportedCodecs() &&
      !Settings.instance().getNewSetting(Settings.SETTING_FLAG_FORCE_DISABLE_HLS_VIDEO);
  }

  private static boolean canReplaceOriginal (HlsVideo hlsVideo, boolean isConnectedOrUpdating) {
    return VideoDecoders.areVideoDecodersQueried() &&
      hlsVideo.canReplaceOriginal(VideoDecoders.getVideoDecoderSupport(), isConnectedOrUpdating);
  }

  private @Nullable HlsVideo findReplacementOfOriginal (MediaItem mediaItem, HlsVideo hlsVideo) {
    if (canReplaceOriginal(hlsVideo, mediaItem.tdlib().isConnectedOrUpdating())) {
      return hlsVideo;
    }
    return mediaItem == downloadedAlternativesItem ? downloadedAlternatives : null;
  }

  private void findDownloadedAlternatives (MediaItem mediaItem, HlsVideo hlsVideo) {
    if (!VideoDecoders.areVideoDecodersQueried()) {
      VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
        if (currentItem == mediaItem && VideoDecoders.areVideoDecodersQueried()) {
          findDownloadedAlternatives(mediaItem, hlsVideo);
        }
      }));
      return;
    }
    VideoDecoderSupport decoders = VideoDecoders.getVideoDecoderSupport();
    if (!hlsVideo.canReplaceOriginal(decoders, true)) {
      return;
    }
    List<TdApi.AlternativeVideo> alternatives = hlsVideo.playableVideos(decoders, false);
    List<TdApi.File> files = new ArrayList<>();
    for (TdApi.AlternativeVideo alternative : alternatives) {
      files.add(alternative.video);
      files.add(alternative.hlsFile);
    }
    Set<Integer> downloadedFileIds = Collections.synchronizedSet(new HashSet<>());
    AtomicInteger remainingFiles = new AtomicInteger(files.size());
    for (TdApi.File file : files) {
      mediaItem.tdlib().send(new TdApi.GetFile(file.id), (result, error) -> {
        if (result != null && TD.isFileLoaded(result)) {
          downloadedFileIds.add(result.id);
        }
        if (remainingFiles.decrementAndGet() == 0) {
          UI.post(() ->
            setDownloadedAlternatives(mediaItem, hlsVideo, alternatives, downloadedFileIds)
          );
        }
      });
    }
  }

  private void setDownloadedAlternatives (
    MediaItem mediaItem,
    HlsVideo hlsVideo,
    List<TdApi.AlternativeVideo> alternatives,
    Set<Integer> downloadedFileIds
  ) {
    if (currentItem != mediaItem) {
      return;
    }
    List<TdApi.AlternativeVideo> downloaded = new ArrayList<>();
    for (TdApi.AlternativeVideo alternative : alternatives) {
      if (downloadedFileIds.contains(alternative.video.id) &&
        downloadedFileIds.contains(alternative.hlsFile.id)) {
        downloaded.add(alternative);
      }
    }
    downloadedAlternativesItem = mediaItem;
    downloadedAlternatives = downloaded.isEmpty() ? null :
      new HlsVideo(hlsVideo.video, downloaded.toArray(new TdApi.AlternativeVideo[0]));
    if (downloadedAlternatives != null && hasOriginalFailed && isPlayingOriginal &&
      player != null && findReplacementOfOriginal(mediaItem, hlsVideo) == downloadedAlternatives) {
      playAlternativesOfOriginal(downloadedAlternatives, null);
    }
  }

  private void playAlternativesOfOriginal (
    HlsVideo replacement,
    @Nullable PlaybackException error
  ) {
    Log.w(
      Log.TAG_VIDEO,
      "Unable to play the original video in hardware, playing its alternatives, " +
        "remembered: %b, downloaded: %b",
      error,
      originalFailures.isRemembered(replacement.video.video.remote.uniqueId),
      replacement == downloadedAlternatives
    );
    restartVideo();
  }

  private boolean replaceFailedOriginal (@Nullable PlaybackException error) {
    MediaItem mediaItem = currentItem;
    HlsVideo hlsVideo = alternativesOfOriginal;
    if (player == null || mediaItem == null || hlsVideo == null) {
      return false;
    }
    alternativesOfOriginal = null;
    String uniqueId = hlsVideo.video.video.remote.uniqueId;
    if (!hasOriginalFailed) {
      hasOriginalFailed = true;
      if (error != null) {
        originalFailures.addDecoderError(uniqueId, error.errorCode);
      } else {
        originalFailures.addSoftwareDecoder(uniqueId);
      }
    }
    HlsVideo replacement = findReplacementOfOriginal(mediaItem, hlsVideo);
    if (replacement == null) {
      return false;
    }
    playAlternativesOfOriginal(replacement, error);
    return true;
  }

  private void replaceOriginalIfSoftware (
    ExoPlayer decodingPlayer,
    HlsVideo hlsVideo,
    String decoderName
  ) {
    // Events of a released player may still come
    // ExoPlayer starts a software decoder when the hardware one fails to start or is missing
    if (decodingPlayer == player && hlsVideo == alternativesOfOriginal &&
      !isChosenDecoder(decoderName) && VideoDecoders.isSoftwareVideoDecoder(decoderName)) {
      replaceFailedOriginal(null);
    }
  }

  private void releasePlayer () {
    // It may report a failure to release its surface at once
    player.removeListener(this);
    player.setVideoTextureView(null);
    Views.removeFromParent(targetView);
    // TGx101: release() blocks the main thread for ~120 ms (it waits for the playback thread) — done right as the
    // viewer starts its close animation it ate the whole shrink into the post. Silence it now, release once it's over
    final ExoPlayer released = player;
    released.setPlayWhenReady(false);
    released.setVolume(0f);
    UI.post(() -> {
      org.thunderdog.challegram.Tgx101Diag.playerReleased(released);
      released.release();
    }, 400);
    player = null;
    needPrepareOnSurface = false;
    awaitsDecoders = false;
    resetVideoDecoder();
  }

  private void resetVideoDecoder () {
    videoDecoderName = null;
    videoFormat = null;
    hasRenderedFrame = false;
    frameMonitor.reset();
  }

  public void setVideo (@Nullable MediaItem mediaItem) {
    failure = null;
    if (mediaItem != currentItem) {
      hasWarned = false;
      chosenDecoderFailure = null;
      setChosenDecoder(null);
      hasRetriedAudio = false;
      hasRetriedVideo = false;
      preferAudioExtensions = Config.PREFER_AUDIO_EXTENSIONS;
      preferVideoExtensions = Config.PREFER_VIDEO_EXTENSIONS;
    }
    setVideo(mediaItem, false);
  }

  private void setVideo (@Nullable MediaItem mediaItem, boolean hasOriginalFailed) {
    if (!Config.VIDEO_PLAYER_AVAILABLE) {
      if (mediaItem != null && mediaItem.isLoaded()) {
        U.openFile(UI.getContext(context).navigation().getCurrentStackItem(), mediaItem.getSourceVideo());
      }
      return;
    }
    prepareTextureView();
    setMuted(mediaItem != null && mediaItem.needMute());
    setLooping(forceLooping || org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerLoop() || (mediaItem != null && (mediaItem.isSecret() || mediaItem.isGifType())));
    setNoProgressUpdates(mediaItem != null && mediaItem.isSecret());
    if (mediaItem != null) {
      TdlibManager.instance().calls().addCurrentCallListener(this);
    } else {
      TdlibManager.instance().calls().removeCurrentCallListener(this);
    }
    if (this.currentItem == mediaItem) {
      return;
    }
    if (this.currentItem != null && player != null) {
      // (user 2026-12-10 «продолжение должно срабатывать, если я выхожу из видео любым способом»): kept in the
      // background the player still knows where it was
      Tgx101VideoResume.rememberFrame(this.currentItem, tgx101BirdFrame());
      Tgx101VideoResume.save(this.currentItem, player.getCurrentPosition(), player.getDuration());
    }
    this.currentItem = mediaItem;
    // TGx101: an external subtitle file belongs to the video it was picked for — not to the next one
    if (!tgx101SubTimes.isEmpty() || tgx101SubShown != null) {
      seekHandler.removeCallbacks(tgx101SubTick);
      tgx101SubTimes.clear();
      tgx101SubTexts.clear();
      tgx101SubShown = null;
      if (tgx101CueSink != null) tgx101CueSink.runWithData(null);
    }
    this.alternativesOfOriginal = null;
    this.hasOriginalFailed = hasOriginalFailed;
    if (mediaItem != downloadedAlternativesItem) {
      this.downloadedAlternativesItem = null;
      this.downloadedAlternatives = null;
    }
    if (isDetached) {
      // TGx101: the player kept in the background belongs to the old item — closing the viewer (or another item)
      // while in the background has to release it now, attach() then builds the new one (if any) from the start
      if (player != null) {
        player.setVideoTextureView(null);
        Views.removeFromParent(targetView);
        org.thunderdog.challegram.Tgx101Diag.playerReleased(player);
        player.release();
        player = null;
      }
      detachedItem = mediaItem;
      savedPosition = 0;
      if (mediaItem == null) {
        setLongStreamingAlertHandler(false);
        setPlaying(false);
      }
      return;
    }
    if (mediaItem == null) {
      if (player != null) {
        releasePlayer();
      }
      setLongStreamingAlertHandler(false);
      setPlaying(false);
      return;
    }

    // String path;
    MediaSource source;
    boolean isHls = false;

    boolean forcePlay = false;

    switch (mediaItem.getType()) {
      case MediaItem.TYPE_VIDEO:
      case MediaItem.TYPE_GIF: {
        HlsVideo hlsVideo = mediaItem.getHslVideo();
        TdApi.File targetFile = mediaItem.getTargetFile();
        boolean allowsHls = allowsHls(hlsVideo);
        // TGx101 (user 2026-10-29 22:17 «в газете один кэш, в каналах другой — видео загружается заново»): the feed's
        // autoplay loads the whole file and stops when the post leaves the screen; the viewer then took a stream of
        // another quality — other files, loaded again. A file already partly here goes on from what is cached
        boolean partlyHere = targetFile != null && (targetFile.local.downloadedPrefixSize > 0 || targetFile.local.downloadedSize > 0);
        if (hlsVideo != null) org.thunderdog.challegram.Tgx101Diag.mark("video: file " + (targetFile != null ? targetFile.id + " " + (targetFile.local.downloadedSize >> 10) + " of " + (Math.max(targetFile.size, targetFile.expectedSize) >> 10) + " KB here" : "?") + " → " + (hlsVideo == null || TD.isFileLoaded(targetFile) || (targetFile != null && targetFile.local.isDownloadingActive) || partlyHere ? "the file" : "stream"));
        tgx101PlayingStream = false;
        boolean isOriginalLocal =
          TD.isFileLoaded(targetFile) || targetFile.local.isDownloadingActive || partlyHere || tgx101StreamFailed == mediaItem;
        HlsVideo replacement = allowsHls && isOriginalLocal &&
          (hasOriginalFailed || hasFailedInHardware(hlsVideo)) ?
          findReplacementOfOriginal(mediaItem, hlsVideo) : null;
        if (allowsHls && (!isOriginalLocal || replacement != null)) {
          HlsVideo playedHls = replacement != null ? replacement : hlsVideo;
          source = U.newMediaSource(mediaItem.tdlib().id(), playedHls);
          isHls = true;
          tgx101QualityItem = mediaItem;
          tgx101PlayingStream = true;
        } else {
          long durationMs = mediaItem.getVideoDuration(false, TimeUnit.MILLISECONDS);
          source = U.newMediaSource(mediaItem.tdlib().id(), targetFile, TdlibFilesManager.PRIORITY_STREAMING_VIDEO, TdlibDataSource.Flag.OPTIMIZE_CHUNKS, durationMs);
          alternativesOfOriginal = allowsHls ? hlsVideo : null;
          if (allowsHls && !mediaItem.tdlib().isConnectedOrUpdating()) {
            findDownloadedAlternatives(mediaItem, hlsVideo);
          }
        }
        forcePlay = mediaItem.getType() == MediaItem.TYPE_GIF;
        break;
      }
      case MediaItem.TYPE_GALLERY_VIDEO: {
        String path = mediaItem.getSourceGalleryFile().getFilePath();
        source = U.newMediaSource(new File(path));
        break;
      }
      default: {
        setVideo(null);
        return;
      }
    }

    isPlayingOriginal = !isHls;
    if (failedDecodersItem != mediaItem || hasFailedDecodersOfHls != isHls) {
      failedDecodersItem = mediaItem;
      hasFailedDecodersOfHls = isHls;
      decoderSelector.clear();
    }

    if (player == null) {
      this.player = U.newExoPlayer(
        context,
        U.getExtensionMode(preferAudioExtensions),
        getVideoExtensionMode(),
        decoderSelector
      );
      this.player.addListener(this);
      this.player.setVideoFrameMetadataListener((presentationTimeUs, releaseTimeNs, format, mediaFormat) -> tgx101RenderedUs = presentationTimeUs);
      tgx101ApplySubtitles();
      tgx101ApplyQuality();
      checkMuted();
      this.player.setVideoTextureView(renderView);
      if (chosenMimeType != null) {
        // HLS may have the video in other codecs, whose hardware decoders would come first
        this.player.setTrackSelectionParameters(
          this.player.getTrackSelectionParameters()
            .buildUpon()
            .setPreferredVideoMimeType(chosenMimeType)
            .build()
        );
      }

      // FIXME: Must not be just a timeout alert.
      //        It should be shown once a significant part of file is downloaded and
      //        estimated remaining download time (when can be determined) is over 2 seconds.
      //        Uncomment line below once implemented properly.
      // setLongStreamingAlertHandler(true);
      ExoPlayer listenedPlayer = this.player;
      this.player.addAnalyticsListener(new AnalyticsListener() {
        @Override
        public void onRenderedFirstFrame (@NonNull EventTime eventTime, @NonNull Object output, long renderTimeMs) {
          setLongStreamingAlertHandler(false);
          if (listenedPlayer == player) {
            hasRenderedFrame = true;
            showChosenDecoderFailure();
            checkSoftwareVideo(listenedPlayer);
          }
        }

        @Override
        public void onVideoDecoderInitialized (
          @NonNull EventTime eventTime,
          @NonNull String decoderName,
          long initializedTimestampMs,
          long initializationDurationMs
        ) {
          if (listenedPlayer == player) {
            videoDecoderName = decoderName;
          }
          HlsVideo hlsVideo = alternativesOfOriginal;
          if (hlsVideo == null) {
            checkSoftwareVideo(listenedPlayer);
            return;
          }
          if (VideoDecoders.areVideoDecodersQueried()) {
            replaceOriginalIfSoftware(listenedPlayer, hlsVideo, decoderName);
            checkSoftwareVideo(listenedPlayer);
          } else {
            awaitsDecoders = listenedPlayer == player;
            VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
              replaceOriginalIfSoftware(listenedPlayer, hlsVideo, decoderName);
              if (listenedPlayer == player) {
                awaitsDecoders = false;
              }
              checkSoftwareVideo(listenedPlayer);
            }));
          }
        }

        @Override
        public void onVideoInputFormatChanged (
          @NonNull EventTime eventTime,
          @NonNull Format format,
          @Nullable DecoderReuseEvaluation decoderReuseEvaluation
        ) {
          if (listenedPlayer == player) {
            videoFormat = VideoDecoderChoice.withVp9CodecsForSystem(format);
            checkSoftwareVideo(listenedPlayer);
          }
        }

        @Override
        public void onVideoCodecError (
          @NonNull EventTime eventTime,
          @NonNull Exception videoCodecError
        ) {
          if (listenedPlayer == player &&
            videoCodecError instanceof MediaCodecRenderer.DecoderInitializationException) {
            MediaCodecInfo decoder =
              ((MediaCodecRenderer.DecoderInitializationException) videoCodecError).codecInfo;
            if (decoder != null) {
              decoderSelector.addStartFailure(decoder, videoCodecError);
            }
          }
        }
      });

      this.player.setPlayWhenReady(isPlaying && !playNeeded);
      if (targetView.getParent() == null) {
        this.parentView.addView(targetView, addIndex);
      }
    }
    if (enableCropping) {
      croppedLayout.setCropState(mediaItem.getCropState());
    } else if (APPLY_CROP_EFFECTS) {
      CropState cropState = mediaItem.getCropState();
      applyEffects(player, cropState, false);
      this.appliedEffectsId = makeEffectsId(cropState);
    }
    this.originalSource = source;
    this.trimStartUs = this.trimEndUs = -1;
    if (mediaItem.needTrim()) {
      setTrim(mediaItem.getTrimStartUs(), mediaItem.getTrimEndUs());
    } else {
      setDataSource(source);
    }
    tgx101ReadyAfter = 0; // a new video: no wait left from the old one
    tgx101ResumeWaitStart = 0;
    UI.removePendingRunnable(tgx101ResumeCheck);
    if (seekToSavedPosition) {
      seekToSavedPosition = false;
      player.seekTo(savedPosition);
    } else {
      long resumePosition = Tgx101VideoResume.takeStart(mediaItem);
      if (resumePosition == 0) resumePosition = org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerResume() ? Tgx101VideoResume.get(mediaItem) : 0;
      if (resumePosition > 0) {
        org.thunderdog.challegram.Tgx101Diag.mark("player: resumed at " + resumePosition / 1000 + " s");
        player.seekTo(resumePosition);
        tgx101ReadyAfter = resumePosition; tgx101RenderedUs = -1; tgx101FirstRenderedMs = -1;
      }
    }
    if (forcePlay) {
      setPlaying(true);
    }
  }

  private final static int LONG_STREAMING_PRELOAD_DURATION = 5 * 1000;
  private CancellableRunnable longStreamingAlertRunnable;
  private AlertDialog pendingLsAlert;

  private void setLongStreamingAlertHandler (boolean state) {
    if (state) {
      if (longStreamingAlertRunnable == null) {
        longStreamingAlertRunnable = new CancellableRunnable() {
          @Override
          public void act () {
            if (UI.getContext(context).currentTdlib().isConnected()) { // we don't want to show this without internet connection
              showLongStreamingAlert();
            }
          }
        };

        UI.post(longStreamingAlertRunnable, LONG_STREAMING_PRELOAD_DURATION);
      }
    } else if (longStreamingAlertRunnable != null) {
      if (pendingLsAlert != null) {
        pendingLsAlert.dismiss();
      }

      longStreamingAlertRunnable.cancel();
      longStreamingAlertRunnable = null;
      pendingLsAlert = null;
    }
  }

  private void showLongStreamingAlert () {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.Warning));
    b.setMessage(Lang.getString(R.string.LongStreamingPreloadAlert));
    b.setPositiveButton(Lang.getString(R.string.LongStreamingPreloadAlertClose), (dialog, which) -> {
      pendingLsAlert = null;
      dialog.dismiss();
    });
    b.setOnCancelListener(dialog -> {
      pendingLsAlert = null;
    });
    pendingLsAlert = UI.getContext(context).showAlert(b);
  }

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static String makeEffectsId (@Nullable CropState cropState) {
    if (cropState == null) {
      return null;
    }
    List<String> ids = new ArrayList<>();
    if (CropEffectFactory.needCropRegionEffect(cropState)) {
      ids.add("crop_" +
        cropState.getLeft() + ":" +
        cropState.getTop() + ":" +
        cropState.getRight() + ":" +
        cropState.getBottom() + ":"
      );
    }
    if (CropEffectFactory.needScaleAndRotateEffect(cropState, 0)) {
      ids.add("scaleRotate_" + cropState.getRotateBy() + "_" + cropState.getFlags());
    }
    if (ids.isEmpty()) {
      return null;
    }
    return TextUtils.join(",", ids);
  }

  // FIXME[exoplayer]: There are at least two render bugs in media3 that might go away with future versions.
  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.LOLLIPOP)
  public static final boolean APPLY_CROP_EFFECTS = false; // Config.MODERN_VIDEO_TRANSCODING_ENABLED

  @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
  private static void applyEffects (@NonNull ExoPlayer player, @Nullable CropState cropState, boolean needEmpty) {
    List<Effect> effects = new ArrayList<>();
    if (cropState != null) {
      if (CropEffectFactory.needCropRegionEffect(cropState)) {
        effects.add(CropEffectFactory.createCropRegionEffect(cropState, true));
      }
      if (CropEffectFactory.needScaleAndRotateEffect(cropState, 0)) {
        effects.add(CropEffectFactory.createScaleAndRotateEffect(cropState, 0));
      }
    }
    if (needEmpty || !effects.isEmpty()) {
      player.setVideoEffects(effects);
    }
  }

  public void checkCrop () {
    if (currentItem != null) {
      CropState cropState = currentItem.getCropState();
      if (enableCropping) {
        croppedLayout.setCropState(cropState);
      } else if (APPLY_CROP_EFFECTS && !isDetached) {
        String newId = makeEffectsId(cropState);
        if (player != null && !StringUtils.equalsOrBothEmpty(this.appliedEffectsId, newId)) {
          applyEffects(player, cropState, true);
          player.prepare();
          this.appliedEffectsId = newId;
          requestLayout();
        }
      }
    }
  }

  public boolean checkTrim () {
    if (currentItem != null && !isDetached) {
      if (currentItem.needTrim()) {
        return setTrim(currentItem.getTrimStartUs(), currentItem.getTrimEndUs());
      } else {
        return setTrim(-1, -1);
      }
    }
    return false;
  }

  private MediaSource originalSource;
  private long trimStartUs = -1, trimEndUs = -1;
  private MediaSource mediaSource;
  private boolean needPrepareOnSurface;

  public boolean setTrim (long trimStartUs, long trimEndUs) {
    if (this.trimStartUs != trimStartUs || this.trimEndUs != trimEndUs) {
      this.trimStartUs = trimStartUs;
      this.trimEndUs = trimEndUs;
      if (trimStartUs != -1 && trimEndUs != -1) {
        setDataSource(new ClippingMediaSource(originalSource, trimStartUs, trimEndUs));
      } else {
        setDataSource(originalSource);
      }
      return true;
    }
    return false;
  }

  private void setDataSource (MediaSource mediaSource) {
    if (player != null && this.mediaSource != mediaSource) {
      this.mediaSource = mediaSource;
      player.setMediaSource(mediaSource);
      player.setRepeatMode(isLooping ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
      prepareWithSurface();
    }
  }

  private void prepareWithSurface () {
    if (renderView.isAvailable()) {
      player.prepare();
    } else {
      needPrepareOnSurface = true;
    }
  }

  @Override
  public void onSurfaceSizeChanged (int width, int height) {
    if (needPrepareOnSurface && player != null && width > 0 && height > 0) {
      needPrepareOnSurface = false;
      player.prepare();
    }
  }

  @Override
  public void onVideoSizeChanged (@NonNull VideoSize videoSize) {
    if (player == null || currentItem == null || videoSize.width == 0 || videoSize.height == 0)
      return;
    tgx101Rotation = videoSize.unappliedRotationDegrees;
    org.thunderdog.challegram.Tgx101Diag.mark("player: video " + videoSize.width + "x" + videoSize.height + (videoSize.unappliedRotationDegrees != 0 ? " rot " + videoSize.unappliedRotationDegrees : "") + ", " + Math.max(0, player.getDuration()) / 1000 + " s");
    if (enableCropping) {
      croppedLayout.setSourceDimensions(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees);
    }
    if (currentItem.setDimensions(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)) {
      requestLayout();
    }
  }

  private void reset () {
    setPlaying(false);
    if (player != null) {
      player.seekTo(0);
    }
    updateTimes();
    // asdf
  }

  private boolean destroyed;

  public void destroy () {
    destroyed = true;
    org.thunderdog.challegram.player.Tgx101Cast.detach(tgx101CastSource);
    setVideo(null);
    // TGx101: the viewer closed — other players get the sound back
    org.thunderdog.challegram.player.ExternalAudioFocus.instance().setActive(org.thunderdog.challegram.player.ExternalAudioFocus.REASON_VIDEO, false);
  }

  // instance state

  private boolean isDetached;
  private MediaItem detachedItem;
  private boolean hasDetachedOriginalFailed;
  private long savedPosition;
  private boolean seekToSavedPosition;

  public void attach () {
    if (isDetached) {
      isDetached = false;
      if (player != null && currentItem != null && detachedItem == null) {
        // TGx101: the player was kept while the app was in the background — its last frame is still on the screen
        org.thunderdog.challegram.Tgx101Diag.mark("player: back from the background, kept at " + player.getCurrentPosition() / 1000 + " s");
        return;
      }
      seekToSavedPosition = detachedItem != null && savedPosition > 0; // 0 = nothing saved: the resume position applies
      setVideo(detachedItem, hasDetachedOriginalFailed);
      detachedItem = null;
    }
  }

  public void detach () {
    if (!isDetached && player != null && currentItem != null) {
      // (user 2026-12-10): leaving the app with a video open — «Досмотреть» knows it already
      Tgx101VideoResume.rememberFrame(currentItem, tgx101BirdFrame());
      Tgx101VideoResume.save(currentItem, player.getCurrentPosition(), player.getDuration());
    }
    if (org.thunderdog.challegram.player.Tgx101Cast.isCasting(tgx101CastSource)) {
      // TGx101: the video plays on the TV — leaving the app (or turning the screen off) doesn't pause it there
      org.thunderdog.challegram.Tgx101Diag.mark("player: to the background while casting — keeps playing");
      return;
    }
    if (!isDetached && isPlaying && player != null && currentItem != null && !currentItem.isGifType() && !isMuted && !tgx101Silenced
      && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerBackground()) {
      // TGx101 (user 2026-11-27 22:16): «Play in the background» — the sound goes on; back in the app the picture is there
      isDetached = true;
      org.thunderdog.challegram.Tgx101Diag.mark("player: to the background — keeps playing (setting)");
      return;
    }
    if (!isDetached) {
      // TGx101: the app goes to the background — the video only pauses and the player is kept. Rebuilding it on the
      // way back showed a black frame until the first picture came (the video «blinked» after returning).
      if (player != null) {
        player.setPlayWhenReady(false);
      }
      setPlaying(false);
      isDetached = true;
    }
  }

  /**
   * (user video 2026-12-13 15:29 «всё равно мигает обложка вначале»): a video resumed in the middle was «ready» with the
   * key frame before the resume point on the screen — for ~0.3 s another picture (a face) came between the feed's frame and
   * the resumed one. The viewer keeps the feed's frame until the player has really moved past the point (or 700 ms)
   */
  private long tgx101ReadyAfter;
  private final Runnable tgx101ResumeCheck = this::tgx101WaitForResumeFrame;
  private long tgx101ResumeWaitStart;
  private volatile long tgx101RenderedUs = -1;
  private long tgx101FirstRenderedMs = -1;

  private void tgx101WaitForResumeFrame () {
    UI.removePendingRunnable(tgx101ResumeCheck);
    if (player == null || callback == null || tgx101ReadyAfter <= 0) {
      tgx101ReadyAfter = 0;
      return;
    }
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101ResumeWaitStart == 0) tgx101ResumeWaitStart = now;
    // (user video 2026-12-14 11:14): the position ran past the point while the screen still showed the key frame before it
    // (a news anchor from the scene before) for ~0.4 s — wait for a frame on the screen that is at the point itself
    long renderedMs = tgx101RenderedUs / 1000;
    if (tgx101FirstRenderedMs < 0 && tgx101RenderedUs >= 0) tgx101FirstRenderedMs = renderedMs;
    boolean past = player.getCurrentPosition() >= tgx101ReadyAfter + 60 && renderedMs >= tgx101ReadyAfter - 40;
    if (past || now - tgx101ResumeWaitStart >= 1200 || player.getPlaybackState() != Player.STATE_READY) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: ready at the resume point " + (past ? "" : "(waited out) ") + "after " + (now - tgx101ResumeWaitStart) + " ms — on screen " + renderedMs + " ms, the first drawn " + tgx101FirstRenderedMs + " ms, the point " + tgx101ReadyAfter + " ms");
      tgx101FirstRenderedMs = -1;
      tgx101ReadyAfter = 0;
      tgx101ResumeWaitStart = 0;
      if (player.getPlaybackState() == Player.STATE_READY) callback.onPlayReady();
      return;
    }
    UI.post(tgx101ResumeCheck, 16);
  }

  // ExoPlayer listener

  @Override
  public void onPlaybackStateChanged (@Player.State int playbackState) {
    org.thunderdog.challegram.Tgx101Diag.mark("player: state " + (playbackState == Player.STATE_IDLE ? "idle" : playbackState == Player.STATE_BUFFERING ? "buffering" : playbackState == Player.STATE_READY ? "ready" : playbackState == Player.STATE_ENDED ? "ended" : Integer.toString(playbackState)) + (player != null ? " at " + player.getCurrentPosition() / 1000 + "/" + Math.max(0, player.getDuration()) / 1000 + " s" : ""));
    if (callback != null) {
      if (playbackState == Player.STATE_READY) {
        if (tgx101ReadyAfter > 0) {
          tgx101WaitForResumeFrame();
        } else {
          callback.onPlayReady();
        }
      }

      callback.onBufferingStateChanged(playbackState == Player.STATE_BUFFERING);
    }

    if (playbackState == Player.STATE_ENDED) {
      if (isLooping && player != null) {
        player.seekTo(0);
      } else {
        reset();
      }
    }
  }

  private boolean hasRetriedAudio, hasRetriedVideo;
  private boolean preferAudioExtensions = Config.PREFER_AUDIO_EXTENSIONS;
  private boolean preferVideoExtensions = Config.PREFER_VIDEO_EXTENSIONS;

  private boolean switchExtensions (PlaybackException error) {
    if (player == null || !U.isRenderError(error)) {
      return false;
    }
    int rendererIndex = ((ExoPlaybackException) error).rendererIndex;
    if (player.getRendererType(rendererIndex) == C.TRACK_TYPE_VIDEO) {
      if (hasRetriedVideo) {
        return false;
      }
      hasRetriedVideo = true;
      // E.g. a decoder taken by another app doesn't say that the next one is better
      if (isVideoDecoderError(error)) {
        preferVideoExtensions = !preferVideoExtensions;
      }
    } else {
      if (hasRetriedAudio) {
        return false;
      }
      hasRetriedAudio = true;
      preferAudioExtensions = !preferAudioExtensions;
    }
    return true;
  }

  private static boolean isVideoDecoderError (PlaybackException error) {
    if (!U.isRenderError(error)) {
      return false;
    }
    Format format = ((ExoPlaybackException) error).rendererFormat;
    return format != null && MimeTypes.isVideo(format.sampleMimeType) &&
      error.errorCode >= PlaybackException.ERROR_CODE_DECODER_INIT_FAILED &&
      error.errorCode <= PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED;
  }

  private boolean needsConnection () {
    MediaItem mediaItem = currentItem;
    HlsVideo hlsVideo = mediaItem != null ? mediaItem.getHslVideo() : null;
    return isPlayingOriginal && allowsHls(hlsVideo) &&
      !mediaItem.tdlib().isConnectedOrUpdating() && canReplaceOriginal(hlsVideo, true);
  }

  private boolean playByNextDecoder (PlaybackException error) {
    // ExoPlayer falls back only from decoders that fail to start
    MediaCodecInfo decoder = getFailedDecoder(error);
    if (player == null || decoder == null || !decoderSelector.leaveOut(decoder, error)) {
      return false;
    }
    Log.w(Log.TAG_VIDEO, "Video decoder %s failed, playing by the next one", error, decoder.name);
    resetVideoDecoder();
    player.prepare();
    return true;
  }

  private static @Nullable MediaCodecInfo getFailedDecoder (PlaybackException error) {
    return error.getCause() instanceof MediaCodecDecoderException ?
      ((MediaCodecDecoderException) error.getCause()).codecInfo : null;
  }

  @Override
  public void onPlayerError (@NonNull PlaybackException error) {
    org.thunderdog.challegram.Tgx101Diag.mark("player: error " + error.getErrorCodeName() + " (" + error.errorCode + ")" + (error.getCause() != null ? " cause " + error.getCause().getClass().getSimpleName() : "") + ", extensions " + preferVideoExtensions);
    if (tgx101PlayingStream && !U.isRenderError(error) && currentItem != null && tgx101StreamFailed != currentItem) {
      // (group 2026-11-05 15:45, a user's «Source error»): a stream of parts that can't be read is no reason to give up on the video, its plain file plays
      org.thunderdog.challegram.Tgx101Diag.mark("player: the stream failed, the plain file instead");
      tgx101StreamFailed = currentItem;
      boolean isPlaying = this.isPlaying;
      MediaItem currentItem = this.currentItem;
      setVideo(null);
      setVideo(currentItem);
      setPlaying(isPlaying);
      return;
    }
    if (chosenDecoder != null && player != null && currentItem != null &&
      isVideoDecoderError(error)) {
      Log.w(Log.TAG_VIDEO, "Chosen video decoder %s failed", error, chosenDecoder.name);
      VideoDecoderOption failed = chosenDecoder;
      Format format = VideoDecoderChoice.withVp9CodecsForSystem(
        ((ExoPlaybackException) error).rendererFormat
      );
      MediaCodecInfo decoder = getFailedDecoder(error);
      if (decoder != null) {
        decoderSelector.leaveOut(decoder, error);
      } else if (failed.isExtension) {
        decoderSelector.addDecodingFailure(failed.name, error);
      }
      setChosenDecoder(null);
      restartVideo();
      chosenDecoderFailure = new VideoFailure(
        VideoFailureReason.CHOSEN_FAILED,
        format,
        failed.name,
        failed,
        Collections.emptyList(),
        null,
        error
      );
      return;
    }
    if (alternativesOfOriginal != null && isVideoDecoderError(error) &&
      replaceFailedOriginal(error)) {
      return;
    }
    if (isVideoDecoderError(error) && playByNextDecoder(error)) {
      return;
    }
    if (switchExtensions(error)) {
      Log.w(
        Log.TAG_VIDEO,
        "Unable to play video, but trying to retry, preferExtensions audio:%b video:%b",
        error,
        preferAudioExtensions,
        preferVideoExtensions
      );
      restartVideo();
    } else {
      Log.e(Log.TAG_VIDEO, "Unable to play video", error);
      Failure failure = new Failure(
        error,
        currentItem,
        isVideoDecoderError(error) && needsConnection()
      );
      stopAtFailure(failure);
      showFailure(failure);
    }
  }

  private void stopAtFailure (Failure failure) {
    setVideo(null);
    this.failure = failure;
    if (callback != null) {
      callback.onPlayError();
    }
  }

  private void showFailure (Failure failure) {
    if (VideoDecoders.areVideoDecodersQueried()) {
      errorHandler.onError(failure.error, failure.item, failure.needsConnection);
    } else if (!failure.isAwaited) {
      failure.isAwaited = true;
      VideoDecoders.whenVideoDecodersQueried(() -> UI.post(() -> {
        failure.isAwaited = false;
        if (this.failure == failure) {
          errorHandler.onError(failure.error, failure.item, failure.needsConnection);
        }
      }));
    }
  }

  public interface Callback {
    void onPlayReady ();
    void onPlayPause (boolean isPlaying);
    void onPlayProgress (long totalDuration, long now);
    default void onBufferingStateChanged (boolean isBuffering) {}
    default void onPlayError() {}
    default boolean onSoftwareVideo (SoftwareVideo softwareVideo) {
      return false;
    }
    default boolean onVideoFailure (VideoFailure failure) {
      return false;
    }
  }

  private Callback callback;

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  private static final int SEEK_UPDATE_MS = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? 24 : 42;
  private long lastPosition;

  private void updateTimes () {
    if (!isPlaying) tgx101SubKick(); // after a seek
    if (callback != null && player != null && player.getDuration() != C.TIME_UNSET) {
      lastPosition = player.getCurrentPosition();
      callback.onPlayProgress(player.getDuration(), lastPosition);
    }
    if (player != null) {
      showChosenDecoderFailure();
      checkVideoFrames();
    }
    if (isPlaying && !playNeeded && !noProgressUpdates) {
      seekHandler.sendMessageDelayed(Message.obtain(seekHandler, 0, this), SEEK_UPDATE_MS);
    }
  }

  private boolean isPlaying;

  @Override
  public void run () {

  }

  private void setPlaying (boolean isPlaying) {
    if (!isPlaying) {
      playNeeded = false;
    }
    if (this.isPlaying != isPlaying) {
      this.isPlaying = isPlaying;
      tgx101SubKick();
      if (isPlaying) {
        org.thunderdog.challegram.player.Tgx101Cast.onViewerPlays(tgx101CastSource); // the next video in the viewer goes to the TV too
        updateTimes();
      } else {
        seekHandler.removeMessages(0);
      }
      if (player != null) {
        player.setPlayWhenReady(isPlaying);
      }
      if (callback != null) {
        callback.onPlayPause(isPlaying);
      }
      UI.getContext(context).setScreenFlagEnabled(BaseActivity.SCREEN_FLAG_PLAYING_REGULAR_VIDEO, isPlaying);
      // TGx101: other players (Spotify, YouTube Music…) pause while a video with sound plays, and continue after
      boolean withSound = isPlaying && currentItem != null && !currentItem.isGifType() && !isMuted;
      org.thunderdog.challegram.player.ExternalAudioFocus.instance().setActive(org.thunderdog.challegram.player.ExternalAudioFocus.REASON_VIDEO, withSound);
    }
  }

  public void requestLayout () {
    if (targetView != null) {
      targetView.requestLayout();
    }
  }

  public boolean isPlaying () {
    return isPlaying;
  }

  private boolean hasFailed () {
    return !isPlaying && currentItem == null && failure != null;
  }

  public boolean showFailureAgain () {
    if (!hasFailed()) {
      return false;
    }
    showFailure(failure);
    return true;
  }

  public void playPause () {
    // Nothing plays after a failure
    if (!hasFailed()) {
      setPlaying(!isPlaying);
    }
  }

  private boolean isMuted;
  private boolean tgx101Silenced;

  /** TGx101 (user 2026-11-27 22:19, 2026-11-28 «кнопка без звука справа вверху»): the video window's own «no sound» */
  public void tgx101SetSilenced (boolean silenced) {
    if (this.tgx101Silenced != silenced) {
      this.tgx101Silenced = silenced;
      checkMuted();
    }
  }

  public void setMuted (boolean isMuted) {
    if (this.isMuted != isMuted) {
      this.isMuted = isMuted;
      checkMuted();
    }
  }

  @Override
  public void onCurrentCallChanged (Tdlib tdlib, @Nullable final TdApi.Call call) {
    setForcelyMuted(call != null);
  }

  private boolean forcelyMuted;

  private void setForcelyMuted (boolean muted) {
    if (this.forcelyMuted != muted) {
      this.forcelyMuted = muted;
      checkMuted();
    }
  }

  // TGx101 (user 2026-11-20 «chromecast… как и меню видеоплеера»): while the TV plays the video, this player goes on
  // silently and the TV follows it — pause, seek bar, the next video

  private boolean tgx101CastMuted;

  public final org.thunderdog.challegram.player.Tgx101Cast.Source tgx101CastSource = new org.thunderdog.challegram.player.Tgx101Cast.Source() {
    @Override
    public @Nullable org.thunderdog.challegram.player.Tgx101Cast.Item castItem () {
      MediaItem item = currentItem;
      if (item == null || player == null || isDetached || !item.isVideo() || item.isSecret() || item.getTargetFile() == null) return null;
      String mime = null, name = null;
      long durationMs = 0;
      TdApi.File cover = null;
      TdApi.Video video = item.getSourceVideo();
      if (video != null) {
        mime = video.mimeType;
        name = video.fileName;
        durationMs = video.duration * 1000L;
        cover = video.thumbnail != null ? video.thumbnail.file : null;
      } else if (item.getSourceAnimation() != null) {
        TdApi.Animation animation = item.getSourceAnimation();
        mime = animation.mimeType;
        name = animation.fileName;
        durationMs = animation.duration * 1000L;
      } else if (item.getSourceDocument() != null) {
        mime = item.getSourceDocument().mimeType;
        name = item.getSourceDocument().fileName;
      }
      if (StringUtils.isEmpty(mime) || !mime.startsWith("video/")) mime = "video/mp4";
      TdApi.FormattedText caption = item.getCaption();
      String title = caption != null && !StringUtils.isEmpty(caption.text) ? caption.text : name;
      if (title != null && title.length() > 120) title = title.substring(0, 120) + "…";
      if (durationMs <= 0 && player.getDuration() != C.TIME_UNSET) durationMs = player.getDuration();
      return new org.thunderdog.challegram.player.Tgx101Cast.Item(item.tdlib(), item.getTargetFile(), mime, true, title, null, durationMs, cover);
    }

    @Override
    public boolean castIsPlaying () {
      return isPlaying;
    }

    @Override
    public long castPosition () {
      return player != null ? Math.max(0, player.getCurrentPosition()) : 0;
    }

    @Override
    public void castSeekLocal (long positionMs) {
      if (player != null) {
        player.seekTo(positionMs);
        updateTimes();
      }
    }

    @Override
    public void castSetPlaying (boolean playing) {
      setPlaying(playing);
    }

    @Override
    public void castSetMuted (boolean muted) {
      if (tgx101CastMuted != muted) {
        tgx101CastMuted = muted;
        checkMuted();
      }
    }

    @Override
    public boolean castFollowsViewer () {
      return true;
    }
  };

  private void checkMuted () {
    boolean muted = isMuted || forcelyMuted || tgx101CastMuted || tgx101Silenced
      || UI.getContext(context).getRecordAudioVideoController().tgx101VoiceGoesOn(); // TGx101: nothing of the video gets into the voice
    if (player != null) {
      player.setVolume(muted ? 0f : 1f);
    }
  }

  private boolean playNeeded;

  public void pauseIfPlaying () {
    playNeeded = isPlaying && player != null;
    if (playNeeded) {
      player.setPlayWhenReady(false);
    }
  }

  /** TGx101: playback speed (1 = normal); the long-press 2× and the player settings */
  public void setPlaybackSpeed (float speed) {
    org.thunderdog.challegram.Tgx101Diag.mark("player: speed " + speed + "×");
    if (player != null) {
      player.setPlaybackSpeed(speed);
    }
  }

  /** frames a second on the screen, the speed counted in; 0 while nothing plays or the file doesn't tell, NaN while it loads */
  float tgx101ShownFrameRate () {
    if (player == null || !isPlaying) return 0f;
    if (!player.isPlaying()) return Float.NaN;
    androidx.media3.common.Format format = player.getVideoFormat();
    if (format == null) return Float.NaN;
    return (format.frameRate > 0f ? format.frameRate : tgx101CountedFrameRate()) * getPlaybackSpeed();
  }

  // a stream's playlist doesn't tell the rate (2026-12-29): the frames that came between two looks tell it
  private long tgx101CountedAt, tgx101CountedPosition;
  private int tgx101CountedFrames;
  private @Nullable Object tgx101CountedOf;

  /** frames a second of the video itself; NaN until there are two looks 2–4 s apart with no jump between them */
  private float tgx101CountedFrameRate () {
    androidx.media3.exoplayer.DecoderCounters counters = player.getVideoDecoderCounters();
    if (counters == null) return Float.NaN;
    counters.ensureUpdated();
    final long now = android.os.SystemClock.elapsedRealtime(), position = player.getCurrentPosition();
    final int frames = counters.renderedOutputBufferCount + counters.droppedBufferCount;
    final long passed = now - tgx101CountedAt, played = position - tgx101CountedPosition;
    final boolean steady = tgx101CountedOf == counters && passed >= 2000 && passed <= 4000 && Math.abs(played - passed * getPlaybackSpeed()) < played * .1f;
    final float rate = steady ? (frames - tgx101CountedFrames) * 1000f / played : Float.NaN;
    tgx101CountedOf = counters;
    tgx101CountedAt = now;
    tgx101CountedPosition = position;
    tgx101CountedFrames = frames;
    return rate;
  }

  public float getPlaybackSpeed () {
    return player != null ? player.getPlaybackParameters().speed : 1f;
  }

  public void setSeekProgress (float progress) {
    if (player != null) {
      player.seekTo((long) ((double) player.getDuration() * (double) progress));
      // player.setPlayWhenReady(false);
      updateTimes();
    }
  }

  public void resumeIfNeeded (float progress) {
    if (player != null) {
      player.seekTo((long) ((double) player.getDuration() * (double) progress));
      if (playNeeded) {
        playNeeded = false;
        player.setPlayWhenReady(true);
      }
      updateTimes();
    }
  }
}
