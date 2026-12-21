package live.mehiz.mpvkt.ui.player.manager

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.prop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import live.mehiz.mpvkt.ui.theme.DefaultFogSliderConfig
import java.util.concurrent.ConcurrentHashMap

sealed interface MpvPropValue {
  @JvmInline value class StringVal(val value: String) : MpvPropValue

  @JvmInline value class IntVal(val value: Int) : MpvPropValue

  @JvmInline value class FloatVal(val value: Float) : MpvPropValue

  @JvmInline value class DoubleVal(val value: Double) : MpvPropValue

  @JvmInline value class BoolVal(val value: Boolean) : MpvPropValue
}

data class SeekRequest(
  val position: Int,
  val precise: Boolean,
)

data class VideoTransform(
  val zoom: Double,
  val panX: Double,
  val panY: Double,
)

/**
 * Off-main-thread coalescing pipeline for high-frequency `libmpv` property writes.
 *
 * Sliders and continuous gestures push updates into per-property [MutableStateFlow]s (lock-free,
 * O(1), zero JNI on the Main thread). Collectors running on [Dispatchers.Default] send the leading
 * value immediately, throttle by ~16–24 ms, and always flush the latest trailing value so final
 * drag positions are never dropped and thumbs stay locked to 120Hz touch input.
 */
class MpvAsyncPropertyWriter(
  private val mpv: MPV,
  private val scope: CoroutineScope,
  private val defaultThrottleMs: Long = DefaultFogSliderConfig.debounceMs,
  private val seekThrottleMs: Long = DefaultFogSliderConfig.seekThrottleMs,
  private val transformThrottleMs: Long = DefaultFogSliderConfig.transformThrottleMs,
) {
  private val channels = ConcurrentHashMap<String, ThrottledPropertyChannel>()
  private val seekFlow = MutableStateFlow<SeekRequest?>(null)
  private val transformFlow = MutableStateFlow<VideoTransform?>(null)

  init {
    scope.launch(Dispatchers.Default) {
      seekFlow.collect {
        var next = seekFlow.getAndUpdate { null }
        while (next != null) {
          val req = next
          runCatching {
            mpv.command("seek", req.position.toString(), if (req.precise) "absolute" else "absolute+keyframes")
          }
          if (seekThrottleMs > 0L) delay(seekThrottleMs)
          next = seekFlow.getAndUpdate { null }
        }
      }
    }

    scope.launch(Dispatchers.Default) {
      transformFlow.collect {
        var next = transformFlow.getAndUpdate { null }
        while (next != null) {
          val t = next
          runCatching {
            mpv.prop("video-zoom", t.zoom)
            mpv.prop("video-pan-x", t.panX)
            mpv.prop("video-pan-y", t.panY)
          }
          if (transformThrottleMs > 0L) delay(transformThrottleMs)
          next = transformFlow.getAndUpdate { null }
        }
      }
    }
  }

  fun setString(property: String, value: String) = submit(property, MpvPropValue.StringVal(value))

  fun setInt(property: String, value: Int) = submit(property, MpvPropValue.IntVal(value))

  fun setFloat(property: String, value: Float) = submit(property, MpvPropValue.FloatVal(value))

  fun setDouble(property: String, value: Double) = submit(property, MpvPropValue.DoubleVal(value))

  fun setBoolean(property: String, value: Boolean) = submit(property, MpvPropValue.BoolVal(value))

  fun submit(property: String, value: MpvPropValue) {
    val channel = channels.computeIfAbsent(property) { key ->
      ThrottledPropertyChannel(
        name = key,
        mpv = mpv,
        throttleMs = defaultThrottleMs,
        scope = scope,
      )
    }
    channel.submit(value)
  }

  fun submitSeek(position: Int, precise: Boolean) {
    seekFlow.value = SeekRequest(position = position, precise = precise)
  }

  fun submitVideoTransform(zoom: Double, panX: Double, panY: Double) {
    transformFlow.value = VideoTransform(
      zoom = zoom.coerceIn(-0.5, 3.0),
      panX = panX.coerceIn(-1.0, 1.0),
      panY = panY.coerceIn(-1.0, 1.0),
    )
  }

  fun runOffMain(block: () -> Unit) {
    scope.launch(Dispatchers.Default) {
      runCatching(block)
    }
  }

  private class ThrottledPropertyChannel(
    private val name: String,
    private val mpv: MPV,
    private val throttleMs: Long,
    scope: CoroutineScope,
  ) {
    private val pending = MutableStateFlow<MpvPropValue?>(null)

    init {
      scope.launch(Dispatchers.Default) {
        pending.collect {
          var next = pending.getAndUpdate { null }
          while (next != null) {
            applyToMpv(mpv, name, next)
            if (throttleMs > 0L) delay(throttleMs)
            next = pending.getAndUpdate { null }
          }
        }
      }
    }

    fun submit(value: MpvPropValue) {
      pending.value = value
    }

    private fun applyToMpv(mpv: MPV, property: String, value: MpvPropValue) {
      runCatching {
        when (value) {
          is MpvPropValue.StringVal -> mpv.prop(property, value.value)
          is MpvPropValue.IntVal -> mpv.prop(property, value.value)
          is MpvPropValue.FloatVal -> mpv.prop(property, value.value)
          is MpvPropValue.DoubleVal -> mpv.prop(property, value.value)
          is MpvPropValue.BoolVal -> mpv.prop(property, value.value)
        }
      }
    }
  }
}
