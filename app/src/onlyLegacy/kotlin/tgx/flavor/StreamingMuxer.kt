@file:JvmName("StreamingMuxer")

package tgx.flavor

import androidx.media3.transformer.Transformer
import me.vkryl.core.lambda.RunnableData
import org.thunderdog.challegram.filegen.Tgx101StreamMp4

/** TGx101: the Android 4 build's media3 has another muxer interface — the video is written whole, as before */
@Suppress("UNUSED_PARAMETER")
fun installStreamingMuxer(builder: Transformer.Builder, listener: Tgx101StreamMp4.Listener, onFallback: RunnableData<String>): Boolean = false
