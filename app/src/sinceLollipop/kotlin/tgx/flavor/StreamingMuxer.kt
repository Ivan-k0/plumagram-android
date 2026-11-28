@file:JvmName("StreamingMuxer")

package tgx.flavor

import android.media.MediaFormat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.container.Mp4OrientationData
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Muxer
import androidx.media3.muxer.MuxerException
import androidx.media3.transformer.DefaultMuxer
import androidx.media3.transformer.Transformer
import com.google.common.collect.ImmutableList
import me.vkryl.core.lambda.RunnableData
import org.thunderdog.challegram.filegen.Tgx101StreamMp4
import java.nio.ByteBuffer

/**
 * TGx101 (user 2026-11-28 «видео уходит сразу, без подготовки»): the compressed video is written by [Tgx101StreamMp4],
 * whose written part never changes, so TDLib uploads it while the compression goes on. A track it can't describe
 * (HE-AAC, no SPS…) — the usual muxer writes the whole file as before, [onFallback] says why.
 */
fun installStreamingMuxer(builder: Transformer.Builder, listener: Tgx101StreamMp4.Listener, onFallback: RunnableData<String>): Boolean {
  builder.setMuxerFactory(StreamingMuxerFactory(listener, onFallback))
  return true
}

private class StreamingMuxerFactory(
  private val listener: Tgx101StreamMp4.Listener,
  private val onFallback: RunnableData<String>
) : Muxer.Factory {
  override fun create(path: String): Muxer = TgxStreamingMuxer(path, listener, onFallback)

  override fun getSupportedSampleMimeTypes(trackType: Int): ImmutableList<String> = when (trackType) {
    C.TRACK_TYPE_VIDEO -> ImmutableList.of(MimeTypes.VIDEO_H264)
    C.TRACK_TYPE_AUDIO -> ImmutableList.of(MimeTypes.AUDIO_AAC)
    else -> ImmutableList.of()
  }
}

private class TgxStreamingMuxer(
  private val path: String,
  private val listener: Tgx101StreamMp4.Listener,
  private val onFallback: RunnableData<String>
) : Muxer {
  private val formats = ArrayList<Format>()
  private val metadata = ArrayList<Metadata.Entry>()
  private var started = false
  private var stream: Tgx101StreamMp4? = null
  private var delegate: Muxer? = null
  private var delegateIds = IntArray(0)
  private var rotation = 0

  override fun addTrack(format: Format): Int {
    if (started) throw MuxerException("Track added after the samples", IllegalStateException())
    formats.add(format)
    if (MimeTypes.isVideo(format.sampleMimeType) && format.rotationDegrees != 0) {
      rotation = format.rotationDegrees
    }
    return formats.size - 1
  }

  private fun isAudio(format: Format) = MimeTypes.isAudio(format.sampleMimeType)

  private fun toMediaFormat(format: Format): MediaFormat {
    return if (isAudio(format)) {
      MediaFormat.createAudioFormat(format.sampleMimeType ?: "", format.sampleRate, format.channelCount).also {
        if (format.initializationData.isNotEmpty()) {
          it.setByteBuffer("csd-0", ByteBuffer.wrap(format.initializationData[0]))
        }
      }
    } else {
      MediaFormat.createVideoFormat(format.sampleMimeType ?: "", format.width, format.height).also {
        if (format.initializationData.size >= 2) {
          it.setByteBuffer("csd-0", Tgx101StreamMp4.withStartCode(format.initializationData[0]))
          it.setByteBuffer("csd-1", Tgx101StreamMp4.withStartCode(format.initializationData[1]))
        }
        Tgx101StreamMp4.takeProfileFromSps(it)
      }
    }
  }

  private fun start() {
    started = true
    val mediaFormats = formats.map { toMediaFormat(it) }
    var reason: String? = null
    for (i in formats.indices) {
      reason = Tgx101StreamMp4.whyNot(mediaFormats[i], isAudio(formats[i]))
      if (reason != null) break
    }
    if (reason == null && formats.none { !isAudio(it) }) {
      reason = "no video track"
    }
    if (reason == null) {
      val s = Tgx101StreamMp4(path, listener)
      for (i in formats.indices) {
        s.addTrack(mediaFormats[i], isAudio(formats[i]))
      }
      s.setRotation(rotation)
      stream = s
    } else {
      onFallback.runWithData(reason)
      val d = DefaultMuxer.Factory().create(path)
      delegateIds = IntArray(formats.size) { d.addTrack(formats[it]) }
      for (entry in metadata) {
        d.addMetadataEntry(entry)
      }
      delegate = d
    }
  }

  override fun writeSampleData(trackId: Int, data: ByteBuffer, bufferInfo: BufferInfo) {
    try {
      if (!started) start()
      val s = stream
      if (s != null) {
        s.writeSample(trackId, data, bufferInfo.presentationTimeUs, (bufferInfo.flags and C.BUFFER_FLAG_KEY_FRAME) != 0)
      } else {
        delegate!!.writeSampleData(delegateIds[trackId], data, bufferInfo)
      }
    } catch (e: MuxerException) {
      throw e
    } catch (t: Throwable) {
      throw MuxerException("Failed to write a sample", t)
    }
  }

  override fun addMetadataEntry(entry: Metadata.Entry) {
    if (entry is Mp4OrientationData) {
      // the rotation may come as metadata instead of the format's rotationDegrees
      if (!started) rotation = entry.orientation
      else if (stream?.isStarted == false) stream?.setRotation(entry.orientation)
    }
    val d = delegate
    if (d != null) d.addMetadataEntry(entry) else metadata.add(entry)
  }

  override fun close() {
    try {
      if (!started) {
        if (formats.isEmpty()) return
        start()
      }
      val s = stream
      if (s != null) s.close() else delegate?.close()
    } catch (e: MuxerException) {
      throw e
    } catch (t: Throwable) {
      throw MuxerException("Failed to finish the video", t)
    }
  }
}
