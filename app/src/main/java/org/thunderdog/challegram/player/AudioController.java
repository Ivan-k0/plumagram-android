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
 * File created on 13/01/2018
 */
package org.thunderdog.challegram.player;

import android.content.Intent;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.media3.common.C;
import androidx.media3.common.IllegalSeekPositionException;
import androidx.media3.common.Metadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.Timeline;
import androidx.media3.common.TrackGroup;
import androidx.media3.common.Tracks;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ShuffleOrder;
import androidx.media3.extractor.metadata.id3.ApicFrame;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Media;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGAudio;
import org.thunderdog.challegram.service.AudioService;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.MathUtils;
import tgx.td.Td;

public class AudioController extends BasePlaybackController implements TGAudio.PlayListener, TGPlayerController.TrackListChangeListener, FactorAnimator.Target {
  private final TdlibManager context;

  public AudioController (TdlibManager context, TGPlayerController controller) {
    this.context = context;
    controller.addTrackChangeListener(this);
    controller.addTrackListChangeListener(this, false);
  }

  // Common entry point.
  // At this step, we decide whether we want to use DynamicConcatenatingMediaSource or not

  private static final int PLAYBACK_MODE_UNSET = 0;
  private static final int PLAYBACK_MODE_LEGACY = 1;
  private static final int PLAYBACK_MODE_EXOPLAYER_LIST = 3;

  private int determineBestPlaybackMode (boolean voiceMessages) {
    int maxSupportedMode;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      maxSupportedMode = PLAYBACK_MODE_EXOPLAYER_LIST;
    } else {
      maxSupportedMode = PLAYBACK_MODE_LEGACY;
    }
    int preferredMode = Settings.instance().getPreferredAudioPlaybackMode();
    if (preferredMode > PLAYBACK_MODE_UNSET && preferredMode <= maxSupportedMode) {
      return preferredMode;
    }
    return maxSupportedMode;
  }

  private int playbackMode;
  private int playFlags;
  private TGAudio legacyAudio;
  @Nullable
  private ExoPlayer exoPlayer;
  // private ConcatenatingMediaSource mediaList;
  private ArrayList<TdApi.Message> playList;
  private boolean isPlaying;
  private int playIndex = -1;

  private float volume = 1.0f;
  private boolean reduceVolume;
  private FactorAnimator volumeAnimator;

  private static final float VOLUME_REDUCED = .035f;

  public void setReduceVolume (boolean reduceVolume) {
    if (this.reduceVolume != reduceVolume) {
      this.reduceVolume = reduceVolume;
      if (volumeAnimator == null) {
        volumeAnimator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 300l, this.volume);
      }
      final float toFactor = reduceVolume ? VOLUME_REDUCED : 1f;
      boolean animated = playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null && isPlaying;
      if (animated) {
        volumeAnimator.animateTo(toFactor);
      } else {
        volumeAnimator.forceFactor(toFactor);
        setVolume(toFactor);
      }
    }
  }

  private void setVolume (float volume) {
    if (this.volume != volume) {
      this.volume = volume;
      if (exoPlayer != null) {
        exoPlayer.setVolume(tgx101CastMuted ? 0f : volume);
      }
    }
  }

  // TGx101 (user 2026-11-20 «chromecast»): while the TV plays the song, this player goes on silently and the TV follows it

  private boolean tgx101CastMuted;

  public final Tgx101Cast.Source tgx101CastSource = new Tgx101Cast.Source() {
    @Override
    public @Nullable Tgx101Cast.Item castItem () {
      if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null) return null;
      return Tgx101Cast.itemFor(tdlib, tgx101MessageAt(exoPlayer.getCurrentWindowIndex()));
    }

    @Override
    public boolean castIsPlaying () {
      return exoPlayer != null && exoPlayer.getPlayWhenReady();
    }

    @Override
    public long castPosition () {
      return exoPlayer != null ? Math.max(0, exoPlayer.getCurrentPosition()) : 0;
    }

    @Override
    public void castSeekLocal (long positionMs) {
      if (exoPlayer != null) exoPlayer.seekTo(positionMs);
    }

    @Override
    public void castSetPlaying (boolean playing) {
      if (castIsPlaying() != playing && context.player().getCurrentTrack() != null) {
        context.player().playPauseCurrent(playing);
      }
    }

    @Override
    public void castSetMuted (boolean muted) {
      if (tgx101CastMuted != muted) {
        tgx101CastMuted = muted;
        if (exoPlayer != null) exoPlayer.setVolume(muted ? 0f : volume);
      }
    }
  };

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case 0:
        setVolume(factor);
        break;
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  private boolean inReverseMode () {
    return (playFlags & TGPlayerController.PLAYLIST_FLAG_REVERSE) != 0;
  }

  /*private boolean inShuffleMode () {
    return (playFlags & TGPlayerController.PLAY_FLAG_SHUFFLE) != 0;
  }*/

  private CancellationSignal serviceLaunchCancellationSignal;

  private void setPlaybackMode (int mode, boolean needForeground) {
    if (this.playbackMode != mode) {
      this.playbackMode = mode;
      if (serviceLaunchCancellationSignal != null) {
        serviceLaunchCancellationSignal.cancel();
        serviceLaunchCancellationSignal = null;
      }
      if (mode == PLAYBACK_MODE_EXOPLAYER_LIST) {
        serviceLaunchCancellationSignal = new CancellationSignal();
        UI.startService(new Intent(AppContext.get(), AudioService.class), needForeground, false, serviceLaunchCancellationSignal);
      }
    }
  }

  @Override
  protected boolean isSupported (TdApi.Message message) {
    //noinspection SwitchIntDef
    switch (message.content.getConstructor()) {
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  protected boolean isPlayingSomething () {
    return playIndex != -1 && playIndex >= 0 && playIndex < playList.size();
  }

  protected boolean isPlayingVoice () {
    return isPlayingSomething() && Td.isVoiceNote(playList.get(playIndex).content);
  }

  @Override
  protected void finishPlayback (Tdlib tdlib, TdApi.Message message, boolean byUserRequest) {
    switch (playbackMode) {
      case PLAYBACK_MODE_LEGACY: {
        Media.instance().stopAudio();
        break;
      }
      case PLAYBACK_MODE_EXOPLAYER_LIST: {
        if (playList != null) {
          playList.clear();
          playIndex = -1;
        }
        if (exoPlayer != null) {
          if (isPlaying) {
            final ExoPlayer finishingExoPlayer = exoPlayer;
            finishingExoPlayer.removeListener(this);
            final AtomicBoolean exoPlayerReleased = new AtomicBoolean(false);
            final Runnable act = () -> {
              if (!exoPlayerReleased.getAndSet(true)) {
                org.thunderdog.challegram.Tgx101Diag.playerReleased(finishingExoPlayer);
                finishingExoPlayer.release();
              }
            };
            finishingExoPlayer.addListener(new Player.Listener() {
              private boolean isReleased;
              private void releaseExoPlayer () {
                if (!isReleased) {
                  isReleased = true;
                  UI.post(act, 250);
                }
              }

              @Override
              public void onPlayerError (@NonNull PlaybackException error) {
                releaseExoPlayer();
              }

              @Override
              public void onPlaybackStateChanged (int playbackState) {
                if (!isReleased && (playbackState == Player.STATE_IDLE || !finishingExoPlayer.getPlayWhenReady())) {
                  releaseExoPlayer();
                }
              }

              @Override
              public void onPlayWhenReadyChanged (boolean playWhenReady, int reason) {
                if (!isReleased && (!playWhenReady && finishingExoPlayer.getPlaybackState() == Player.STATE_IDLE)) {
                  releaseExoPlayer();
                }
              }
            });
            finishingExoPlayer.setPlayWhenReady(false);
            UI.post(act, 1000);
          } else {
            org.thunderdog.challegram.Tgx101Diag.playerReleased(exoPlayer);
            exoPlayer.release();
          }
          exoPlayer = null;
        }
        // TODO setEarpieceMode(Settings.EARPIECE_MODE_NEVER);
        break;
      }
    }
    setPlaybackMode(PLAYBACK_MODE_UNSET, false);
  }

  @Override
  protected void playPause (boolean isPlaying) {
    switch (playbackMode) {
      case PLAYBACK_MODE_LEGACY: {
        if (isPlaying) {
          Media.instance().playAudio(legacyAudio);
        } else {
          Media.instance().pauseAudio(legacyAudio);
        }
        break;
      }
      case PLAYBACK_MODE_EXOPLAYER_LIST: {
        if (exoPlayer != null) {
          exoPlayer.setPlayWhenReady(this.isPlaying = isPlaying);
        }
        break;
      }
    }
  }

  @Override
  protected void startPlayback (Tdlib tdlib, TdApi.Message message, boolean byUserRequest, boolean hadObject, Tdlib previousTdlib, int previousFileId) {
    if (playbackMode == PLAYBACK_MODE_UNSET) {
      setPlaybackMode(determineBestPlaybackMode(Td.isVoiceNote(message.content)), Td.isAudio(message.content));
    }
    Log.i(Log.TAG_PLAYER, "startPlayback mode:%d byUserRequest:%b, hadObject:%b, previousFileId:%d", playbackMode, byUserRequest, hadObject, previousFileId);
    switch (playbackMode) {
      case PLAYBACK_MODE_LEGACY: {
        if (Td.isVoiceNote(message.content)) {
          legacyAudio = new TGAudio(tdlib, message, ((TdApi.MessageVoiceNote) message.content).voiceNote);
        } else {
          legacyAudio = new TGAudio(tdlib, message, ((TdApi.MessageAudio) message.content).audio);
        }
        legacyAudio.setPlayListener(this);
        Media.instance().playAudio(legacyAudio);
        break;
      }
      case PLAYBACK_MODE_EXOPLAYER_LIST: {
        if (!byUserRequest && hadObject) {
          return;
        }
        this.isPlaying = true;
        break;
      }
    }
  }

  @Override
  protected void displayPlaybackError (PlaybackException e) {
    UI.showToast(U.isUnsupportedFormat(e) ? R.string.AudioPlaybackUnsupported : R.string.AudioPlaybackError, Toast.LENGTH_SHORT);
  }

  // Legacy entry point.

  @Override
  public void onPlayChanged (TGAudio audio, int fileId, boolean isPlaying) { }

  @Override
  public void onPlayProgress (TGAudio audio, int fileId, float progress) {
    if (tdlib != null && audio.tdlib() == tdlib && object != null && TD.getFileId(object) == fileId) {
      context.player().setPlayProgress(tdlib, object.chatId, object.id, fileId, progress, -1, -1, false);
    }
  }

  // List entry point.
  // At this step, we keep information inside DynamicConcatenatingMediaSource, if needed

  // private int earpieceMode = Settings.EARPIECE_MODE_NEVER;

  @UiThread
  @Override
  public void onTrackListReset (Tdlib tdlib, @NonNull TdApi.Message currentTrack, int trackIndex, List<TdApi.Message> trackList, long playListChatId, int playFlags, int playState) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }

    this.playFlags = playFlags;
    boolean reverseMode = inReverseMode();

    Log.i(Log.TAG_PLAYER, "trackList reset id:%d, index:%d, totalSize:%d", currentTrack.id, trackIndex, trackList.size());

    if (this.playList == null) {
      this.playList = new ArrayList<>();
    } else {
      this.playList.clear();
    }
    this.playList.ensureCapacity(trackList.size());
    this.playList.addAll(trackList);
    this.playIndex = trackIndex;
    final int count = trackList.size();

    ArrayList<MediaSource> mediaSources = new ArrayList<>(count);
    if (reverseMode) {
      for (int i = count - 1; i >= 0; i--) {
        TdApi.Message track = trackList.get(i);
        MediaSource source = U.newAudioMediaSource(tdlib.id(), track);
        mediaSources.add(source);
      }
    } else {
      for (TdApi.Message track : trackList) {
        MediaSource source = U.newAudioMediaSource(tdlib.id(), track);
        mediaSources.add(source);
      }
    }

    if (exoPlayer != null) {
      exoPlayer.removeListener(this);
      org.thunderdog.challegram.Tgx101Diag.playerReleased(exoPlayer);
      exoPlayer.release();
      exoPlayer = null;
    }

    ExoPlayer exoPlayer = this.exoPlayer = U.newExoPlayer(AppContext.get(), true);
    exoPlayer.addListener(this);
    exoPlayer.setPauseAtEndOfMediaItems(tgx101StopAtEnd);
    setExoPlayerParameters();
    setExoPlayerSpeed();
    exoPlayer.setVolume(tgx101CastMuted ? 0f : volume);
    switch (TGPlayerController.getPlayRepeatFlag(playFlags)) {
      case TGPlayerController.PLAY_FLAG_REPEAT:
        exoPlayer.setRepeatMode(Player.REPEAT_MODE_ALL);
        break;
      case TGPlayerController.PLAY_FLAG_REPEAT_ONE:
        exoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
        break;
    }
    if ((playFlags & TGPlayerController.PLAY_FLAG_SHUFFLE) != 0) {
      exoPlayer.setShuffleModeEnabled(true);
    }

    exoPlayer.setMediaSources(mediaSources);
    exoPlayer.prepare();
    seekTo(exoPlayer, trackIndex, mediaSources.size(), reverseMode);
    tgx101Played.clear(); // a new queue
    tgx101NotePlayed(exoPlayer.getCurrentWindowIndex());
    long restorePosition = context.player().tgx101TakeRestorePosition();
    if (restorePosition > 0) {
      exoPlayer.seekTo(restorePosition); // the music back after a voice message
    }
    exoPlayer.setPlayWhenReady(isPlaying);
  }

  @Override
  public void onPlayerError (@NonNull PlaybackException e) {
    super.onPlayerError(e);
    if (playbackMode != PLAYBACK_MODE_UNSET) {
      context.player().playNextMessageInQueue();
    }
  }

  @Override
  public void onTrackListPositionChange (Tdlib tdlib, TdApi.Message newTrack, int newIndex, List<TdApi.Message> trackList, boolean byUserRequest, int playState) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null) {
      return;
    }
    if (playIndex == newIndex) {
      return;
    }

    Log.i(Log.TAG_PLAYER, "trackList position change id:%d, newIndex:%d, totalCount:%d, byUserRequest:%b", newTrack.id, newIndex, trackList.size(), byUserRequest);

    playIndex = newIndex;
    if (!ignoreNext) {
      seekTo(exoPlayer, newIndex, playList.size(), (playFlags & TGPlayerController.PLAYLIST_FLAG_REVERSE) != 0);
      exoPlayer.setPlayWhenReady(isPlaying);
    }
  }

  @UiThread
  @Override
  public void onTrackListClose (Tdlib tdlib, long playListChatId, long playListMaxMessageId, long playListMinMessageId, boolean newEndReached, boolean oldEndReached, List<TdApi.Message> removedMessages) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }

    clearApic();

    // Nothing to do?

  }

  @UiThread
  @Override
  public void onTrackListItemAdded (Tdlib tdlib, TdApi.Message newTrack, int position) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }
    playList.add(position, newTrack);
    if (position <= playIndex) {
      playIndex++;
    }
    MediaSource mediaSource = U.newAudioMediaSource(tdlib.id(), newTrack);
    int currentSize = exoPlayer.getMediaItemCount();
    int atIndex = inReverseMode() ? currentSize - position : position;
    exoPlayer.addMediaSource(atIndex, mediaSource);
  }

  @UiThread
  @Override
  public void onTrackListItemRemoved (Tdlib tdlib, TdApi.Message track, int position, boolean isCurrent) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null) {
      return;
    }

    final boolean reverse = inReverseMode();
    int nextPlayIndex = position;
    TdApi.Message nextMessage = null;
    if (isCurrent) {
      int nextIndex = exoPlayer.getNextWindowIndex();
      if (nextIndex == C.INDEX_UNSET) {
        nextMessage = null;
        nextPlayIndex = -1;
      } else if (reverse) {
        nextPlayIndex = playList.size() - nextIndex - 1;
      } else {
        nextPlayIndex = nextIndex;
      }
      if (nextPlayIndex != C.INDEX_UNSET) {
        nextMessage = playList.get(nextPlayIndex);
      }
    }
    playList.remove(position);
    if (position < nextPlayIndex) {
      nextPlayIndex--;
    }
    if (isCurrent) {
      playIndex = nextPlayIndex;
    } else if (position < playIndex) {
      playIndex--;
    }
    int currentSize = exoPlayer.getMediaItemCount();
    if (reverse) {
      exoPlayer.removeMediaItem(currentSize - position - 1);
    } else {
      exoPlayer.removeMediaItem(position);
    }

    if (isCurrent) {
      onNextSongReached(tdlib, nextMessage);
    }

    /*
    exoPlayer.seekToDefaultPosition(nextIndex);*/

    /*if (isCurrent && isPlaying) {
      exoPlayer.setPlayWhenReady(true);
    }*/
  }

  @UiThread
  @Override
  public void onTrackListItemChanged (
    Tdlib tdlib,
    TdApi.Message track,
    int position,
    boolean fileChanged
  ) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null || !fileChanged) {
      return;
    }
    boolean isCurrent = position == playIndex;
    if (isCurrent) {
      clearApic();
    }
    int index = inReverseMode() ? exoPlayer.getMediaItemCount() - position - 1 : position;
    // The new item takes the place of the old one also in the order of shuffle
    Timeline timeline = exoPlayer.getCurrentTimeline();
    int[] shuffledIndices = new int[timeline.getWindowCount()];
    int windowIndex = timeline.getFirstWindowIndex(true);
    for (int i = 0; i < shuffledIndices.length; i++) {
      shuffledIndices[i] = windowIndex;
      windowIndex = timeline.getNextWindowIndex(windowIndex, Player.REPEAT_MODE_OFF, true);
    }
    replacingItem = true;
    exoPlayer.addMediaSource(index + 1, U.newAudioMediaSource(tdlib.id(), track));
    if (isCurrent) {
      exoPlayer.seekToDefaultPosition(index + 1);
    }
    exoPlayer.removeMediaItem(index);
    long seed = SystemClock.uptimeMillis();
    exoPlayer.setShuffleOrder(new ShuffleOrder.DefaultShuffleOrder(shuffledIndices, seed));
    replacingItem = false;
  }

  private boolean replacingItem;

  private boolean ignoreNext;

  private void onNextSongReached (Tdlib tdlib, TdApi.Message message) {
    ignoreNext = true;
    context.player().playPauseMessageEventually(tdlib, message, true);
    ignoreNext = false;
  }

  @UiThread
  @Override
  public void onTrackListItemMoved (Tdlib tdlib, TdApi.Message track, int fromPosition, int toPosition) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }
    ArrayUtils.move(playList, fromPosition, toPosition);
    if (playIndex == fromPosition) {
      playIndex = toPosition;
    } else {
      if (fromPosition < playIndex) {
        playIndex--;
      }
      if (toPosition <= playIndex) {
        playIndex++;
      }
    }
    int currentSize = exoPlayer.getMediaItemCount();
    if (inReverseMode()) {
      exoPlayer.moveMediaItem(currentSize - fromPosition - 1, currentSize - toPosition - 1);
    } else {
      exoPlayer.moveMediaItem(fromPosition, toPosition);
    }
  }

  @UiThread
  @Override
  public void onTrackListItemRangeAdded (Tdlib tdlib, List<TdApi.Message> addedItems, boolean areNew) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }
    if (areNew) {
      playList.addAll(addedItems);
    } else {
      playList.addAll(0, addedItems);
    }

    ArrayList<MediaSource> newItems = new ArrayList<>(addedItems.size());
    int remaining = addedItems.size();
    boolean reverseOrder = (playFlags & TGPlayerController.PLAYLIST_FLAG_REVERSE) != 0;
    while (--remaining >= 0) {
      TdApi.Message addedTrack = addedItems.get(reverseOrder ? remaining : addedItems.size() - 1 - remaining);
      newItems.add(U.newAudioMediaSource(tdlib.id(), addedTrack));
    }

    boolean addOnBottom = reverseOrder != areNew;
    if (addOnBottom) {
      exoPlayer.addMediaSources(newItems);
    } else {
      exoPlayer.addMediaSources(0, newItems);
    }

    if (!areNew) {
      playIndex += addedItems.size();
    }
  }

  @Override
  public void onPlaybackSpeedChanged (int newSpeed) {
    setExoPlayerSpeed(newSpeed);
  }

  @Override
  public void onTrackListFlagsChanged (int playFlags) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null) {
      return;
    }

    boolean wasReverse = inReverseMode();
    boolean nowReverse = (playFlags & TGPlayerController.PLAYLIST_FLAG_REVERSE) != 0;

    if (wasReverse != nowReverse) {
      int totalCount = exoPlayer.getMediaItemCount();
      int currentIndex = reversePosition(playIndex, totalCount, wasReverse);
      for (int i = currentIndex - 1; i >= 0; i--) {
        exoPlayer.moveMediaItem(i, i + (currentIndex - i));
      }
      for (int i = currentIndex + 1; i < totalCount; i++) {
        exoPlayer.moveMediaItem(i, 0);
      }
    }

    int prevLoopMode = TGPlayerController.getPlayRepeatFlag(this.playFlags);
    int newLoopMode = TGPlayerController.getPlayRepeatFlag(playFlags);
    if (prevLoopMode != newLoopMode) {
      switch (newLoopMode) {
        case TGPlayerController.PLAY_FLAG_REPEAT:
          exoPlayer.setRepeatMode(Player.REPEAT_MODE_ALL);
          break;
        case TGPlayerController.PLAY_FLAG_REPEAT_ONE:
          exoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
          break;
        default:
          exoPlayer.setRepeatMode(Player.REPEAT_MODE_OFF);
          break;
      }
    }

    boolean wasShuffling = (this.playFlags & TGPlayerController.PLAY_FLAG_SHUFFLE) != 0;
    boolean nowShuffling = (playFlags & TGPlayerController.PLAY_FLAG_SHUFFLE) != 0;
    if (wasShuffling != nowShuffling) {
      exoPlayer.setShuffleModeEnabled(nowShuffling);
    }

    this.playFlags = playFlags;
  }

  @Override
  public void onTrackListLoadStateChanged () { }

  // ExoPlayer seek

  private static void seekTo (@NonNull Player player, int windowIndex, int totalSize, boolean reverse) {
    if (player == null) {
      throw new NullPointerException();
    }
    Log.i(Log.TAG_PLAYER, "seekTo windowIndex:%d size:%d, reverse:%b", windowIndex, totalSize, reverse);
    try {
      player.seekToDefaultPosition(reverse ? totalSize - windowIndex - 1 : windowIndex);
    } catch (IllegalSeekPositionException e) {
      Log.e("Cannot complete seekTo because of bug. Please report to the developer. windowIndex:%d, totalSize:%d, reverse:%b, currentWindowIndex:%d, previousWindowIndex:%d, nextWindowIndex:%d", windowIndex, totalSize, reverse, player.getCurrentWindowIndex(), player.getPreviousWindowIndex(), player.getNextWindowIndex());
    }
  }

  /** There's a track that way: {@link #skip} would go to it, not close the player */
  public boolean tgx101CanSkip (boolean next) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || exoPlayer == null) {
      return false;
    }
    return tgx101PickTrack(exoPlayer.getCurrentWindowIndex(), next, false) != C.INDEX_UNSET;
  }

  // (user 2026-11-05 «листаю вперёд, а мне ставит треки, которые уже были, да ещё в дизлайках»): going forward in music passes what is
  // hidden and, while the queue has something else, what has already played. Going back passes only what is hidden

  private final java.util.Set<String> tgx101Played = new java.util.HashSet<>();

  private void tgx101NotePlayed (int window) {
    TdApi.Message message = tgx101MessageAt(window);
    String key = Tgx101MusicTaste.keyOf(message);
    if (key != null) tgx101Played.add(key);
  }

  private @Nullable TdApi.Message tgx101MessageAt (int window) {
    if (playList == null || window < 0 || window >= playList.size() || exoPlayer == null || playList.size() != exoPlayer.getMediaItemCount()) {
      return null;
    }
    return playList.get(inReverseMode() ? reversePosition(window, playList.size(), true) : window);
  }

  private boolean tgx101IsMusicHidden (@Nullable TdApi.Message message) {
    return message != null && tdlib != null && Tgx101MusicTaste.get(tdlib).isHidden(message);
  }

  /**
   * @param commit may start the queue's round anew when everything has played
   * @return the window to go to from this one, {@link C#INDEX_UNSET} when there's none
   */
  private int tgx101PickTrack (int from, boolean forward, boolean commit) {
    final Timeline timeline = exoPlayer.getCurrentTimeline();
    final int total = exoPlayer.getMediaItemCount();
    if (from == C.INDEX_UNSET || timeline.isEmpty() || from >= timeline.getWindowCount()) {
      return C.INDEX_UNSET;
    }
    // Repeat of one track: a press still goes on through the list
    final int repeat = exoPlayer.getRepeatMode() == Player.REPEAT_MODE_ONE ? Player.REPEAT_MODE_ALL : exoPlayer.getRepeatMode();
    final boolean shuffle = exoPlayer.getShuffleModeEnabled();
    int hidden = 0, played = 0, firstPlayed = C.INDEX_UNSET;
    int window = from;
    for (int guard = total; guard > 0; guard--) {
      window = forward ? timeline.getNextWindowIndex(window, repeat, shuffle) : timeline.getPreviousWindowIndex(window, repeat, shuffle);
      if (window == C.INDEX_UNSET || window == from) break;
      TdApi.Message message = tgx101MessageAt(window);
      if (tgx101IsMusicHidden(message)) {
        hidden++;
        continue;
      }
      if (forward && message != null && tgx101Played.contains(Tgx101MusicTaste.keyOf(message))) {
        played++;
        if (firstPlayed == C.INDEX_UNSET) firstPlayed = window;
        continue;
      }
      if (commit && (hidden != 0 || played != 0)) {
        org.thunderdog.challegram.Tgx101Diag.mark("player: " + (forward ? "next" : "previous") + " " + from + " -> " + window + ", passed " + hidden + " hidden, " + played + " played");
      }
      return window;
    }
    if (firstPlayed != C.INDEX_UNSET) {
      // Only what has played is left: with repeat on, the queue's next round
      if (commit) {
        org.thunderdog.challegram.Tgx101Diag.mark("player: next " + from + " -> " + firstPlayed + ", all has played, a new round, " + hidden + " hidden passed");
        tgx101Played.clear();
      }
      return firstPlayed;
    }
    if (commit) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: " + (forward ? "next" : "previous") + " from " + from + ": nothing, " + hidden + " hidden of " + total);
    }
    return C.INDEX_UNSET;
  }

  /** The queue itself came to a track that is hidden or has played: on to another. True when it jumped or stopped */
  private boolean tgx101PassOnAutoTransition () {
    if (exoPlayer == null || exoPlayer.getRepeatMode() == Player.REPEAT_MODE_ONE) return false;
    final int window = exoPlayer.getCurrentWindowIndex();
    final TdApi.Message message = tgx101MessageAt(window);
    if (message == null || !Td.isAudio(message.content)) return false;
    final boolean isHidden = tgx101IsMusicHidden(message);
    final boolean wasPlayed = tgx101Played.contains(Tgx101MusicTaste.keyOf(message));
    if (!isHidden && !wasPlayed) return false;
    final int target = tgx101PickTrack(window, true, true);
    if (target == C.INDEX_UNSET) {
      if (!isHidden) return false; // the only one: it may play again
      context.player().stopPlayback(false);
      return true;
    }
    final TdApi.Message next = tgx101MessageAt(target);
    if (!isHidden && next != null && tgx101Played.contains(Tgx101MusicTaste.keyOf(next))) {
      return false; // all has played: this one starts the new round
    }
    exoPlayer.seekToDefaultPosition(target);
    return true;
  }

  public void skip (boolean next) {
    if (playbackMode == PLAYBACK_MODE_UNSET) {
      return;
    }
    switch (playbackMode) {
      case PLAYBACK_MODE_EXOPLAYER_LIST: {
        if (exoPlayer == null) {
          return;
        }

        int position = exoPlayer.getCurrentWindowIndex();
        if (position == C.POSITION_UNSET) {
          Log.i(Log.TAG_PLAYER, "Couldn't skip, because current position is unset");
          return;
        }

        boolean repeatModeLocked = exoPlayer.getRepeatMode() == Player.REPEAT_MODE_ONE;

        if (repeatModeLocked) {
          exoPlayer.setRepeatMode(Player.REPEAT_MODE_ALL);
        }

        TdApi.Message playing = tgx101MessageAt(position);
        int desiredPosition = playing != null && Td.isAudio(playing.content) ? tgx101PickTrack(position, next, true) : (next ? exoPlayer.getNextWindowIndex() : exoPlayer.getPreviousWindowIndex());
        boolean reverseMode = inReverseMode();
        Log.i(Log.TAG_PLAYER, "skipping track position:%d, desiredPosition:%d reverse:%b", position, desiredPosition, reverseMode);
        if (desiredPosition == C.POSITION_UNSET) {
          context.player().stopPlayback(true);
        } else {
          exoPlayer.seekToDefaultPosition(desiredPosition);
          if (repeatModeLocked) {
            exoPlayer.setRepeatMode(Player.REPEAT_MODE_ONE);
          }
          exoPlayer.setPlayWhenReady(isPlaying = true);
          int reversePosition = reversePosition(desiredPosition, exoPlayer.getMediaItemCount(), reverseMode);
          TdApi.Message message = playList.get(reversePosition);
          context.player().playIfPaused(message);
        }

        break;
      }
    }
  }

  private int reversePosition (int position, int totalSize, boolean reverse) {
    return reverse ? totalSize - position - 1 : position;
  }

  public boolean isSeekable () {
    return playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null && (Config.ALLOW_SEEK_ANYTIME || exoPlayer.isCurrentWindowSeekable());
  }

  public float getMaxSeek (long durationMillis, float desiredSeek) {
    if (durationMillis > 0) {
      return Math.min(desiredSeek, (float) (((double) durationMillis - 5) / (double) durationMillis));
    }
    return desiredSeek;
    /*if (playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null) {
      Timeline timeline = exoPlayer.getCurrentTimeline();
      if (timeline != null) {
        int count = timeline.getPeriodCount();
        if (count > 0) {
          if (period == null) {
            period = new Timeline.Period();
          }
          timeline.getPeriod(count - 1, period);

          long position = period.getPositionInWindowMs();
          long duration = period.getDurationMs();
          long totalDuration = exoPlayer.getDuration();
          if (position >= 0 && duration > 0 && duration < totalDuration) {
            return Math.min((float) ((double) (position + duration) / (double) totalDuration), desiredSeek);
          }
        }
      }
    }
    return desiredSeek;*/
  }

  public void seekTo (long positionMillis, long durationMillis) {
    if (playbackMode == PLAYBACK_MODE_UNSET) {
      return;
    }
    switch (playbackMode) {
      case PLAYBACK_MODE_LEGACY: {
        if (durationMillis != -1 && positionMillis >= 0 && durationMillis >= positionMillis) {
          Media.instance().seekAudio(legacyAudio, MathUtils.clamp((float) ((double) positionMillis / (double) durationMillis)));
        }
        break;
      }
      case PLAYBACK_MODE_EXOPLAYER_LIST:
        if (exoPlayer != null) {
          exoPlayer.seekTo(positionMillis);
        }
        break;
    }
  }

  // ExoPlayer

  @Override
  public void onTimelineChanged (@NonNull Timeline timeline, int reason) {
    Log.d(Log.TAG_PLAYER, "[state] onTimeLineChanged reason:%d", reason);
  }

  private static ApicFrame findApic (@NonNull Tracks tracks) {
    List<Tracks.Group> groups = tracks.getGroups();
    for (Tracks.Group group : groups) {
      TrackGroup trackGroup = group.getMediaTrackGroup();
      for (int j = 0; j < trackGroup.length; j++) {
        Metadata trackMetadata = trackGroup.getFormat(j).metadata;
        if (trackMetadata != null) {
          int metadataCount = trackMetadata.length();
          for (int z = 0; z < metadataCount; z++) {
            Metadata.Entry metadata = trackMetadata.get(z);
            if (metadata instanceof ApicFrame) {
              return (ApicFrame) metadata;
            }
          }
        }
      }
    }
    return null;
  }

  @Override
  public void onTracksChanged (@NonNull Tracks trackGroups) {
    Log.d(Log.TAG_PLAYER, "[state] onTracksChanged");
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || playIndex == -1) {
      return;
    }
    ApicFrame frame = findApic(trackGroups);
    if (frame != null) {
      checkApicDelayed();
    }
  }

  private void checkApicDelayed () {
    UI.post(() -> {
      if (playIndex != -1 && playIndex >= 0 && playIndex < playList.size()) {
        TdApi.Message track = playList.get(playIndex);
        if (!TGPlayerController.compareTracks(currentApicMessage, track)) {
          ApicFrame frame = findApic(exoPlayer.getCurrentTracks());
          if (frame != null) {
            dispatchApic(tdlib, track, frame);
          }
        }
      }
    }, 50);

  }

  @Override
  public void onLoadingChanged (boolean isLoading) {
    Log.d(Log.TAG_PLAYER, "[state] onLoadingChanged %b", isLoading);
  }

  private long bufferingStartTime;

  /**
   * TGx101 (user 2026-10-20 18:31: «перескакивание своих голосовых не работает — играются по порядку»): voice messages
   * play as one ExoPlayer list that moves on by itself, so the queue's own skip was never asked. When the list itself
   * comes to my own voice or round message, it jumps over to the next one of the other side, or stops.
   * @return true when it jumped or stopped (the position will be checked again after the jump)
   */
  private boolean tgx101SkipOwnVoice () {
    if (exoPlayer == null || playList == null || !Settings.instance().skipOwnVoiceInQueue()) return false;
    final int total = playList.size();
    if (total == 0 || total != exoPlayer.getMediaItemCount()) return false;
    int window = exoPlayer.getCurrentWindowIndex();
    int guard = total;
    int target = window;
    while (target != C.INDEX_UNSET && guard-- > 0) {
      int index = inReverseMode() ? reversePosition(target, total, true) : target;
      if (index < 0 || index >= total) return false;
      TdApi.Message message = playList.get(index);
      boolean own = message.isOutgoing && (Td.isVoiceNote(message.content) || message.content.getConstructor() == TdApi.MessageVideoNote.CONSTRUCTOR);
      if (!own) break;
      int next = exoPlayer.getNextWindowIndex();
      if (target != window) {
        // getNextWindowIndex() is relative to the current window: walk on by hand
        next = target + 1 < total ? target + 1 : (exoPlayer.getRepeatMode() == Player.REPEAT_MODE_ALL ? 0 : C.INDEX_UNSET);
      }
      if (next == window) next = C.INDEX_UNSET;
      target = next;
    }
    if (target == window) return false;
    if (target == C.INDEX_UNSET || guard < 0) {
      Log.i(Log.TAG_PLAYER, "skip own voice: nothing of the other side further, stopping");
      exoPlayer.setPlayWhenReady(false);
      context.player().playNextMessageInQueue();
      return true;
    }
    Log.i(Log.TAG_PLAYER, "skip own voice: window %d -> %d", window, target);
    exoPlayer.seekToDefaultPosition(target);
    return true;
  }

  private void checkPlayerPosition () {
    if (playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null && playList != null) {
      int windowIndex = exoPlayer.getCurrentWindowIndex();
      if (windowIndex != -1 && inReverseMode()) {
        windowIndex = reversePosition(windowIndex, playList.size(), true);
      }
      if (windowIndex != playIndex && windowIndex >= 0 && windowIndex < playList.size()) {
        Log.i(Log.TAG_PLAYER, "Next track reached, updating UI only %d -> %d", playIndex, windowIndex);
        playIndex = windowIndex;
        tgx101NotePlayed(exoPlayer.getCurrentWindowIndex());
        // TODO reset time
        onNextSongReached(tdlib, playList.get(windowIndex));
      }
    }
  }

  @Override
  public void onPlayerStateChanged (boolean playWhenReady, int playbackState) {
    setInProgressLoop(playbackState == Player.STATE_READY);

    boolean isBuffering = playbackState == Player.STATE_BUFFERING;
    boolean wasBuffering = bufferingStartTime != 0;
    if (isBuffering != wasBuffering) {
      if (isBuffering) {
        bufferingStartTime = SystemClock.uptimeMillis();
      } else {
        Log.i(Log.TAG_PLAYER, "[state] buffering finished in %dms", SystemClock.uptimeMillis() - bufferingStartTime);
        bufferingStartTime = 0;
      }
      checkTimes();
    }

    Log.d(Log.TAG_PLAYER, "[state] onPlayerStateChanged mode:%d, playWhenReady:%b, state:%d", playbackMode, playWhenReady, playbackState);

    switch (playbackState) {
      case Player.STATE_BUFFERING: {
        if (playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null && exoPlayer.getRepeatMode() != Player.REPEAT_MODE_ONE) {
          long currentPosition = exoPlayer.getCurrentPosition();
          long currentDuration = exoPlayer.getDuration();
          int currentWindowIndex = exoPlayer.getCurrentWindowIndex();
          int nextWindowIndex = exoPlayer.getNextWindowIndex();

          if (currentPosition != C.TIME_UNSET && currentDuration != C.TIME_UNSET && currentWindowIndex != C.INDEX_UNSET && nextWindowIndex != C.INDEX_UNSET && currentDuration >= 5000 && currentDuration - currentPosition < 500) {
            final int totalSize = exoPlayer.getMediaItemCount();
            TdApi.File file = TD.getFile(playList.get(reversePosition(currentWindowIndex, totalSize, inReverseMode())));
            boolean fileLoaded = file != null && file.local.isDownloadingCompleted;
            Log.i(Log.TAG_PLAYER, "[state] seeking to the next window, because we received buffering at the end of the current file, fileLoaded:%b");
            if (fileLoaded) {
              seekTo(exoPlayer, nextWindowIndex, totalSize, false);
            }
          }
        }
        break;
      }
      case Player.STATE_ENDED: {
        if (tgx101StopAtEnd && playbackMode != PLAYBACK_MODE_UNSET) { // a single track: no next one this time
          tgx101SetStopAtEnd(false);
          if (context.player().getCurrentTrack() != null) context.player().playPauseCurrent(false);
          break;
        }
        if (playbackMode != PLAYBACK_MODE_UNSET && !(playbackMode == PLAYBACK_MODE_EXOPLAYER_LIST && exoPlayer != null && exoPlayer.getRepeatMode() == Player.REPEAT_MODE_ONE)) {
          context.player().playNextMessageInQueue();
        }
        break;
      }
    }
  }

  @Override
  public void onRepeatModeChanged (int repeatMode) { }

  @Override
  public void onShuffleModeEnabledChanged (boolean shuffleModeEnabled) { }

  // TGx101 (user 2026-11-27 22:58 «в плеере не хватает функции «остановить воспроизведение в конце аудиофайла»»): once,
  // for the track playing — it ends, the player pauses there, and the switch goes off by itself
  private static boolean tgx101StopAtEnd;

  public static boolean tgx101StopAtEnd () {
    return tgx101StopAtEnd;
  }

  /** (user 2026-11-28): the player screen's shuffle button shows it — told when it changes, also by itself at the end */
  public static @Nullable Runnable tgx101StopAtEndListener;

  public void tgx101SetStopAtEnd (boolean on) {
    boolean changed = tgx101StopAtEnd != on;
    tgx101StopAtEnd = on;
    if (changed && tgx101StopAtEndListener != null) UI.post(tgx101StopAtEndListener);
    if (exoPlayer != null) exoPlayer.setPauseAtEndOfMediaItems(on);
    org.thunderdog.challegram.Tgx101Diag.mark("player: stop at the end of the track " + on);
  }

  @Override
  public void onPlayWhenReadyChanged (boolean playWhenReady, int reason) {
    if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && tgx101StopAtEnd) {
      tgx101SetStopAtEnd(false);
      if (context.player().getCurrentTrack() != null) context.player().playPauseCurrent(false); // the app's own state: paused
    }
  }

  @Override
  public void onPositionDiscontinuity (@NonNull Player.PositionInfo oldPosition, @NonNull Player.PositionInfo newPosition, int reason) {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST || replacingItem) {
      return;
    }
    Log.d(Log.TAG_PLAYER, "[state] onPositionDiscontinuity mode:%d, reason:%d", playbackMode, reason);
    if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && (tgx101SkipOwnVoice() || tgx101PassOnAutoTransition())) {
      return;
    }
    checkPlayerPosition();
    // findApic(exoPlayer.getCurrentTrackGroups());
  }

  @Override
  public void onPlaybackParametersChanged (@NonNull PlaybackParameters playbackParameters) {
    Log.d(Log.TAG_PLAYER, "[state] onPlaybackParametersChanged");
  }

  // Progress loop helper

  private static class ProgressHandler extends Handler {
    private final AudioController context;
    public ProgressHandler (AudioController context) {
      super(Looper.getMainLooper());
      this.context = context;
    }

    @Override
    public void handleMessage (Message msg) {
      if (context.inProgressLoop) {
        context.checkTimes();
        context.checkTimesDelayed();
      }
    }
  }

  private ProgressHandler progressHandler;
  private boolean inProgressLoop;

  private long calculateProgressUpdateDelayMillis () {
    // TODO calculate better delay?
    long duration = exoPlayer != null ? exoPlayer.getDuration() : C.TIME_UNSET;
    if (duration == C.TIME_UNSET || duration < 1000) {
      return 25;
    } else {
      long delay = (long) (30.0 * Math.max(1.0, (double) duration / 30000.0));
      if (delay >= 1000l && context.player().hasValuableTarget()) {
        delay = 1000l;
      }
      return delay;
    }
  }

  private void setInProgressLoop (boolean inProgressLoop) {
    if (this.inProgressLoop != inProgressLoop) {
      this.inProgressLoop = inProgressLoop;

      if (inProgressLoop) {
        if (progressHandler == null) {
          progressHandler = new ProgressHandler(this);
        }
        checkTimesDelayed();
      } else {
        if (progressHandler != null) {
          progressHandler.removeMessages(0);
        }
        checkTimes();
      }
    } else if (!inProgressLoop) {
      checkTimes();
    }
  }

  private void checkTimesDelayed () {
    progressHandler.sendMessageDelayed(Message.obtain(progressHandler, 0), calculateProgressUpdateDelayMillis());
  }

  public void checkTimesIfNeeded () {
    if (inProgressLoop) {
      boolean removedMessages = false;
      if (progressHandler.hasMessages(0)) {
        progressHandler.removeMessages(0);
        removedMessages = true;
      }
      checkTimes();
      if (removedMessages) {
        checkTimesDelayed();
      }
    }
  }

  private void checkTimes () {
    if (playbackMode != PLAYBACK_MODE_EXOPLAYER_LIST) {
      return;
    }
    if (exoPlayer == null) {
      return;
    }

    long duration = exoPlayer.getDuration();
    long position = exoPlayer.getCurrentPosition();

    if (duration == C.TIME_UNSET && position == C.TIME_UNSET) {
      return;
    }

    // FIXME make it in a proper way when will be needed
    duration = Math.max(-1, duration);
    position = Math.max(-1, position);

    float progress = duration <= 0 ? 0 : position >= duration ? 1 : (float) ((double) position / (double) duration);

    if (object != null) {
      context.player().setPlayProgress(tdlib, object.chatId, object.id, TD.getFileId(object), progress, position, duration, exoPlayer.getPlaybackState() == Player.STATE_BUFFERING);
    }
  }

  // Album art

  private Tdlib currentApicTdlib;
  private TdApi.Message currentApicMessage;
  private ApicFrame currentApic;

  public interface ApicListener {
    void onApicLoaded (Tdlib tdlib, TdApi.Message message, ApicFrame apicFrame);
  }

  private static class ApicTarget {
    private final Tdlib tdlib;
    private final TdApi.Message message;
    private final ArrayList<ApicListener> listeners;

    public ApicTarget (Tdlib tdlib, TdApi.Message message, ApicListener initialListener) {
      this.tdlib = tdlib;
      this.message = message;
      this.listeners = new ArrayList<>();
      this.listeners.add(initialListener);
    }

    public void dispatchAvailable (ApicFrame frame) {
      for (ApicListener listener : listeners) {
        listener.onApicLoaded(tdlib, message, frame);
      }
    }
  }

  private ArrayList<ApicTarget> apicTargets;

  private void clearApic () {
    currentApicTdlib = null;
    currentApic = null;
    currentApicMessage = null;
  }

  private void dispatchApic (Tdlib tdlib, TdApi.Message message, ApicFrame apicFrame) {
    synchronized (this) {
      if (TGPlayerController.compareTracks(this.currentApicMessage, message) && currentApic != null) {
        return;
      }
      currentApicTdlib = tdlib;
      currentApicMessage = message;
      currentApic = apicFrame;
      if (apicTargets != null) {
        int i = 0;
        for (ApicTarget target : apicTargets) {
          if (target.tdlib == tdlib && TGPlayerController.compareTracks(target.message, message)) {
            target.dispatchAvailable(apicFrame);
            target.listeners.clear();
            apicTargets.remove(i);
            break;
          }
          i++;
        }
      }
    }
  }

  public void cancelApic (Tdlib tdlib, TdApi.Message message, ApicListener listener) {
    synchronized (this) {
      if (apicTargets != null) {
        int i = 0;
        for (ApicTarget target : apicTargets) {
          if (TGPlayerController.compareTracks(target.tdlib, tdlib, target.message, message)) {
            if (target.listeners.remove(listener) && target.listeners.isEmpty()) {
              apicTargets.remove(i);
            }
            break;
          }
          i++;
        }
      }
    }
  }

  public ApicFrame requestApic (Tdlib tdlib, TdApi.Message message, ApicListener listener) {
    synchronized (this) {
      if (TGPlayerController.compareTracks(currentApicTdlib, tdlib, currentApicMessage, message)) {
        listener.onApicLoaded(tdlib, message, currentApic);
        return currentApic;
      }
      if (apicTargets != null) {
        for (ApicTarget target : apicTargets) {
          if (target.tdlib == tdlib && TGPlayerController.compareTracks(target.message, message)) {
            target.listeners.add(listener);
            return null;
          }
        }
      } else {
        apicTargets = new ArrayList<>();
      }
      apicTargets.add(new ApicTarget(tdlib, message, listener));
    }
    return null;
  }

  // Raise to Listen

  private void setExoPlayerParameters () {
    if (exoPlayer != null) {
      context.player().proximityManager().modifyExoPlayer(exoPlayer, C.AUDIO_CONTENT_TYPE_MUSIC);
    }
  }

  private void setExoPlayerSpeed () {
    setExoPlayerSpeed(context.player().getSpeed());
  }

  private void setExoPlayerSpeed (int speed) {
    if (exoPlayer != null) {
      exoPlayer.setPlaybackParameters(TGPlayerController.newPlaybackParameters(false, speed));
    }
  }

  @Override
  public void onPlaybackParametersChanged (Tdlib tdlib, @NonNull TdApi.Message track) {
    if (comparePlayingObject(tdlib, track)) {
      setExoPlayerParameters();
    }
  }
}
