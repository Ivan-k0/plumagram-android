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
package org.thunderdog.challegram.filegen;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.video.old.Mp4Movie;
import org.thunderdog.challegram.video.old.Mp4OutputImpl;
import org.thunderdog.challegram.video.old.Track;

import java.io.File;
import java.nio.ByteBuffer;

/**
 * TGx101 (user 2026-11-28 «видео уходит сразу, без подготовки, как в эталоне»): an MP4 written so that what is already
 * written never changes — the samples go into short mdat boxes, each closed (its size known) before the next one
 * starts, and the moov goes at the end. TDLib may then upload the closed part while the rest is still being compressed
 * (it uploads a growing prefix and never takes back a part it sent). It is the same writer round videos are recorded
 * with, and they are uploaded the same way while recording.
 */
@RequiresApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
public final class Tgx101StreamMp4 {
  public interface Listener {
    /** bytes from the start of the file that are final — may be uploaded */
    void onFinishedBytes (long bytesCount);
  }

  private static final int[] AAC_SAMPLE_RATES = {96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050, 16000, 12000, 11025, 8000, 7350};

  /** why such a track can't be written here (the usual muxer takes the video then), or null if it can */
  public static @Nullable String whyNot (MediaFormat format, boolean isAudio) {
    String mime = format.getString(MediaFormat.KEY_MIME);
    if (isAudio) {
      if (!"audio/mp4a-latm".equals(mime))
        return "audio " + mime;
      if (!format.containsKey(MediaFormat.KEY_SAMPLE_RATE) || !format.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
        return "audio without rate or channels";
      int rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
      boolean knownRate = false;
      for (int r : AAC_SAMPLE_RATES) {
        if (r == rate) {
          knownRate = true;
          break;
        }
      }
      if (!knownRate)
        return "audio rate " + rate;
      // The writer describes the audio as AAC-LC: other kinds (HE-AAC…) would be played wrong
      ByteBuffer csd = format.getByteBuffer("csd-0");
      if (csd != null && csd.remaining() > 0) {
        int objectType = (csd.get(csd.position()) & 0xff) >> 3;
        if (objectType != 2)
          return "audio object type " + objectType;
      }
      return null;
    } else {
      if (!"video/avc".equals(mime))
        return "video " + mime;
      if (!format.containsKey(MediaFormat.KEY_WIDTH) || !format.containsKey(MediaFormat.KEY_HEIGHT) || format.getInteger(MediaFormat.KEY_WIDTH) <= 0 || format.getInteger(MediaFormat.KEY_HEIGHT) <= 0)
        return "video without size";
      ByteBuffer sps = format.getByteBuffer("csd-0"), pps = format.getByteBuffer("csd-1");
      if (sps == null || pps == null || sps.remaining() <= 4 || pps.remaining() <= 4)
        return "video without SPS/PPS";
      return null;
    }
  }

  /** an SPS or PPS with a 4-byte start code, as the writer wants it */
  public static ByteBuffer withStartCode (byte[] nal) {
    int skip = 0;
    if (nal.length >= 4 && nal[0] == 0 && nal[1] == 0 && nal[2] == 0 && nal[3] == 1) {
      skip = 4;
    } else if (nal.length >= 3 && nal[0] == 0 && nal[1] == 0 && nal[2] == 1) {
      skip = 3;
    }
    ByteBuffer b = ByteBuffer.allocate(4 + nal.length - skip);
    b.put(new byte[] {0, 0, 0, 1});
    b.put(nal, skip, nal.length - skip);
    b.flip();
    return b;
  }

  /** marks a video format so the writer takes the profile and level from its SPS */
  public static void takeProfileFromSps (MediaFormat format) {
    format.setInteger(Track.KEY_TGX101_PROFILE_FROM_SPS, 1);
  }

  private final String path;
  private final Listener listener;
  private final Mp4Movie movie = new Mp4Movie();
  private final java.util.ArrayList<MediaFormat> formats = new java.util.ArrayList<>();
  private final java.util.ArrayList<Boolean> audio = new java.util.ArrayList<>();
  private int[] trackIndexes;
  private Mp4OutputImpl output;
  private ByteBuffer scratch;
  private final MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
  private long reportedBytes;

  public Tgx101StreamMp4 (String path, Listener listener) {
    this.path = path;
    this.listener = listener;
  }

  public int addTrack (MediaFormat format, boolean isAudio) {
    if (output != null)
      throw new IllegalStateException();
    if (!isAudio) {
      movie.setSize(format.getInteger(MediaFormat.KEY_WIDTH), format.getInteger(MediaFormat.KEY_HEIGHT));
    }
    formats.add(format);
    audio.add(isAudio);
    return formats.size() - 1;
  }

  public void setRotation (int degrees) {
    movie.setRotation(((degrees % 360) + 360) % 360);
  }

  public boolean isStarted () {
    return output != null;
  }

  private void start () throws Exception {
    movie.setCacheFile(new File(path));
    output = new Mp4OutputImpl().createMovie(movie);
    trackIndexes = new int[formats.size()];
    for (int i = 0; i < formats.size(); i++) {
      trackIndexes[i] = output.addTrack(formats.get(i), audio.get(i));
    }
  }

  public void writeSample (int trackIndex, ByteBuffer data, long presentationTimeUs, boolean isKeyFrame) throws Exception {
    if (output == null) {
      start();
    }
    ByteBuffer buffer;
    int size;
    if (!audio.get(trackIndex) && hasStartCode(data, data.position(), data.limit())) {
      buffer = toLengthPrefixed(data);
      size = buffer.remaining();
    } else {
      buffer = data;
      size = data.remaining();
    }
    if (size <= 0)
      return;
    bufferInfo.set(buffer.position(), size, presentationTimeUs, isKeyFrame ? MediaCodec.BUFFER_FLAG_SYNC_FRAME : 0);
    if (output.writeSampleData(trackIndexes[trackIndex], buffer, bufferInfo, false)) {
      long finished = output.getFinishedSize();
      if (finished > reportedBytes) {
        reportedBytes = finished;
        listener.onFinishedBytes(finished);
      }
    }
  }

  public void close () throws Exception {
    if (output == null) {
      if (formats.isEmpty())
        return;
      start();
    }
    output.finishMovie();
  }

  // H.264 samples come with start codes (Annex B): the MP4 wants each NAL unit with its 4-byte length instead

  private static boolean hasStartCode (ByteBuffer b, int from, int to) {
    return startCodeLength(b, from, to) > 0;
  }

  private static int startCodeLength (ByteBuffer b, int at, int to) {
    if (at + 3 <= to && b.get(at) == 0 && b.get(at + 1) == 0) {
      if (b.get(at + 2) == 1)
        return 3;
      if (at + 4 <= to && b.get(at + 2) == 0 && b.get(at + 3) == 1)
        return 4;
    }
    return 0;
  }

  private ByteBuffer toLengthPrefixed (ByteBuffer data) {
    int from = data.position(), to = data.limit();
    // every NAL unit takes at least a 3-byte start code, which becomes a 4-byte length: at most a third more
    int capacity = (to - from) + (to - from) / 3 + 16;
    if (scratch == null || scratch.capacity() < capacity) {
      scratch = ByteBuffer.allocateDirect(Math.max(capacity, scratch != null ? scratch.capacity() * 3 / 2 : 0));
    }
    scratch.clear();
    int i = from;
    int nalStart = -1;
    while (i < to) {
      int code = startCodeLength(data, i, to);
      if (code > 0) {
        if (nalStart >= 0) {
          putNal(data, nalStart, i);
        }
        i += code;
        nalStart = i;
      } else {
        i++;
      }
    }
    if (nalStart >= 0) {
      putNal(data, nalStart, to);
    }
    scratch.flip();
    return scratch;
  }

  private void putNal (ByteBuffer data, int from, int to) {
    // A NAL unit's trailing zero bytes belong to the next start code
    while (to > from && data.get(to - 1) == 0) {
      to--;
    }
    int length = to - from;
    if (length <= 0)
      return;
    scratch.putInt(length);
    ByteBuffer nal = data.duplicate();
    nal.limit(to);
    nal.position(from);
    scratch.put(nal);
  }
}
