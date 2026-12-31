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
 * File created on 08/03/2017
 */
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.Waveform;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageFileLocal;
import org.thunderdog.challegram.loader.ImageMp3File;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.ImageVideoThumbFile;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.disposable.DisposableMediaViewController;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.telegram.TGLegacyAudioManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.TGMimeType;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.DrawableProvider;
import org.thunderdog.challegram.util.text.Highlight;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.widget.FileProgressComponent;

import java.io.File;
import java.util.Locale;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.unit.ByteUnit;

public class FileComponent extends BaseComponent implements FileProgressComponent.SimpleListener, TGLegacyAudioManager.PlayListener, TGPlayerController.TrackListener {
  private @Nullable TdApi.Document doc;
  private @Nullable TdApi.Audio audio;
  private @Nullable TdApi.VoiceNote voice;
  private FileProgressComponent progress;
  private boolean needOpenIn;

  private boolean isPlaying;
  private long playDuration = -1, playPosition = -1;
  // TGx101 (user 2026-11-25 «переход полосы голосового по волне — плавнее, больше шагов»): the position arrives a few
  // times a second and the bar jumped between them; it now glides on at the measured rate every frame up to the next one
  private long tgx101PosAt;
  private float tgx101PosRate;
  private int playSeconds;

  public boolean hasPreview;
  public ImageFile miniThumbnail, preview, fullPreview;
  private boolean mayBeTransparent;

  private @Nullable String title;
  private boolean needFakeTitle;
  private @Nullable String subtitle, subtitleMeasure;
  private @Nullable Waveform waveform;

  private @Nullable Text trimmedTitle, trimmedSubtitle;
  private float sizeWidth;

  private final TGMessage context;
  private final TdApi.Message message;

  // DOCUMENT

  public boolean needOpenIn () {
    return needOpenIn;
  }

  public FileComponent (@NonNull TGMessage context, @NonNull TdApi.Message message, @NonNull TdApi.Document doc) {
    this.context = context;
    this.message = message;
    if (this.needOpenIn = TD.isSupportedMusic(doc)) {
      // TdApi.VoiceNote fakeAudio = new TdApi.VoiceNote(0, null, doc.mimeType, doc.document);
      // setVoice(fakeAudio, null, null);
      TdApi.Audio fakeAudio = TD.newFakeAudio(doc);
      setAudio(fakeAudio, null, null);
      if (fakeAudio.audio.size < ByteUnit.KIB.toBytes(128)) {
        progress.setNoCloud();
      }
    } else {
      setDoc(doc);
    }
  }

  public void setDoc (@NonNull TdApi.Document doc) {
    setDoc(doc, null);
  }

  /**
   * @param ownMessage TGx101 (user 2026-10-30 18:43, files stuck at «100 %» with ✕): this file's own message as it is
   *                   now — the group's first message was taken before, so in a group of files a sent file whose first
   *                   neighbour was still sending stayed «sending» for good
   */
  public void setDoc (@NonNull TdApi.Document doc, @Nullable TdApi.Message ownMessage) {
    this.doc = doc;
    this.title = doc.fileName;
    if (this.title == null || this.title.length() == 0) {
      this.title = getTitleFromMime(doc.mimeType);
    }
    this.needFakeTitle = Text.needFakeBold(title);
    initSubtitle();
    this.hasPreview = false;
    this.preview = null;
    this.miniThumbnail = null;
    this.fullPreview = null;
    if (doc.thumbnail == null && /*context.isSending() &&*/ TGMimeType.isImageMimeType(U.resolveMimeType(doc.document.local.path))) {
      hasPreview = true;

      preview = new ImageFileLocal(doc.document.local.path);
      preview.setProbablyRotated();
      preview.setDecodeSquare(true);
      preview.setSize(tgx101PreviewDecodeSize());
      preview.setScaleType(ImageFile.CENTER_CROP);
    } else if (doc.thumbnail != null) {
      hasPreview = true;

      if (doc.minithumbnail != null) {
        miniThumbnail = new ImageFileLocal(doc.minithumbnail);
        miniThumbnail.setScaleType(ImageFile.CENTER_CROP);
        miniThumbnail.setDecodeSquare(true);
      } else {
        miniThumbnail = null;
      }

      preview = TD.toImageFile(context.tdlib(), doc.thumbnail);
      if (preview != null) {
        preview.setDecodeSquare(true);
        preview.setSize(tgx101PreviewDecodeSize());
        preview.setScaleType(ImageFile.CENTER_CROP);
        preview.setNoBlur();
      }

      if (TGMimeType.isImageMimeType(doc.mimeType)) {
        createFullPreview();
      }
    }

    final TdApi.Message sentMessage = ownMessage != null ? ownMessage : message != null ? message : context.getMessage();
    this.tgx101PreviewComing = !hasPreview && sentMessage != null && sentMessage.sendingState != null && TGMimeType.isImageMimeType(doc.mimeType);

    this.progress = new FileProgressComponent(context.context(), context.tdlib(), TdlibFilesManager.DOWNLOAD_FLAG_FILE, hasPreview && TGMimeType.isImageMimeType(doc.mimeType), message != null ? message.chatId : context.getChatId(), message != null ? message.id : context.getId());
    this.progress.setBackgroundColorProvider(context);
    this.progress.setSimpleListener(this);
    this.progress.setDocumentMetadata(doc, !hasPreview);
    if (hasPreview) {
      this.progress.setBackgroundColor(0x44000000);
    } else {
      this.progress.setBackgroundColorId(TdlibAccentColor.getFileColorId(doc, context.isOutgoingBubble()));
    }
    this.progress.setFile(doc.document, ownMessage != null ? ownMessage : message != null ? message : context.getMessage());
    if (viewProvider != null) {
      this.progress.setViewProvider(viewProvider);
    }
    tgx101PrefetchVideoSize();
  }

  // TGx101 (user 2026-10-23 «большое видео открывается 1–2 секунды»): a downloaded video file without a thumbnail needs
  // its size read before the viewer opens — read it ahead, while the bubble is on screen
  private void tgx101PrefetchVideoSize () {
    if (doc != null && doc.thumbnail == null && TGMimeType.isVideoMimeType(doc.mimeType) && TD.isFileLoaded(doc.document)) {
      org.thunderdog.challegram.tool.Tgx101Mp4Meta.prefetch(doc.document.local.path);
    }
  }

  // AUDIO

  public FileComponent (@NonNull TGMessage context, @NonNull TdApi.Message message, @NonNull TdApi.Audio audio, TdApi.Message playPauseFile, TGPlayerController.PlayListBuilder playListBuilder) {
    this.context = context;
    this.message = message;

    setAudio(audio, playPauseFile, playListBuilder);
  }

  public void setAudio (TdApi.Audio audio, TdApi.Message playPauseFile, TGPlayerController.PlayListBuilder playListBuilder) {
    this.audio = audio;
    this.title = tgx101MusicTitle(audio);
    this.needFakeTitle = Text.needFakeBold(title);
    initSubtitle();

    this.preview = null;
    this.miniThumbnail = null;
    this.fullPreview = null;
    this.hasPreview = audio.albumCoverThumbnail != null && (Config.ALLOW_BOT_COVERS || context.getMessage().viaBotUserId == 0); // preventing shit covers from @music and other bots
    if (hasPreview) {
      if (audio.albumCoverMinithumbnail != null) {
        miniThumbnail = new ImageFileLocal(audio.albumCoverMinithumbnail);
        miniThumbnail.setScaleType(ImageFile.CENTER_CROP);
        miniThumbnail.setDecodeSquare(true);
      } else {
        miniThumbnail = null;
      }

      preview = TD.toImageFile(context.tdlib(), audio.albumCoverThumbnail);
      if (preview != null) {
        preview.setDecodeSquare(true);
        preview.setScaleType(ImageFile.CENTER_CROP);
        preview.setNoBlur();
      }

      if (TD.isFileLoaded(audio.audio)) { // TODO: check why there was albumCoverThumbnail before
        createFullPreview();
      }
    }

    this.progress = new FileProgressComponent(context.context(), context.tdlib(), TdlibFilesManager.DOWNLOAD_FLAG_MUSIC, preview != null, message != null ? message.chatId : context.getChatId(), message != null ? message.id : context.getId());
    this.progress.setBackgroundColorProvider(context);
    this.progress.setSimpleListener(this);
    if (hasPreview) {
      progress.setBackgroundColor(Config.COVER_OVERLAY);
    } else {
      progress.setBackgroundColorId(context.isOutgoingBubble() ? ColorId.bubbleOut_file : ColorId.file);
    }
    this.progress.setPlayPauseFile(playPauseFile != null ? playPauseFile : TD.newFakeMessage(audio), playListBuilder, this);
    if (viewProvider != null) {
      this.progress.setViewProvider(viewProvider);
    }
  }

  // VOICE

  private float unreadFactor;

  public FileComponent (@NonNull TGMessage context, @NonNull TdApi.Message message, @NonNull TdApi.VoiceNote voice, TdApi.Message playPauseFile, TGPlayerController.PlayListBuilder playListBuilder) {
    this.context = context;
    this.message = message;

    setVoice(voice, playPauseFile, playListBuilder);
  }

  public void setVoice (TdApi.VoiceNote voice, TdApi.Message playPauseFile, TGPlayerController.PlayListBuilder playListBuilder) {
    this.voice = voice;

    initSubtitle();
    this.waveform = new Waveform(voice.waveform, Waveform.MODE_BITMAP, context.isOutgoingBubble());
    this.waveform.setWebStyle(true);
    this.waveform.setCubes(Settings.instance().tgx101VoiceCubes());
    this.unreadFactor = playPauseFile != context.getMessage() || context.isContentRead() ? 0f : 1f;

    final FileProgressComponent tgx101Old = this.progress;
    this.progress = new FileProgressComponent(context.context(), context.tdlib(), TdlibFilesManager.DOWNLOAD_FLAG_VOICE, false,message != null ? message.chatId : context.getChatId(), message != null ? message.id : context.getId());
    this.progress.setBackgroundColorProvider(context);
    this.progress.setSimpleListener(this);
    this.progress.setBackgroundColorId(context.isOutgoingBubble() ? ColorId.bubbleOut_file : ColorId.file);
    this.progress.setPlayPauseFile(playPauseFile != null ? playPauseFile : TD.newFakeMessage(voice), playListBuilder, this);
    if (this.viewProvider != null) {
      this.progress.setViewProvider(viewProvider);
    }

    if (TD.isSelfDestructTypeImmediately(message)) {
      this.progress.setDownloadedIconRes(R.drawable.baseline_hot_once_24);
      this.progress.setIgnorePlayPauseClicks(true);
      this.progress.setNoCloud();
    } else if (context.getChatId() == 0) { // Preview mode
      this.progress.setCurrentState(TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED, false);
      this.progress.setDownloadedIconRes(R.drawable.baseline_pause_24);
    }
    this.progress.tgx101TakeOver(tgx101Old); // the sent voice's button goes on changing as it was
  }

  public void onContentOpened () {
    if (voice == null) {
      return;
    }
    if (unreadFactor == 1f) {
      if (!context.hasAnyTargetToInvalidate()) {
        unreadFactor = 0f;
      } else {
        FactorAnimator animator = new FactorAnimator(0, new FactorAnimator.Target() {
          @Override
          public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
            unreadFactor = factor;
            context.invalidate();
          }

          @Override
          public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {

          }
        }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.unreadFactor);
        animator.animateTo(0f);
      }
    }
    context.invalidate();
  }

  @Override
  public void onTrackStateChanged (Tdlib tdlib, long chatId, long messageId, int fileId, int state) {
    setPlaying(state == TGPlayerController.STATE_PLAYING || state == TGPlayerController.STATE_PAUSED);
    if (state != TGPlayerController.STATE_PLAYING) tgx101PosAt = 0; // paused or stopped: the bar stands, no frames asked
  }

  @Override
  public void onTrackPlayProgress (Tdlib tdlib, long chatId, long messageId, int fileId, float progress, long position, long totalDuration, boolean isBuffering) {
    // TGx101: the rate of the position over time (it carries the playback speed), for the bar to glide between updates
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101PosAt != 0 && position > playPosition && playPosition >= 0) {
      float rate = (position - playPosition) / (float) Math.max(1, now - tgx101PosAt);
      if (rate > .2f && rate < 4f) tgx101PosRate = tgx101PosRate <= 0 ? rate : tgx101PosRate * .6f + rate * .4f;
    } else if (position < playPosition) {
      tgx101PosRate = 0; // a seek back: wait for the next step
    }
    tgx101PosAt = isBuffering || TGPlayerController.STATE_PLAYING != tdlib.context().player().getState() ? 0 : now;
    this.playPosition = position;
    this.playDuration = totalDuration;
    int newSeconds = position > 0 ? U.calculateRemainingSeconds(position) : 0;
    boolean secondsChanged = newSeconds != playSeconds;
    playSeconds = newSeconds;
    if (audio != null && position / 1000L != tgx101MusicPosSec) {
      tgx101MusicPosSec = position / 1000L;
      tgx101UpdateMusicTime();
    }
    if (isPlaying && !isSeeking) { // the finger's place is shown while it moves
      if (secondsChanged) {
        setSubtitle(buildSubtitle());
      }
      if (audio == null || secondsChanged || tgx101SliderPx != (int) (tgx101PlayedPart(false) * Math.max(0, tgx101SliderWidth() - Screen.dp(TGX101_KNOB) * 2))) {
        context.invalidate();
      }
    }
  }

  private void setPlaying (boolean isPlaying) {
    if (this.isPlaying != isPlaying) {
      this.isPlaying = isPlaying;
      if (!isPlaying) {
        dropSeek();
      } else if (audio != null) {
        playPosition = -1; // played before: the knob doesn't start from the old place
        desiredSeek = -1;
      }
      tgx101UpdateSlider();
      setSubtitle(buildSubtitle());
      tgx101MusicPosSec = -1;
      tgx101UpdateMusicTime();
      context.invalidate();
    }
  }

  // COMMON

  public boolean isDocument () {
    return doc != null;
  }

  public boolean isAudio () {
    return audio != null;
  }

  /** TGx101 (user 2026-10-24 21:38 «на музыке тоже три точки, как везде на медиа»): files and music carry ⋮ */
  public boolean tgx101HasDots () {
    return doc != null || audio != null;
  }

  public boolean isVoice () {
    return voice != null;
  }

  public FileProgressComponent getFileProgress () {
    return progress;
  }

  public void rebuildLayout () {
    if (lastMaxWidth != 0) {
      int width = lastMaxWidth;
      lastMaxWidth = 0;
      buildLayout(width);
    }
  }

  public void buildLayout (int maxWidth) {
    lastMaxWidth = maxWidth;
    if (title != null || subtitle != null) {
      buildTitles(maxWidth - (getPreviewSize() + getPreviewOffset()));
    }
    if (waveform != null) {
      waveform.setCubes(Settings.instance().tgx101VoiceCubes());
      tgx101WaveBase = tgx101WaveWidth(maxWidth);
      waveform.layout(tgx101WaveBase);
    }
  }

  private int tgx101WaveWidth (int maxWidth) {
    int base = Math.min(tgx101WaveMaxWidth(), Math.min(TGMessage.getEstimatedContentMaxWidth(), maxWidth) - tgx101PlaySize() - getPreviewOffset() - tgx101SideDurationWidth() - transcribeButtonSpace());
    if (tgx101TwoRowVoice() && context.useBubbles()) {
      // (2026-12-31) the duration and the time share the row under the wave and «→A»: a channel's views and pin may need it longer
      int row = (int) sizeWidth + Screen.dp(14f) + context.computeBubbleTimePartWidth(true, true) - transcribeButtonSpace();
      row += waveform.getStep(); // the wave is whole bars, its width is rounded down
      // the usual width stands while the row fits in what the wave really takes of it
      if (row > base) base = Math.min(base + Screen.dp(48f), row);
    }
    return base;
  }

  /** the views grew or the message was pinned while on the screen: the row under the wave needs another width */
  boolean tgx101WaveWidthChanged () {
    return waveform != null && lastMaxWidth != 0 && tgx101TwoRowVoice() && tgx101WaveWidth(lastMaxWidth) != tgx101WaveBase;
  }

  private void buildTitles (int maxWidth) {
    if (doc != null && title != null) {
      // TGx101 (user 2026-10-30 «нижний файл слишком длинный»): the document name is one line, cut in the middle (the extension stays), room on the right is kept for ⋮
      if (context.useBubbles()) {
        // TGx101 (user 2026-11-12, a reference screenshot): in bubbles the card is as wide as its name — a long name wraps onto
        // a second line within a moderate width instead of stretching the bubble across the screen
        int titleWidth = Math.min(maxWidth - Screen.dp(TGX101_DOTS_SPACE), tgx101BubbleTitleMax());
        trimmedTitle = new Text.Builder(title, titleWidth, Paints.getTitleStyleProvider(), context.getTextColorSet()).maxLineCount(2).allBold().highlight(context.getHighlightedText(Highlight.Pool.KEY_FILE_TITLE, title)).build();
      } else {
        trimmedTitle = new Text.Builder(title, maxWidth - Screen.dp(TGX101_DOTS_SPACE), Paints.getTitleStyleProvider(), context.getTextColorSet()).textFlags(Text.FLAG_ELLIPSIZE_MIDDLE).singleLine().allBold().highlight(context.getHighlightedText(Highlight.Pool.KEY_FILE_TITLE, title)).build();
      }
    } else {
      trimmedTitle = title != null ? new Text.Builder(title, maxWidth - (audio != null ? Screen.dp(TGX101_DOTS_SPACE) : 0), Paints.getTitleStyleProvider(), context.getTextColorSet()).textFlags(doc != null ? Text.FLAG_ELLIPSIZE_MIDDLE : 0).singleLine().allBold().highlight(context.getHighlightedText(Highlight.Pool.KEY_FILE_TITLE, title)).build() : null;
    }

    float oldWidth = sizeWidth;
    tgx101BuildMusicTime(maxWidth);
    trimSubtitle(maxWidth);
    if (sizeWidth != oldWidth && oldWidth != 0) {
      context.buildBubble(false);
    }
  }

  // TGx101 (user 2026-12-08 «почему в эталоне показывается время, а у нас время не отображается?», «да, делай»): music takes
  // three rows, as the reference has it — the name (the file's own name when the file has no tags), the artist («Unknown
  // artist» when there is none), and «0:00 / 5:34», whose first part runs while the song plays
  private static final float TGX101_MUSIC_TIME_TOP = 46f;
  private static final float TGX101_MUSIC_HEIGHT = 56f; // the third row shares the bubble time's baseline (measured on the phone: 64 left it 8 dp above)
  private @Nullable Text tgx101MusicTime;
  private @Nullable String tgx101MusicTimeText;
  private long tgx101MusicPosSec = -1;
  private int tgx101MusicTimeWidth;

  private static String tgx101MusicTitle (TdApi.Audio audio) {
    if (!StringUtils.isEmpty(audio.title)) return audio.title;
    if (!StringUtils.isEmpty(audio.fileName)) return audio.fileName;
    return Lang.getString(R.string.UnknownTrack);
  }

  private static String tgx101MusicPerformer (TdApi.Audio audio) {
    return !StringUtils.isEmpty(audio.performer) ? audio.performer : Lang.getString(R.string.AudioUnknownArtist);
  }

  private @Nullable String tgx101MusicTimeString () {
    if (audio == null) return null;
    long duration = audio.duration > 0 ? audio.duration : playDuration > 0 ? playDuration / 1000L : 0;
    if (duration <= 0) return null;
    long position = isPlaying && playPosition > 0 ? Math.min(duration, playPosition / 1000L) : 0;
    if (isSeeking && desiredSeek >= 0 && playDuration > 0) position = Math.min(duration, (long) (playDuration * (double) desiredSeek) / 1000L); // the finger's place
    return Strings.buildDuration(position) + " / " + Strings.buildDuration(duration);
  }

  private void tgx101BuildMusicTime (int maxWidth) {
    String text = tgx101MusicTimeString();
    tgx101MusicTimeText = text;
    tgx101MusicTime = text != null && maxWidth > 0 ? new Text.Builder(text, maxWidth, Paints.getSubtitleStyleProvider(), context.getDecentColorSet()).singleLine().build() : null;
    if (tgx101MusicTime != null) {
      // the widest the row gets while playing, so the bubble does not grow as the seconds run
      String widest = Strings.buildDuration(Math.max(1, audio.duration > 0 ? audio.duration : playDuration / 1000L)).replaceAll("[0-9]", "8");
      tgx101MusicTimeWidth = new Text.Builder(widest + " / " + widest, maxWidth, Paints.getSubtitleStyleProvider(), context.getDecentColorSet()).singleLine().build().getWidth();
      sizeWidth = Math.max(sizeWidth, tgx101MusicTimeWidth);
    }
  }

  private void tgx101UpdateMusicTime () {
    if (audio == null || lastMaxWidth == 0) return;
    String text = tgx101MusicTimeString();
    if (!StringUtils.equalsOrBothEmpty(text, tgx101MusicTimeText)) {
      tgx101BuildMusicTime(lastMaxWidth - getPreviewOffset() - getPreviewSize());
      context.invalidate();
    }
  }

  // TGx101 (user 2026-12-28 «Везде»: a slider to seek with, as the reference has it): while a song plays or is paused, the
  // artist's row turns into a line with a knob. A swipe along it seeks, a tap is still ▶/❚❚, as on a voice's wave
  private static final float TGX101_SLIDER_TOP = 33f, TGX101_SLIDER_TOUCH = 13f, TGX101_KNOB = 5.5f;
  private me.vkryl.android.animator.BoolAnimator tgx101SliderShown, tgx101KnobHeld;
  private float seekStartY;
  private int tgx101SliderPx = -1; // where the knob was drawn last

  private int tgx101SliderLeft () {
    return lastStartX + getPreviewSize() + getPreviewOffset();
  }

  private int tgx101SliderWidth () {
    return Math.max(0, Math.max(getWidth(), tgx101ContentWidth) - getPreviewSize() - getPreviewOffset());
  }

  private boolean tgx101CanSeek () {
    return audio != null && isPlaying && playDuration > 0 && tgx101SliderWidth() > 0 && TdlibManager.instance().audio().isSeekable();
  }

  /** the touch is on the slider of the song that plays */
  public boolean tgx101IsOnSlider (float x, float y) {
    if (!tgx101CanSeek()) return false;
    float cy = tgx101SliderY();
    int left = tgx101SliderLeft(), slop = Screen.dp(8f);
    return Math.abs(y - cy) <= Screen.dp(TGX101_SLIDER_TOUCH) && x >= left - slop && x <= left + tgx101SliderWidth() + slop;
  }

  private float tgx101SliderY () {
    return lastStartY - tgx101TitleExtraHeight() / 2 + tgx101TitleExtraHeight() + Screen.dp(TGX101_SLIDER_TOP);
  }

  private float tgx101SliderSeek (float x) {
    float knob = Screen.dp(TGX101_KNOB);
    return MathUtils.clamp((x - tgx101SliderLeft() - knob) / Math.max(1f, tgx101SliderWidth() - knob * 2));
  }

  /** the shown part of the song or voice that plays, 0..1 */
  private float tgx101PlayedPart (boolean glide) {
    if (desiredSeek != -1 && (isSeeking || (seekDesireTime != 0 && SystemClock.uptimeMillis() - seekDesireTime < 100))) return desiredSeek;
    if (playDuration <= 0 || playPosition <= 0) return 0f;
    long shown = playPosition;
    if (glide && tgx101PosAt != 0 && tgx101PosRate > 0) {
      long gap = SystemClock.uptimeMillis() - tgx101PosAt;
      shown += (long) (Math.min(gap, 600) * tgx101PosRate); // at most ~0.6 s ahead if updates stall
      context.invalidate(); // the next frame moves it on
    }
    return Math.min(1f, (float) ((double) shown / (double) playDuration));
  }

  private void tgx101UpdateSlider () {
    if (audio == null) return;
    if (tgx101SliderShown == null) {
      if (!isPlaying) return;
      tgx101SliderShown = new me.vkryl.android.animator.BoolAnimator(0, (id, factor, fraction, callee) -> context.invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L, false);
    }
    tgx101SliderShown.setValue(isPlaying, context.needAnimateChanges());
  }

  private void tgx101HoldKnob (boolean held) {
    if (tgx101KnobHeld == null) {
      if (!held) return;
      tgx101KnobHeld = new me.vkryl.android.animator.BoolAnimator(0, (id, factor, fraction, callee) -> context.invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 120L, false);
    }
    tgx101KnobHeld.setValue(held, true);
  }

  private void tgx101DrawSlider (Canvas c, float alpha) {
    int width = tgx101SliderWidth();
    if (width <= 0 || alpha <= 0f) return;
    // the player tells its place a thousand times per song, less than a step each: no frames of its own are asked for
    boolean out = context.isOutgoingBubble();
    float knob = Screen.dp(TGX101_KNOB), half = Screen.dp(2f) / 2f;
    float left = tgx101SliderLeft() + knob, right = left + Math.max(0f, width - knob * 2), cy = tgx101SliderY();
    float x;
    if (isPlaying) {
      x = left + (right - left) * tgx101PlayedPart(false);
      tgx101SliderPx = (int) (x - left);
    } else {
      x = Math.min(right, left + Math.max(0, tgx101SliderPx)); // the song is over: it fades where it stood
    }
    android.graphics.RectF r = Paints.getRectF();
    r.set(left - half, cy - half, right + half, cy + half);
    int color = Theme.getColor(out ? ColorId.bubbleOut_file : ColorId.file); // ▶'s own colour, the rest of the line is its pale one
    c.drawRoundRect(r, half, half, Paints.fillingPaint(ColorUtils.alphaColor(alpha * .3f, color)));
    int active = ColorUtils.alphaColor(alpha, color);
    r.set(left - half, cy - half, x, cy + half);
    c.drawRoundRect(r, half, half, Paints.fillingPaint(active));
    float held = tgx101KnobHeld != null ? tgx101KnobHeld.getFloatValue() : 0f;
    c.drawCircle(x, cy, knob + Screen.dp(2f) * held, Paints.fillingPaint(active));
  }

  private @Nullable ViewProvider viewProvider;

  public void setViewProvider (@Nullable ViewProvider provider) {
    this.viewProvider = provider;
    progress.setViewProvider(provider);
  }

  private String buildProgressSubtitle (TdApi.File file, boolean forMeasure) {
    return buildProgressSubtitle(file, forMeasure, (progress != null && progress.isLoading()), context.disableBubble());
  }

  public static String buildProgressSubtitle (TdApi.File file, boolean isLoading, boolean needDownloading) {
    return buildProgressSubtitle(file, false, isLoading, needDownloading);
  }

  private static String buildProgressSubtitle (TdApi.File file, boolean forMeasure, boolean isLoading, boolean needDownloading) {
    if (file != null && file.local != null && file.remote != null && (forMeasure || (file.local.isDownloadingActive) || isLoading) && file.expectedSize != 0) {
      return Lang.getDownloadProgress(forMeasure ? file.expectedSize : file.remote.isUploadingActive ? file.remote.uploadedSize : file.local.downloadedSize, file.expectedSize, needDownloading);
    }
    return null;
  }

  private String buildSubtitle () {
    return buildSubtitle(null, false);
  }

  private void trimSubtitle (int maxWidth) {
    trimmedSubtitle = !StringUtils.isEmpty(subtitle) ? new Text.Builder(subtitle, maxWidth, tgx101SubtitleStyle(), context.getDecentColorSet()).singleLine().highlight(context.getHighlightedText(Highlight.Pool.KEY_FILE_SUBTITLE, subtitle)).build() : null;
    if (!StringUtils.isEmpty(subtitleMeasure)) {
      Text trimmedBigSubtitle = new Text.Builder(subtitleMeasure, maxWidth, tgx101SubtitleStyle(), context.getDecentColorSet()).singleLine().highlight(context.getHighlightedText(Highlight.Pool.KEY_FILE_SUBTITLE, subtitleMeasure)).build();
      sizeWidth = Math.max(Math.max(sizeWidth, getSubtitleWidth()), trimmedBigSubtitle.getWidth());
    } else {
      sizeWidth = Math.max(sizeWidth, getSubtitleWidth());
    }
  }

  /** (user 2026-12-31 «сделай как в оф телеграм»): a voice's duration a little smaller, close under the wave */
  private org.thunderdog.challegram.util.text.TextStyleProvider tgx101SubtitleStyle () {
    return tgx101TwoRowVoice() ? Paints.robotoStyleProvider(12f) : Paints.getSubtitleStyleProvider();
  }

  private void initSubtitle () {
    this.subtitle = buildSubtitle(null, true);
    this.subtitleMeasure = buildSubtitle(subtitle, false);
  }

  private String buildSubtitle (String measure, boolean init) {
    if (measure != null) {
      String progress = buildProgressSubtitle(doc != null ? doc.document : audio != null ? audio.audio : null, true);
      return progress != null && !progress.equals(measure) ? progress : null;
    }
    if (doc != null) {
      final TdApi.File file = doc.document;
      if (file.remote.isUploadingActive && file.expectedSize == 0) {
        return Lang.getString(R.string.ProcessingFile);
      } else {
        String progress = buildProgressSubtitle(file, false);
        if (progress != null) {
          return progress;
        }
        String extension = null;
        if (!StringUtils.isEmpty(doc.fileName)) {
          extension = U.getExtension(doc.fileName);
        }
        if (StringUtils.isEmpty(extension) && !StringUtils.isEmpty(doc.mimeType)) {
          extension = TGMimeType.extensionForMimeType(doc.mimeType);
        }
        if (BuildConfig.THEME_FILE_EXTENSION.equalsIgnoreCase(extension)) {
          if (init && !StringUtils.isEmpty(title) && title.toLowerCase(Locale.ROOT).endsWith("." + BuildConfig.THEME_FILE_EXTENSION)) {
            title = title.substring(0, title.length() - 1 - BuildConfig.THEME_FILE_EXTENSION.length());
          }
          return Lang.getString(R.string.ThemeFile, Strings.buildSize(file.expectedSize));
        }
        if (!StringUtils.isEmpty(extension) && extension.length() <= 7) {
          if (init && !StringUtils.isEmpty(title)) {
            String suffix = "." + extension;
            int end = title.length() - suffix.length();
            if (end >= 0 && title.regionMatches(true, end, suffix, 0, suffix.length())) {
              title = title.substring(0, end);
            }
          }
          extension = extension.toUpperCase(Locale.ROOT);
          return Lang.getString(R.string.format_fileSizeAndExtension, Strings.buildSize(file.expectedSize), extension);
        }
        return Strings.buildSize(file.expectedSize);
      }
    } else if (voice != null) {
      // (user 2026-12-10, the reference: «00:07»): two digits of minutes
      if (isPlaying) {
        return tgx101VoiceDuration(playSeconds);
      }
      return tgx101VoiceDuration(voice.duration);
    } else if (audio != null) {
      TdApi.File file = audio.audio;
      String progress = buildProgressSubtitle(file, false);
      return progress != null ? progress : tgx101MusicPerformer(audio);
    }
    return null;
  }

  private ImageFile createFullPreview () {
    if (fullPreview == null) {
      if (doc != null) {
        mayBeTransparent = TGMimeType.isTransparentImageMimeType(doc.mimeType);
        fullPreview = createFullPreview(context.tdlib(), doc);
        if (fullPreview != null) fullPreview.setSize(tgx101PreviewDecodeSize());
      } else if (audio != null && TD.isFileLoaded(audio.audio) && (audio.albumCoverThumbnail == null || preview == null || Math.max(audio.albumCoverThumbnail.width, audio.albumCoverThumbnail.height) < 90)) {
        fullPreview = new ImageMp3File(audio.audio.local.path);
        fullPreview.setSize(Screen.dp(80f, 2f));
        fullPreview.setScaleType(ImageFile.CENTER_CROP);
      }
    }
    return fullPreview;
  }

  public boolean onLocaleChange () {
    return !progress.isLoading() && setSubtitle(buildSubtitle());
  }

  private int lastPreviewLeft, lastPreviewTop, lastPreviewRight, lastPreviewBottom;

  private int lastMaxWidth;

  private void layoutSize () {
    int maxWidth = lastMaxWidth - getPreviewOffset() - tgx101PlaySize();
    if (maxWidth <= 0) {
      return;
    }
    final float oldWidth = sizeWidth;
    trimSubtitle(maxWidth);
    if (sizeWidth != oldWidth && oldWidth != 0) {
      context.buildBubble(false);
    }
  }

  public void requestContent (ImageReceiver receiver) {
    if (hasPreview) {
      if ((doc != null && TD.isFileLoaded(doc.document) && TGMimeType.isImageMimeType(doc.mimeType)) ||
        (audio != null && TD.isFileLoaded(audio.audio))) {
        // receiver.setBounds(startX, startY, startX + getPreviewSize(), startY + getPreviewSize());
        receiver.requestFile(createFullPreview());
      } else {
        receiver.requestFile(null);
      }
    } else {
      receiver.requestFile(null);
    }
  }

  private int getTitleWidth () {
    return trimmedTitle != null ? trimmedTitle.getWidth() : 0;
  }

  private int getSubtitleWidth () {
    return trimmedSubtitle != null ? trimmedSubtitle.getWidth() : 0;
  }

  public int getWidth () {
    int contentWidth = tgx101PlaySize() + getPreviewOffset();
    if (waveform != null) {
      contentWidth += waveform.getWidth() + tgx101SideDurationWidth() + transcribeButtonSpace();
    } else {
      contentWidth += Math.max(getTitleWidth(), sizeWidth) + Screen.dp(tgx101HasDots() ? TGX101_DOTS_SPACE : 6f);
      if (doc != null && context.useBubbles() && lastMaxWidth > 0) {
        // TGx101 (user 2026-12-02 13:36 «почему пузыри опять разных размеров???», the reference side by side): in bubbles every
        // document is one width — the name's field is fixed, a long name takes two lines and ends with «…»
        contentWidth = Math.min(lastMaxWidth, tgx101PlaySize() + getPreviewOffset() + tgx101BubbleTitleMax() + Screen.dp(tgx101HasDots() ? TGX101_DOTS_SPACE : 6f));
      } else if (tgx101HasDots() && !context.useBubbles() && lastMaxWidth > contentWidth) {
        // TGx101 (user 2026-10-30, channel «100 с чем-то книг»: «длина их должна быть одной»): without bubbles music and files take the
        // whole width — the ⋮ of each stands in one place, not after its name; in bubbles they keep their content's width (user 2026-11-12)
        contentWidth = lastMaxWidth;
      }
    }
    return contentWidth;
  }

  public int getHeight () {
    return (tgx101TwoRowVoice() ? Screen.dp(TGX101_VOICE_HEIGHT) : audio != null ? Screen.dp(TGX101_MUSIC_HEIGHT) + tgx101TitleExtraHeight() : getDocHeight());
  }

  // TGx101: room for ⋮ to the right of a document's name; extra height when the name takes two lines
  private static final float TGX101_DOTS_SPACE = 20f;
  // TGx101: the widest a document's name gets in a bubble before it wraps (user 2026-11-12)
  // (2026-12-02, measured on the reference: its file bubbles take ~75 % of the screen, ours up to ~82 %) 200 → 176
  private static final float TGX101_BUBBLE_TITLE_MAX = 176f;

  private int tgx101TitleExtraHeight () {
    if (waveform != null || trimmedTitle == null || trimmedTitle.getLineCount() <= 1) return 0;
    return trimmedTitle.getHeight() - trimmedTitle.getLineHeight(0);
  }

  private boolean loadCaught;
  private ViewParent seekCaught;
  private float seekStartX, desiredSeek;
  private long seekDesireTime;
  private boolean isSeeking;
  private boolean disallowBoundTouch;

  public void setDisallowBoundTouch () {
    disallowBoundTouch = true;
  }

  private static final float TGX101_SEEK_SWIPE_DP = 16f;

  private void dropSeek () {
    if (seekCaught != null) {
      seekCaught.requestDisallowInterceptTouchEvent(false);
      seekCaught = null;
      isSeeking = false;
      if (audio != null) {
        tgx101HoldKnob(false);
        tgx101UpdateMusicTime();
      }
      context.invalidate();
    }
  }

  public boolean onTouchEvent (View view, MotionEvent event) {
    int startX = lastStartX;
    int startY = lastStartY;

    if (tgx101CancelTouch(view, event)) {
      return true;
    }
    if (progress.onTouchEvent(view, event)) {
      return true;
    }
    if (disallowBoundTouch) {
      return false;
    }

    float x = event.getX();
    float y = event.getY();

    // TGx101: the "A" transcription button
    if (hasTranscribeButton()) {
      switch (event.getAction()) {
        case MotionEvent.ACTION_DOWN: {
          transcribeCaught = false;
          float bx = transcribeButtonCenterX(startX), by = tgx101MarkAxis(startY); // where it is drawn
          float touchRadius = Screen.dp(TRANSCRIBE_BUTTON_SIZE / 2f + 8f);
          if (Math.abs(x - bx) <= touchRadius && Math.abs(y - by) <= touchRadius) {
            transcribeCaught = true;
            return true;
          }
          break;
        }
        case MotionEvent.ACTION_MOVE:
          if (transcribeCaught) return true;
          break;
        case MotionEvent.ACTION_UP:
          if (transcribeCaught) {
            transcribeCaught = false;
            context.performClickSoundFeedback();
            ((TGMessageFile) context).onTranscribeButtonClick(message.id);
            return true;
          }
          break;
        case MotionEvent.ACTION_CANCEL:
          if (transcribeCaught) {
            transcribeCaught = false;
            return true;
          }
          break;
      }
    }

    switch (event.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        clearTouch();
        if (tgx101IsOnSlider(x, y)) {
          seekStartX = x;
          seekStartY = y;
          seekCaught = view.getParent();
          if (seekCaught != null) {
            seekCaught.requestDisallowInterceptTouchEvent(true);
            return true;
          }
        }
        if (waveform != null && isPlaying && playDuration > 0 && playPosition >= 0) {
          int radius = Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS);
          int waveformLeft = startX + tgx101PlaySize() + getPreviewOffset();
          if (tgx101TwoRowVoice()) radius = Screen.dp(TGX101_VOICE_HEIGHT) / 2; // not over the transcription
          int cy = startY + radius;
          if (y >= cy - radius && y <= cy + radius && x >= waveformLeft && x <= waveformLeft + waveform.getWidth()) {
            seekStartX = x;
            seekCaught = view.getParent();
            if (seekCaught != null) {
              seekCaught.requestDisallowInterceptTouchEvent(true);
              return true;
            }
            return false;
          }
        }
        if (title == null && subtitle == null) {
          return false;
        }
        float bound = progress.getRadius() * 1.6f;
        float cx = progress.centerX();
        float cy = progress.centerY();

        if (x >= cx - bound && x <= startX + tgx101PlaySize() + getPreviewOffset() + Math.max(Math.max(getTitleWidth(), sizeWidth), waveform != null ? waveform.getWidth() : 0) + bound && y >= cy - bound && y <= cy + bound) {
          loadCaught = true;
        }
        return loadCaught;
      }
      case MotionEvent.ACTION_MOVE: {
        if (!(loadCaught || seekCaught != null))
          return false;
        if (waveform != null) {
          if (seekCaught != null && !isSeeking && Math.abs(seekStartX - x) >= TGX101_SEEK_SWIPE_DP * Screen.density()) { // a clear swipe, a shaky tap still plays
            isSeeking = true;
            seekStartX = x;
          }
          if (isSeeking) {
            int waveformLeft = startX + tgx101PlaySize() + getPreviewOffset();
            int waveformWidth = waveform.getWidth();
            float seek = MathUtils.clamp((x - waveformLeft) / (float) waveformWidth);
            boolean needInvalidate = desiredSeek == -1 || (int) ((float) waveformWidth * seek) != (int) ((float) waveformWidth * desiredSeek);
            desiredSeek = seek;
            // (user 2026-11-05) the seconds follow the finger
            setSubtitle(Strings.buildDuration(U.calculateRemainingSeconds((long) ((double) playDuration * seek))));
            if (needInvalidate) {
              context.invalidate();
            }
          }
          return seekCaught != null;
        }
        if (audio != null && seekCaught != null) {
          float dx = Math.abs(seekStartX - x), dy = Math.abs(seekStartY - y);
          if (!isSeeking && dy > dx && dy >= Screen.dp(8f)) {
            dropSeek(); // the list is being scrolled
            return false;
          }
          if (!isSeeking && dx >= Screen.dp(8f)) {
            isSeeking = true;
            tgx101HoldKnob(true);
          }
          if (isSeeking) {
            desiredSeek = TdlibManager.instance().audio().getMaxSeek(playDuration, tgx101SliderSeek(x));
            tgx101UpdateMusicTime();
            context.invalidate();
          }
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (!(loadCaught || seekCaught != null))
          return false;
        // (user 2026-11-05 «одинарный должен снимать с паузы, положение только по свайпу»): a tap on the wave is the play button
        final boolean tgx101WaveTap = seekCaught != null && !isSeeking && (waveform != null || audio != null);
        if (isSeeking && desiredSeek != -1 && isPlaying && playDuration > 0) {
          seekDesireTime = SystemClock.uptimeMillis();
          final long position = (long) ((double) playDuration * desiredSeek);
          TdlibManager.instance().audio().seekTo(position, playDuration);
          // on pause the player tells nothing until it plays
          playPosition = position;
          playSeconds = U.calculateRemainingSeconds(position);
          if (audio != null) {
            tgx101MusicPosSec = position / 1000L;
            tgx101PosAt = 0; // stands there until the player's next word
          }
        }
        dropSeek();
        if (waveform != null) setSubtitle(buildSubtitle());
        if ((loadCaught || tgx101WaveTap) && progress.performClick(view)) {
          context.performClickSoundFeedback();
        }

        clearTouch();
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (!(loadCaught || seekCaught != null))
          return false;
        dropSeek();
        clearTouch();
        break;
      }
    }

    return loadCaught || seekCaught != null;
  }

  public void clearTouch () {
    loadCaught = false;
  }

  /** TGx101: this component took the current touch (file tap, seek, transcription button) */
  public boolean isTouchCaught () {
    return loadCaught || seekCaught != null || transcribeCaught;
  }

  // TGx101: "A" button next to a voice message, starts the background transcription or hides/shows it

  private static final float TGX101_A_GAP = 12f; // the wave to «→A» (user 2026-12-22, mockup «3а»: it stood too close; 4 before)
  private static final float TRANSCRIBE_BUTTON_SIZE = 30f, TRANSCRIBE_BUTTON_HEIGHT = 22f; // (user 2026-12-10, the reference: smaller) // a rounded square, like Telegram Web
  private boolean transcribeCaught;

  /** TGx101 (user 2026-10-06, variant 2): a voice message in two even rows — the waveform on top, the duration (and
   *  the unread dot) under it on the left, the time on the right of the same row; «A» centred next to the play button */
  public boolean tgx101IsTwoRowVoice () {
    return waveform != null && tgx101TwoRowVoice();
  }

  private boolean tgx101TwoRowVoice () {
    return hasTranscribeButton();
  }

  // TGx101 (user 2026-10-06 «всё должно быть оцентровано, как в официальном Telegram»): a lower block, so the bubble time
  // (drawn about 4 dp above the block's bottom) shares the duration's row, and the 38 dp button is centred on both rows
  private static final float TGX101_VOICE_HEIGHT = 50f; // (user 2026-12-31, «вернуть в прежний размер, мелковаты»): the bubble 70, ▶ 46 again; 58 and 40 for half a day // user 2026-10-06 18:32: «Официальный с круглой А» (mockup variant 4) // measured on the 0.1.487 screenshot: the bubble adds ~7 dp above and ~14 dp under the time

  /** TGx101 (user 2026-10-24 «голосовые очень крупные», his screenshot): the wave no longer spreads over the whole bubble —
   * ~110 dp for a short note, growing a little with the length up to ~160 dp at a minute */
  private int tgx101WaveMaxWidth () {
    // (approved «Г1», user 2026-10-27 «все голосовые одного размера, какой бы длины ни были»): one wave width for every
    // voice note — the bubble comes out ~240 dp (46 play + 12 + wave + 38 «A» + the bubble's paddings); without the «A»
    // the wave takes its room, so the bubble stays the same
    return Screen.dp(119f) + (hasTranscribeButton() ? 0 : transcribeButtonSpace0()); // 120 + the wider gap: the bubble's width stays
  }

  private static String tgx101VoiceDuration (long seconds) {
    if (seconds >= 3600) return Strings.buildDuration(seconds);
    return String.format(java.util.Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
  }

  private static int transcribeButtonSpace0 () {
    return Screen.dp(TRANSCRIBE_BUTTON_SIZE + 12f);
  }

  /** TGx101 (user 2026-12-22, mockup «3а»: «букву А, саму полосу и play подровнять под одну ось»): the line that ▶, the
   *  wave and «→A» are centred on — ▶'s own centre. The duration under the wave, the time and the ticks stay where they were */
  private int tgx101VoiceAxis (int startY) {
    return startY + (Screen.dp(TGX101_VOICE_HEIGHT) - tgx101PlaySize()) / 2 + tgx101PlaySize() / 2;
  }

  /** (user 2026-12-31 «время снизу справа», mockup 1 «→А над временем»): two rows, both centred on ▶ together — the wave with
   *  «→A» on top, the duration and the time under them; this is the upper row's middle */
  private int tgx101MarkAxis (int startY) {
    return tgx101VoiceAxis(startY) - Screen.dp(7.5f);
  }

  /** Play button size: 38 dp in the two-row voice layout (mockup «Голосовое-кнопка-плей»), the stock 50 dp otherwise */
  private int tgx101PlaySize () {
    return tgx101TwoRowVoice() ? Screen.dp(46f) : getPreviewSize(); // user: «кнопку плэй можешь увеличить назад», mockup «Официальный с круглой А»
  }

  /** Width the duration takes in the side column (moved under the waveform in the two-row layout) */
  private int tgx101SideDurationWidth () {
    return tgx101TwoRowVoice() ? 0 : (int) sizeWidth + Screen.dp(12f);
  }

  private boolean hasTranscribeButton () {
    return waveform != null && message != null && context instanceof TGMessageFile && message.content instanceof TdApi.MessageVoiceNote;
  }

  private int transcribeButtonSpace () {
    return hasTranscribeButton() ? Screen.dp(TRANSCRIBE_BUTTON_SIZE + TGX101_A_GAP) : 0;
  }

  private float transcribeButtonCenterX (int startX) {
    float x = startX + tgx101PlaySize() + getPreviewOffset() + waveform.getWidth() + tgx101SideDurationWidth() + Screen.dp(TGX101_A_GAP) + Screen.dp(TRANSCRIBE_BUTTON_SIZE / 2f);
    // (user screenshot 2026-10-27 21:03, as the official app): with the transcription the bubble is wider — «A» keeps
    // to its right edge, not right after the wave
    if (tgx101ContentWidth > getWidth()) x += tgx101ContentWidth - getWidth();
    return x;
  }

  private int tgx101ContentWidth;
  private int tgx101WaveBase; // the wave's own width, before it runs on under a wide transcription

  /** the width the message gives this file (wider than the file itself under a long transcription) */
  public void tgx101SetContentWidth (int width) {
    this.tgx101ContentWidth = width;
    // (user 2026-10-28 10:29, screenshot 10:28): under a shown transcription the bubble is wider — the wave runs on to
    // the «A» at its right edge, as in a collapsed one, not stopping halfway
    // (user 2026-11-03, screenshots next to another client: «голосовые нужно сделать уже»): every voice keeps the one
    // width of «Г1» — a shown transcription wraps inside it (TGMessageFile), so the wave no longer runs on under it
    if (false && waveform != null && tgx101WaveBase > 0) {
      int widthWithBase = tgx101PlaySize() + getPreviewOffset() + tgx101WaveBase + tgx101SideDurationWidth() + transcribeButtonSpace(); // the voice's own width (getWidth takes the whole width now)
      int target = tgx101WaveBase + Math.max(0, width - widthWithBase);
      if (target != waveform.getWidth()) waveform.layout(target);
    }
  }

  private me.vkryl.android.animator.BoolAnimator tgx101ShownAnimator;

  private static final android.graphics.Path tgx101MarkPath = new android.graphics.Path();
  private static final android.graphics.Paint tgx101MarkStroke = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

  /**
   * The «→A» of the transcribe buttons (user 2026-11-04 15:33 «буква и стрелка выглядят плохо, не оцентровано»): as one string the
   * arrow glyph sat off the letter's middle — the arrow is drawn, and both stand on the exact centre by the letter's real outline
   */
  static void tgx101DrawTranscribeMark (Canvas c, float cx, float cy, int color) {
    // (user 2026-11-10 «в кнопке 3 точки по-прежнему? не годится»): the button keeps its «→A» while the text is on its way —
    // the hopping dots stand where the text will be
    // (user 2026-12-29 «подведи их под единый дизайн… сделай её более современной»): the letter isn't a font's any more, it is
    // drawn with the arrow's own round line, one sign on the voice messages and the round videos
    float arrow = Screen.dp(7.5f), gap = Screen.dp(3f), head = Screen.dp(2.75f);
    float width = Screen.dp(9f), height = Screen.dp(10f);
    float left = cx - (arrow + gap + width) / 2f, right = left + arrow;
    float foot = right + gap, top = cy - height / 2f, bottom = cy + height / 2f, middle = foot + width / 2f;
    float bar = top + height * .66f, inset = width / 2f * (1f - .66f);
    tgx101MarkStroke.setStyle(android.graphics.Paint.Style.STROKE);
    tgx101MarkStroke.setStrokeWidth(Screen.dp(1.75f));
    tgx101MarkStroke.setStrokeCap(android.graphics.Paint.Cap.ROUND);
    tgx101MarkStroke.setStrokeJoin(android.graphics.Paint.Join.ROUND);
    tgx101MarkStroke.setColor(color);
    // one path: where its lines meet, a see-through colour isn't laid twice
    tgx101MarkPath.rewind();
    tgx101MarkPath.moveTo(left, cy);
    tgx101MarkPath.lineTo(right, cy);
    tgx101MarkPath.moveTo(right - head, cy - head);
    tgx101MarkPath.lineTo(right, cy);
    tgx101MarkPath.lineTo(right - head, cy + head);
    tgx101MarkPath.moveTo(foot, bottom);
    tgx101MarkPath.lineTo(middle, top);
    tgx101MarkPath.lineTo(foot + width, bottom);
    tgx101MarkPath.moveTo(foot + inset, bar);
    tgx101MarkPath.lineTo(foot + width - inset, bar);
    c.drawPath(tgx101MarkPath, tgx101MarkStroke);
  }

  private static double tgx101Luminance (int color) {
    double[] ch = {android.graphics.Color.red(color) / 255.0, android.graphics.Color.green(color) / 255.0, android.graphics.Color.blue(color) / 255.0};
    for (int i = 0; i < 3; i++) ch[i] = ch[i] <= .03928 ? ch[i] / 12.92 : Math.pow((ch[i] + .055) / 1.055, 2.4);
    return .2126 * ch[0] + .7152 * ch[1] + .0722 * ch[2];
  }

  private static double tgx101Contrast (int a, int b) {
    double la = tgx101Luminance(a), lb = tgx101Luminance(b);
    return (Math.max(la, lb) + .05) / (Math.min(la, lb) + .05);
  }

  /** {@code color}, moved towards {@code towards} just enough to stand out from {@code background} (contrast ≥ 3) */
  static int tgx101Readable (int color, int background, int towards) {
    color = ColorUtils.compositeColor(background, color | 0xff000000);
    for (int step = 0; step <= 10; step++) {
      int candidate = ColorUtils.fromToArgb(color, towards | 0xff000000, step / 10f);
      if (tgx101Contrast(candidate, background) >= 3.0) return candidate;
    }
    return towards | 0xff000000;
  }

  private void drawTranscribeButton (Canvas c, float cx, float cy, boolean outgoing, float alpha) {
    Tgx101Transcription.Result result = Tgx101Transcription.get(context.tdlib(), message);
    boolean shown = result != null && !result.collapsed && result.state != Tgx101Transcription.STATE_ERROR;
    int active = Theme.getColor(outgoing ? ColorId.bubbleOut_waveformActive : ColorId.waveformActive);
    if (!outgoing) {
      // user 2026-12-16 16:25 «почему у собеседника кнопка А сливается?»: in Night Deep, Night Blue, Twilight, Night Violet,
      // Graphite and Moss waveformActive is nearly the incoming bubble (contrast 1.5–1.8) — lighten it towards the text
      // until it reads (≥ 3), the themes where it already does keep their colour
      int background = Theme.getColor(context.useBubbles() ? ColorId.bubbleIn_background : ColorId.filling);
      active = tgx101Readable(active, background, Theme.getColor(context.useBubbles() ? ColorId.bubbleIn_text : ColorId.text));
    }
    int inactive = Theme.getColor(outgoing ? ColorId.bubbleOut_waveformInactive : ColorId.waveformInactive);
    float halfW = Screen.dp(TRANSCRIBE_BUTTON_SIZE / 2f), halfH = Screen.dp(TRANSCRIBE_BUTTON_HEIGHT / 2f);
    // user 2026-10-06 18:46 «кнопка перевод в текст не читается» (dark themes: inactive ≈ active) — a light tint of the
    // waveform colour under a full-colour «A», like the bars themselves on the bubble
    // user 2026-10-07 (mockup «Голосовое-как-Web» А, «в кнопке расшифровки убери стрелку»): a rounded square with a lone «A»
    // (user 2026-11-04 14:42, video «так же должно быть и у нас»): one light plate all the time; «→A» turns into the arrow that
    // folds the text back while it is shown
    android.graphics.RectF r = Paints.getRectF();
    r.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
    c.drawRoundRect(r, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(ColorUtils.alphaColor(alpha * (Theme.isDark() ? .3f : .18f), active)));
    if (tgx101ShownAnimator == null) {
      tgx101ShownAnimator = new me.vkryl.android.animator.BoolAnimator(0, (id, factor, fraction, callee) -> context.invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L, shown);
    }
    tgx101ShownAnimator.setValue(shown, context.needAnimateChanges());
    float shownFactor = tgx101ShownAnimator.getFloatValue();
    int textColor = Theme.getColor(outgoing ? ColorId.bubbleOut_text : (context.useBubbles() ? ColorId.bubbleIn_text : ColorId.text));
    // (user 2026-12-29 «буква невзрачная… чуть-чуть цвет темы, не такую яркую, как кнопка»): ▶'s colour, a little held back
    int plate = Theme.getColor(context.useBubbles() ? (outgoing ? ColorId.bubbleOut_background : ColorId.bubbleIn_background) : ColorId.filling);
    int letter = tgx101Readable(ColorUtils.alphaColor(.75f, Theme.getColor(outgoing ? ColorId.bubbleOut_file : ColorId.file)), plate, textColor);
    if (shownFactor < 1f) {
      tgx101DrawTranscribeMark(c, cx, cy, ColorUtils.alphaColor(alpha * (1f - shownFactor), letter));
    }
    if (shownFactor > 0f) {
      android.graphics.drawable.Drawable arrow = org.thunderdog.challegram.tool.Drawables.get(R.drawable.baseline_keyboard_arrow_up_24);
      android.graphics.Paint arrowPaint = Paints.getPorterDuffPaint(letter);
      arrowPaint.setAlpha((int) (255 * alpha * shownFactor));
      org.thunderdog.challegram.tool.Drawables.draw(c, arrow, cx - arrow.getMinimumWidth() / 2f, cy - arrow.getMinimumHeight() / 2f, arrowPaint);
      arrowPaint.setAlpha(255);
    }
  }

  // private static final boolean USE_ROUND_SMOOTHING = false;

  /** TGx101 (user 2026-11-21, the reference «Файлы тоже такого же плана. Квадратные»): a file's picture is a rounded square */
  private static final float TGX101_PREVIEW_RADIUS = 8f;

  public int getContentRadius (int defaultValue) {
    return hasPreview ? tgx101PreviewRadius() : defaultValue;
  }

  public void requestPreview (DoubleImageReceiver receiver) {
    if (hasPreview) {
      receiver.requestFile(miniThumbnail, preview);
    } else {
      receiver.clear();
    }
  }

  private int lastStartX, lastStartY;

  public MediaViewThumbLocation getMediaThumbLocation (View view, int viewTop, int viewBottom, int top) {
    if (hasPreview) {
      MediaViewThumbLocation thumbLocation = new MediaViewThumbLocation();
      thumbLocation.setNoBounce();

      final int previewSize = getPreviewSize();

      int actualTop = lastStartY + viewTop;
      int actualBottom = (view.getMeasuredHeight() - (lastStartY + previewSize)) + viewBottom;

      thumbLocation.set(lastStartX, lastStartY + top, lastStartX + previewSize, lastStartY + previewSize + top);
      thumbLocation.setClip(0, actualTop < 0 ? -actualTop : 0, 0, actualBottom < 0 ? -actualBottom : 0);
      thumbLocation.setRoundings(tgx101PreviewRadius());

      return thumbLocation;
    }
    return null;
  }

  public <T extends View & DrawableProvider> void draw (T view, Canvas c, int startX, int startY, Receiver preview, Receiver receiver, @ColorInt int backgroundColor, int contentReplaceColor, float alpha, float checkFactor) {
    // TGx101 (user 2026-11-21 «превью файла и названия не оцентрованы, фото выше — название ниже»): with a name on two
    // lines the picture stands in the middle of the name and size, not at their top
    final int textStartY;
    if (doc != null) {
      textStartY = startY + (getDocHeight() - Screen.dp(TGX101_ROW_SIZE) - tgx101TitleExtraHeight()) / 2;
      startY += (getDocHeight() - getPreviewSize()) / 2;
    } else {
      textStartY = startY;
      startY += tgx101TitleExtraHeight() / 2;
    }
    this.lastStartX = startX;
    this.lastStartY = startY;

    final int previewSize = getPreviewSize();
    preview.setBounds(startX, startY, startX + previewSize, startY + previewSize);
    if (checkFactor != 0f) {
      c.save();
      float scale = 1f - .1f * checkFactor;
      c.scale(scale, scale, preview.centerX(), preview.centerY());
    }

    if (hasPreview) {
      /*int padding = USE_ROUND_SMOOTHING && path != null ? Screen.dp(1f) : 0;
      if (path != null) {
        layoutPath(startX - padding, startY - padding, startX + previewSize + padding, startY + previewSize + padding);
        ViewSupport.clipPath(c, path);
      }*/
      preview.setPaintAlpha(alpha);
      receiver.setPaintAlpha(alpha);
      if (mayBeTransparent) {
        android.graphics.RectF r = Paints.getRectF();
        r.set(startX, startY, startX + previewSize, startY + previewSize);
        c.drawRoundRect(r, tgx101PreviewRadius(), tgx101PreviewRadius(), Paints.fillingPaint(ColorUtils.alphaColor(alpha, Color.WHITE)));
      }
      DrawAlgorithms.drawReceiver(c, preview, receiver, true, true, startX, startY, startX + previewSize, startY + previewSize);
      receiver.restorePaintAlpha();
      preview.restorePaintAlpha();
      /*ViewSupport.restoreClipPath(c, path);
      if (USE_ROUND_SMOOTHING && path != null && backgroundColor != 0) {
        c.drawCircle(startX + previewSize / 2, startY + previewSize / 2, previewSize / 2 + padding, Paints.strokeBigPaint(backgroundColor));
      }*/
    }

    progress.setRequestedAlpha(alpha);
    if (tgx101TwoRowVoice()) { // TGx101 (user 2026-10-06 «голосовое 38»): a smaller play button, centred on the two rows
      int top = startY + (Screen.dp(TGX101_VOICE_HEIGHT) - tgx101PlaySize()) / 2; // centred on the whole bubble, not only on the block
      progress.setBounds(startX, top, startX + tgx101PlaySize(), top + tgx101PlaySize());
    } else {
      progress.setBounds(startX, startY, startX + previewSize, startY + previewSize);
    }
    progress.draw(view, c);
    tgx101DrawCancel(c);

    if (checkFactor != 0f) {
      c.restore();
    }

    DrawAlgorithms.drawSimplestCheckBox(c, preview, checkFactor, contentReplaceColor);

    if (waveform == null) {
      int textLeft = startX + previewSize + getPreviewOffset();
      if (trimmedTitle != null) {
        // music: the name nearly level with the button's top and the rows spread as in the reference (measured on
        // its screenshot: the rows' centres at 0.20, 0.71 and 1.19 of the button)
        trimmedTitle.draw(c, textLeft, textLeft + trimmedTitle.getWidth(), 0, textStartY + Screen.dp(audio != null ? 1f : 6f), null, alpha);
      }
      float slider = tgx101SliderShown != null ? tgx101SliderShown.getFloatValue() : 0f;
      if (trimmedSubtitle != null && slider < 1f) {
        trimmedSubtitle.draw(c, textLeft, textLeft + trimmedSubtitle.getWidth(), 0, textStartY + Screen.dp(audio != null ? 25f : 27f) + tgx101TitleExtraHeight(), null, alpha * (1f - slider));
      }
      if (slider > 0f) {
        tgx101DrawSlider(c, alpha * slider);
      }
      if (audio != null && tgx101MusicTime != null) {
        tgx101MusicTime.draw(c, textLeft, textLeft + tgx101MusicTime.getWidth(), 0, textStartY + Screen.dp(TGX101_MUSIC_TIME_TOP) + tgx101TitleExtraHeight(), null, alpha);
      }
    } else {
      // TODO alpha parameter support for voice messages
      float seek;
      if (context.getChatId() != 0) {
        if (isPlaying) {
          seek = tgx101PlayedPart(true);
        } else {
          seek = context.isContentRead() ? 0f : 1f;
        }
      } else { // Chat Preview
        seek = .68f;
      }
      int waveformLeft = startX + tgx101PlaySize() + getPreviewOffset();
      int cy = startY + Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS);
      final boolean twoRows = tgx101TwoRowVoice();
      // user 2026-10-07 20:10 «секунды нужно подтянуть к полосе, выглядит куцо»: the Web-style bars stand on a line,
      // so they go lower — right above the duration — while «A» stays at the top right
      // (user 2026-12-10, the reference's screenshot 11:40): the wave's middle a little above ▶'s, level with «→A»
      int barsCy = twoRows ? tgx101VoiceAxis(startY) + Screen.dp(.5f) - waveform.getBaseOffset() : cy; // the cubes and the duration's row are centred together (2026-12-31) // (user 2026-12-22, mockup «3а»): on one line with ▶ and «→A»
      if (twoRows) waveform.setActiveColor(Theme.getColor(context.isOutgoingBubble() ? ColorId.bubbleOut_file : ColorId.file));
      waveform.setCubes(Settings.instance().tgx101VoiceCubes()); // the look was changed with this chat open
      waveform.draw(c, seek, waveformLeft, barsCy, isPlaying && TD.isSelfDestructTypeImmediately(message));
      boolean align = context.isOutgoingBubble();
      if (unreadFactor != 0f) {
        int cx = startX + Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS);
        int fileRadius = Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS);
        float innerRadius = Screen.dp(3f);
        float outerRadius = innerRadius + Screen.dp(2f);
        double radians = Math.toRadians(45f);
        float x = cx + (float) ((double) fileRadius * Math.sin(radians)) + Screen.dp(22f);
        float y = cy + (float) ((double) fileRadius * Math.cos(radians));
        if (twoRows) {
          // after the duration, on the bottom row
          x = waveformLeft + sizeWidth + Screen.dp(6f) + innerRadius;
          y = tgx101VoiceAxis(startY) + Screen.dp(12.5f);
        }

        // c.drawCircle(x, y, outerRadius * unreadFactor, Paints.fillingPaint(context.getContentReplaceColor()));
        c.drawCircle(x, y, innerRadius * unreadFactor, Paints.fillingPaint(ColorUtils.alphaColor(unreadFactor, Theme.getColor(twoRows ? (align ? ColorId.bubbleOut_file : ColorId.file) : align ? ColorId.bubbleOut_waveformActive : ColorId.waveformActive))));
      }
      if (trimmedSubtitle != null) {
        if (twoRows) {
          // (user 2026-12-31, as the official app) under the wave itself, above the time's line; on one line with it before
          trimmedSubtitle.draw(c, waveformLeft, waveformLeft + trimmedSubtitle.getWidth(), 0, tgx101VoiceAxis(startY) + Screen.dp(5.5f), null, alpha); // 8 dp from the wave (user 2026-12-31 «слишком близко к ней»; 6 before)
        } else {
          int textX = startX + previewSize + getPreviewOffset() + waveform.getWidth() + Screen.dp(12f);
          trimmedSubtitle.draw(c, textX, textX + trimmedSubtitle.getWidth(), 0, startY + Screen.dp(18f), null, alpha);
        }
      }
      if (hasTranscribeButton()) {
        // (user photo 2026-10-27 17:52 «кнопки на одном уровне»): «A» level with ▶ — both on the block's centre
        // (user 2026-10-28: «А визуально ниже, чем стрелка плэй» — its box ends on the wave's bottom line): 3 dp up
        drawTranscribeButton(c, transcribeButtonCenterX(startX), tgx101MarkAxis(startY), align, alpha); // (user 2026-12-31): level with the wave, the time is under it
      }
    }
  }

  private boolean setSubtitle (@Nullable String subtitle) {
    String measure = buildSubtitle(subtitle, false);
    if (!StringUtils.equalsOrBothEmpty(this.subtitle, subtitle) || !StringUtils.equalsOrBothEmpty(this.subtitleMeasure, measure)) {
      this.subtitle = subtitle;
      this.subtitleMeasure = measure;
      layoutSize();
      context.invalidate();
      return true;
    }
    return false;
  }

  public int getLastLineWidth () {
    if (waveform != null && tgx101TwoRowVoice()) {
      // the bottom row is only «0:04 ●» under the waveform — the bubble time fits on it, to the right
      return tgx101PlaySize() + getPreviewOffset() + (int) sizeWidth + Screen.dp(14f);
    }
    if (audio != null && tgx101MusicTime != null) {
      // the bottom row is only «0:00 / 5:34» — the bubble time fits on it, to the right, as in the reference
      return tgx101MusicTimeWidth + getPreviewSize() + getPreviewOffset();
    }
    return waveform != null ? TGMessage.BOTTOM_LINE_KEEP_WIDTH : (int) sizeWidth + getPreviewSize() + getPreviewOffset();
  }

  public void open () {
    if (doc != null) {
      progress.openFile(this.context.controller(), () ->
        UI.openFile(this.context.controller(), StringUtils.isEmpty(doc.fileName) ? null : doc.fileName, new File(doc.document.local.path), doc.mimeType, TD.getViewCount(this.context.getMessage().interactionInfo)));
      this.context.readContent();
    }
  }

  @Override
  public boolean onPlayPauseClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
    if (TD.isSelfDestructTypeImmediately(message)) {
      return DisposableMediaViewController.openMediaOrShowTooltip(view, this.context, (targetView, outRect) -> progress.toRect(outRect));
    }

    return false;
  }

  @Override
  public boolean onClick (FileProgressComponent context, View view, TdApi.File file, long messageId) {
    if (doc != null) {
      this.context.tdlib().ui().readCustomLanguage(this.context.controller(), doc, langPack ->
        this.context.controller().showOptions(Lang.getString(R.string.LanguageWarning), new int[] {R.id.btn_messageApplyLocalization, R.id.btn_open}, new String[] {Lang.getString(R.string.LanguageInstall), Lang.getString(R.string.Open)}, null, new int[] {R.drawable.baseline_language_24, R.drawable.baseline_open_in_browser_24}, (itemView, id) -> {
          if (id == R.id.btn_messageApplyLocalization) {
            this.context.tdlib().ui().showLanguageInstallPrompt(this.context.controller(), langPack, this.context.getMessage());
          } else if (id == R.id.btn_open) {
            open();
          }
          this.context.readContent();
          return true;
        }), this::open);
      return true;
    }
    return false;
  }

  @Override
  public void onPlayPause (int fileId, boolean isPlaying, boolean isUpdate) { }

  @Override
  public boolean needPlayProgress (int fileId) {
    return isVoice() || isAudio();
  }

  @Override
  public void onPlayProgress (int fileId, float progress, boolean isUpdate) {
    context.invalidate();
  }

  private boolean needProgress () {
    return waveform == null; // && (isAudio() || !context.useBubble());
  }

  @Override
  public void onStateChanged (TdApi.File file, @TdlibFilesManager.FileDownloadState int state) {
    if (state == TdlibFilesManager.STATE_DOWNLOADED_OR_UPLOADED) {
      tgx101PrefetchVideoSize();
    }
    if (needProgress()) {
      setSubtitle(buildSubtitle());
    }
  }

  @Override
  public void onProgress (TdApi.File file, float progress) {
    if (needProgress()) {
      setSubtitle(buildSubtitle());
    }
  }

  // STATIC

  // (user 2026-10-30 «музыка как и голосовые тоже разные, подведи под единый размер»): the play button of music and files
  // is the voice message's 46 dp, not the stock 50
  private static final float TGX101_ROW_SIZE = 46f;
  // (user 2026-12-23 «превьюшки тоже были крупнее», the reference side by side: 68 dp there): only a file with a picture, in
  // its own message — music, voice, files without a picture and the cards of links keep the 46 dp
  private static final float TGX101_BIG_PREVIEW = 68f;

  private boolean tgx101PreviewComing; // a picture being sent has none until it is sent: its place is kept, the row doesn't grow at the end

  public boolean tgx101BigPreview () {
    return doc != null && (hasPreview || tgx101PreviewComing) && context instanceof TGMessageFile;
  }

  /** the bubble's time beside the bigger picture: under the size of a one-line name, after the size of a two-line one;
   * -1: no room beside, a row of its own (the bubble is not widened for it) */
  public int tgx101TimeLineWidth (int timeWidth) {
    int start = getPreviewSize() + getPreviewOffset();
    int room = getWidth() - timeWidth;
    int shown = tgx101TitleExtraHeight() == 0 ? start : start + getSubtitleWidth();
    return shown <= room ? Math.min(room, Math.max(shown, getLastLineWidth())) : -1;
  }

  /** the name and the size, and the picture beside them: each stands in the middle of the taller one */
  private int getDocHeight () {
    return Math.max(getPreviewSize(), Screen.dp(TGX101_ROW_SIZE) + tgx101TitleExtraHeight());
  }

  private int getPreviewSize () {
    return Screen.dp(tgx101BigPreview() ? TGX101_BIG_PREVIEW : TGX101_ROW_SIZE);
  }

  private int tgx101PreviewRadius () {
    return Screen.dp(tgx101BigPreview() ? 10f : TGX101_PREVIEW_RADIUS);
  }

  /** the bigger picture takes its room from the name: the bubbles of all files stay one width (user 2026-12-02) */
  private int tgx101BubbleTitleMax () {
    return Screen.dp(TGX101_BUBBLE_TITLE_MAX) - (getPreviewSize() - Screen.dp(TGX101_ROW_SIZE));
  }

  /** the picture is decoded for the size it is shown at */
  private int tgx101PreviewDecodeSize () {
    return Math.max(Screen.dp(80f, 3f), getPreviewSize());
  }

  private static int getPreviewOffset () {
    return Screen.dp(12f);
  }

  public static ImageFile createFullPreview (Tdlib tdlib, TdApi.Document doc) {
    if (TGMimeType.isImageMimeType(doc.mimeType)) {
      ImageFile file = new ImageFile(tdlib, doc.document);
      file.setProbablyRotated();
      return createFullPreview(file, doc.mimeType);
    } else if (TGMimeType.isVideoMimeType(doc.mimeType)) {
      return createFullPreview(new ImageVideoThumbFile(tdlib, doc.document), doc.mimeType);
    }
    return null;
  }

  public static ImageFile createFullPreview (ImageFile preview, String mimeType) {
    preview.setSize(Screen.dp(80f, 3f));
    preview.setDecodeSquare(true);
    /*if (!"image/png".equals(mimeType)) {
      preview.setProbablyRotated();
    }*/
    preview.setNoBlur();
    preview.setScaleType(ImageFile.CENTER_CROP);
    return preview;
  }

  public static String getTitleFromMime (String mimeType) {
    String ext = TGMimeType.extensionForMimeType(mimeType);
    if (ext != null) {
      return ext.toUpperCase(Locale.ROOT) + " " + Lang.getString(R.string.File);
    }
    return mimeType;
  }

  @Nullable
  @Override
  public TdApi.File getFile () {
    return getFileProgress().getFile();
  }

  @Override
  public void performDestroy () {
    if (progress != null) {
      progress.performDestroy();
    }
  }

  // TGx101 (approved mockup «Кэш» 4, user 2026-10-30): while an audio plays it shows ▶/❚❚, not the loading ring with ✕ —
  // a file still loading as it plays couldn't be stopped. A small ✕ at the button's corner stops the loading (and the playing)
  private boolean tgx101CancelCaught;

  private boolean tgx101CancelShown () {
    if (!(isAudio() || isVoice()) || !isPlaying) return false;
    TdApi.File file = progress.getFile();
    return file != null && file.local != null && !file.local.isDownloadingCompleted && file.local.isDownloadingActive;
  }

  private float tgx101CancelX () {
    return progress.centerX() + progress.getRadius() * .78f;
  }

  private float tgx101CancelY () {
    return progress.centerY() - progress.getRadius() * .78f;
  }

  private void tgx101DrawCancel (Canvas c) {
    if (!tgx101CancelShown()) return;
    float cx = tgx101CancelX(), cy = tgx101CancelY(), r = Screen.dp(9f), d = Screen.dp(3.2f);
    c.drawCircle(cx, cy, r + Screen.dp(1.5f), Paints.fillingPaint(Theme.getColor(context.isOutgoingBubble() ? ColorId.bubbleOut_background : ColorId.filling)));
    c.drawCircle(cx, cy, r, Paints.fillingPaint(Theme.getColor(ColorId.textNegative)));
    android.graphics.Paint stroke = Paints.getProgressPaint(0xffffffff, Screen.dp(1.6f));
    c.drawLine(cx - d, cy - d, cx + d, cy + d, stroke);
    c.drawLine(cx - d, cy + d, cx + d, cy - d, stroke);
  }

  private boolean tgx101CancelTouch (View view, MotionEvent event) {
    switch (event.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        tgx101CancelCaught = false;
        if (!tgx101CancelShown()) return false;
        float slop = Screen.dp(16f);
        if (Math.abs(event.getX() - tgx101CancelX()) <= slop && Math.abs(event.getY() - tgx101CancelY()) <= slop) {
          tgx101CancelCaught = true;
          return true;
        }
        return false;
      }
      case MotionEvent.ACTION_MOVE:
        return tgx101CancelCaught;
      case MotionEvent.ACTION_UP: {
        if (!tgx101CancelCaught) return false;
        tgx101CancelCaught = false;
        TdApi.File file = progress.getFile();
        if (file != null) {
          context.performClickSoundFeedback();
          TdlibManager.instance().player().stopPlaybackIfPlaying(file.id);
          context.tdlib().files().cancelDownloadOrUploadFile(file, false, true);
          context.invalidate();
        }
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        boolean caught = tgx101CancelCaught;
        tgx101CancelCaught = false;
        return caught;
      }
    }
    return false;
  }
}
