package live.mehiz.mpvkt.ui.player.manager

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.prop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import live.mehiz.mpvkt.ui.theme.DefaultFogSliderConfig
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

private const val FLOAT_EPSILON = 1e-4

private fun valuesEqual(a: MpvPropValue, b: MpvPropValue): Boolean = when {
  a is MpvPropValue.IntVal && b is MpvPropValue.IntVal -> a.value == b.value
  a is MpvPropValue.StringVal && b is MpvPropValue.StringVal -> a.value == b.value
  a is MpvPropValue.BoolVal && b is MpvPropValue.BoolVal -> a.value == b.value
  a is MpvPropValue.FloatVal && b is MpvPropValue.FloatVal -> abs(a.value - b.value) <= FLOAT_EPSILON
  a is MpvPropValue.DoubleVal && b is MpvPropValue.DoubleVal -> abs(a.value - b.value) <= FLOAT_EPSILON
  else -> false
}

private fun transformsEqual(a: VideoTransform, b: VideoTransform): Boolean =
  abs(a.zoom - b.zoom) <= FLOAT_EPSILON &&
    abs(a.panX - b.panX) <= FLOAT_EPSILON &&
    abs(a.panY - b.panY) <= FLOAT_EPSILON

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
  val epoch: Long = 0L,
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
 * value immediately, throttle by ~16–24 ms, skip no-op duplicate writes, and always flush the
 * latest trailing value so final drag positions are never dropped and thumbs stay locked to 120Hz
 * touch input.
 */
class MpvAsyncPropertyWriter(
  private val mpv: MPV,
  private val scope: CoroutineScope,
  private val defaultThrottleMs: Long = DefaultFogSliderConfig.debounceMs,
  private val seekThrottleMs: Long = DefaultFogSliderConfig.seekThrottleMs,
  private val transformThrottleMs: Long = DefaultFogSliderConfig.transformThrottleMs,
) {
  private val channels = ConcurrentHashMap<String, ThrottledPropertyChannel>()
  private val lastApplied = ConcurrentHashMap<String, MpvPropValue>()
  private val seekFlow = MutableStateFlow<SeekRequest?>(null)
  private val seekEpochAtomic = AtomicLong(0L)
  private val _seekEpoch = MutableStateFlow(0L)
  val seekEpoch: StateFlow<Long> = _seekEpoch.asStateFlow()
  private val transformFlow = MutableStateFlow<VideoTransform?>(null)

  @Volatile private var lastSeekPos: Int? = null
  @Volatile private var lastSeekPrecise: Boolean? = null
  @Volatile private var lastTransform: VideoTransform? = null
  @Volatile private var latestTransform: VideoTransform = VideoTransform(0.0, 0.0, 0.0)

  init {
    scope.launch(Dispatchers.Default) {
      seekFlow.collect {
        var next = seekFlow.getAndUpdate { null }
        while (next != null) {
          val req = next
          if (req.epoch == seekEpochAtomic.get() && (req.position != lastSeekPos || req.precise != lastSeekPrecise)) {
            runCatching {
              mpv.command("seek", req.position.toString(), if (req.precise) "absolute" else "absolute+keyframes")
            }.onSuccess {
              lastSeekPos = req.position
              lastSeekPrecise = req.precise
            }
            if (seekThrottleMs > 0L) delay(seekThrottleMs)
          }
          next = seekFlow.getAndUpdate { null }
        }
      }
    }

    scope.launch(Dispatchers.Default) {
      transformFlow.collect {
        var next = transformFlow.getAndUpdate { null }
        while (next != null) {
          val t = next
          val previous = lastTransform
          if (previous == null || !transformsEqual(previous, t)) {
            runCatching {
              mpv.prop("video-zoom", t.zoom)
              mpv.prop("video-pan-x", t.panX)
              mpv.prop("video-pan-y", t.panY)
            }.onSuccess {
              lastTransform = t
            }
            if (transformThrottleMs > 0L) delay(transformThrottleMs)
          }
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
        lastApplied = lastApplied,
        throttleMs = defaultThrottleMs,
        scope = scope,
      )
    }
    channel.submit(value)
  }

  fun submitSeek(position: Int, precise: Boolean) {
    seekFlow.value = SeekRequest(position = position, precise = precise, epoch = seekEpochAtomic.get())
  }

  /** Invalidates any queued scrub seek so stale drags cannot land after chapter/file jumps. */
  fun invalidatePendingSeeks() {
    val nextEpoch = seekEpochAtomic.incrementAndGet()
    _seekEpoch.value = nextEpoch
    seekFlow.value = null
    lastSeekPos = null
    lastSeekPrecise = null
  }

  fun submitVideoTransform(zoom: Double, panX: Double, panY: Double) {
    val clamped = VideoTransform(
      zoom = zoom.coerceIn(-0.5, 3.0),
      panX = panX.coerceIn(-1.0, 1.0),
      panY = panY.coerceIn(-1.0, 1.0),
    )
    latestTransform = clamped
    transformFlow.value = clamped
  }

  fun getVideoTransform(): VideoTransform = latestTransform

  fun submitCommand(vararg args: String) {
    val commandArgs = args.copyOf()
    scope.launch(Dispatchers.Default) {
      runCatching { mpv.command(*commandArgs) }
    }
  }

  fun resetDeduplication() {
    lastApplied.clear()
    invalidatePendingSeeks()
    lastTransform = null
    latestTransform = VideoTransform(0.0, 0.0, 0.0)
    transformFlow.value = null
  }

  fun invalidate(vararg properties: String) {
    properties.forEach { lastApplied.remove(it) }
  }

  fun runOffMain(block: () -> Unit) {
    scope.launch(Dispatchers.Default) {
      runCatching(block)
    }
  }

  private class ThrottledPropertyChannel(
    private val name: String,
    private val mpv: MPV,
    private val lastApplied: ConcurrentHashMap<String, MpvPropValue>,
    private val throttleMs: Long,
    scope: CoroutineScope,
  ) {
    private val pending = MutableStateFlow<MpvPropValue?>(null)

    init {
      scope.launch(Dispatchers.Default) {
        pending.collect {
          var next = pending.getAndUpdate { null }
          while (next != null) {
            val applied = applyToMpv(mpv, name, next)
            if (applied && throttleMs > 0L) delay(throttleMs)
            next = pending.getAndUpdate { null }
          }
        }
      }
    }

    fun submit(value: MpvPropValue) {
      pending.value = value
    }

    private fun applyToMpv(mpv: MPV, property: String, value: MpvPropValue): Boolean {
      val previous = lastApplied[property]
      if (previous != null && valuesEqual(previous, value)) return false
      var succeeded = false
      runCatching {
        when (value) {
          is MpvPropValue.StringVal -> mpv.prop(property, value.value)
          is MpvPropValue.IntVal -> mpv.prop(property, value.value)
          is MpvPropValue.FloatVal -> mpv.prop(property, value.value)
          is MpvPropValue.DoubleVal -> mpv.prop(property, value.value)
          is MpvPropValue.BoolVal -> mpv.prop(property, value.value)
        }
      }.onSuccess {
        lastApplied[property] = value
        succeeded = true
      }
      return succeeded
    }
  }
}
