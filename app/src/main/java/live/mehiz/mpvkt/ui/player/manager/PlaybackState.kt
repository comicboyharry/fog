package live.mehiz.mpvkt.ui.player.manager

import android.content.Context
import android.widget.Toast
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import `is`.xyz.mpv.prop
import `is`.xyz.mpv.propFlow
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.PlayerPreferences
import live.mehiz.mpvkt.preferences.preference.deleteAndGet
import live.mehiz.mpvkt.ui.player.ChapterNode
import live.mehiz.mpvkt.ui.player.mapState
import live.mehiz.mpvkt.ui.player.toObject
import kotlin.time.Duration.Companion.milliseconds

class PlaybackState(
  private val mpv: MPV,
  private val context: Context,
  private val preferences: PlayerPreferences,
  private val json: Json,
  private val scope: CoroutineScope,
  private val asyncWriter: MpvAsyncPropertyWriter,
) {
  val paused: StateFlow<Boolean> = mpv.propFlow("pause", true)
  val pausedForCache: StateFlow<Boolean> = mpv.propFlow("paused-for-cache", false)
  val position: StateFlow<Int> = mpv.propFlow("time-pos", 0)
  val duration: StateFlow<Int> = mpv.propFlow("duration", 0)
  val speed: StateFlow<Float> = mpv.propFlow("speed", preferences.defaultSpeed.get())
  val readAhead: StateFlow<Float> = mpv.propFlow("demuxer-cache-duration", 0f)
  val mediaTitle: StateFlow<String> = mpv.propFlow("media-title", "")
  val chapter: StateFlow<Int> = mpv.propFlow("chapter", 0)
  val chapters: StateFlow<ImmutableList<Segment>> = mpv.propFlow<MPVNode>("chapter-list")
    .mapState(scope, { persistentListOf() }) { node ->
      node.toObject<List<ChapterNode>>(json).map { it.toSegment() }.toImmutableList()
    }

  private val _abLoopA = MutableStateFlow<Double?>(null)
  val abLoopA: StateFlow<Double?> = _abLoopA.asStateFlow()

  private val _abLoopB = MutableStateFlow<Double?>(null)
  val abLoopB: StateFlow<Double?> = _abLoopB.asStateFlow()

  val abLoopLabel: StateFlow<String?> = combine(_abLoopA, _abLoopB) { a, b ->
    when {
      a != null && b != null -> "A-B ${Utils.prettyTime(a.toInt())}–${Utils.prettyTime(b.toInt())}"
      a != null -> "A: ${Utils.prettyTime(a.toInt())}"
      else -> null
    }
  }.stateIn(scope, SharingStarted.Eagerly, null)

  private val _sleepTimerEndOfVideo = MutableStateFlow(false)
  val sleepTimerEndOfVideo: StateFlow<Boolean> = _sleepTimerEndOfVideo.asStateFlow()

  init {
    mpv.eventFlow
      .onEach { (eventId, _) ->
        if (eventId == MPV.mpvEvent.MPV_EVENT_FILE_LOADED) {
          _abLoopA.value = null
          _abLoopB.value = null
        }
      }
      .launchIn(scope)

    combine(position, duration, _sleepTimerEndOfVideo, paused) { pos, dur, eofTimer, isPaused ->
      if (eofTimer && !isPaused && dur > 2 && pos >= dur - 1) {
        _sleepTimerEndOfVideo.value = false
        setPaused(true)
        Toast.makeText(context, context.getString(R.string.toast_sleep_timer_ended), Toast.LENGTH_SHORT).show()
      }
    }.launchIn(scope)
  }

  fun setPaused(paused: Boolean) {
    asyncWriter.runOffMain { mpv.prop("pause", paused) }
  }

  fun togglePause() {
    asyncWriter.submitCommand("cycle", "pause")
  }

  fun frameStep() {
    asyncWriter.submitCommand("frame-step")
  }

  fun frameBackStep() {
    asyncWriter.submitCommand("frame-back-step")
  }

  fun setAbLoopA(seconds: Double? = null) {
    asyncWriter.runOffMain {
      val value = (seconds ?: mpv.getPropertyDouble("time-pos"))?.coerceAtLeast(0.0) ?: return@runOffMain
      _abLoopA.value = value
      mpv.setPropertyDouble("ab-loop-a", value)
      val currentB = _abLoopB.value
      if (currentB != null && currentB <= value) {
        _abLoopB.value = null
        mpv.setPropertyString("ab-loop-b", "no")
      }
    }
  }

  fun setAbLoopB(seconds: Double? = null) {
    asyncWriter.runOffMain {
      val value = (seconds ?: mpv.getPropertyDouble("time-pos"))?.coerceAtLeast(0.0) ?: return@runOffMain
      val a = _abLoopA.value ?: return@runOffMain
      if (value <= a) {
        scope.launch {
          Toast.makeText(context, context.getString(R.string.power_ab_loop_b_after_a), Toast.LENGTH_SHORT).show()
        }
        return@runOffMain
      }
      _abLoopB.value = value
      mpv.setPropertyDouble("ab-loop-b", value)
    }
  }

  fun clearAbLoop() {
    _abLoopA.value = null
    _abLoopB.value = null
    asyncWriter.runOffMain {
      mpv.setPropertyString("ab-loop-a", "no")
      mpv.setPropertyString("ab-loop-b", "no")
    }
  }

  fun cycleAbLoop() {
    when {
      _abLoopA.value == null -> setAbLoopA()
      _abLoopB.value == null -> setAbLoopB()
      else -> clearAbLoop()
    }
  }

  fun seekBy(offset: Int, precise: Boolean = false) {
    asyncWriter.submitCommand("seek", offset.toString(), if (precise) "relative+exact" else "relative")
  }

  fun seekTo(position: Int, precise: Boolean = true) {
    val maxDuration = duration.value
    if (maxDuration <= 0 || position !in 0..maxDuration) return
    asyncWriter.submitSeek(position, precise)
  }

  fun seekToChapter(index: Int) {
    asyncWriter.invalidatePendingSeeks()
    asyncWriter.setInt("chapter", index)
    setPaused(false)
  }

  fun setSpeed(speed: Float) {
    asyncWriter.setFloat("speed", speed)
  }

  fun setDefaultSpeed(speed: Float) {
    asyncWriter.runOffMain { preferences.defaultSpeed.set(speed) }
  }

  fun resetSpeed() {
    asyncWriter.runOffMain {
      val defaultSpeed = preferences.defaultSpeed.deleteAndGet()
      setSpeed(defaultSpeed)
    }
  }

  private var speedBeforeHold: Float? = null

  fun holdSpeed(heldSpeed: Float) {
    if (speedBeforeHold != null || paused.value) return
    speedBeforeHold = speed.value
    setSpeed(heldSpeed)
  }

  fun releaseHeldSpeed() {
    setSpeed(speedBeforeHold ?: return)
    speedBeforeHold = null
  }

  private var timerJob: Job? = null
  private val _sleepTimerRemaining = MutableStateFlow(0)
  val sleepTimerRemaining = _sleepTimerRemaining.asStateFlow()

  fun startSleepTimer(seconds: Int) {
    timerJob?.cancel()
    _sleepTimerEndOfVideo.value = false
    _sleepTimerRemaining.value = seconds
    if (seconds < 1) return
    timerJob = scope.launch {
      for (time in seconds downTo 0) {
        _sleepTimerRemaining.value = time
        delay(1000.milliseconds)
      }
      setPaused(true)
      Toast.makeText(context, context.getString(R.string.toast_sleep_timer_ended), Toast.LENGTH_SHORT).show()
    }
  }

  fun startSleepTimerEndOfVideo() {
    timerJob?.cancel()
    _sleepTimerRemaining.value = 0
    _sleepTimerEndOfVideo.value = true
  }

  fun cancelSleepTimer() {
    timerJob?.cancel()
    _sleepTimerRemaining.value = 0
    _sleepTimerEndOfVideo.value = false
  }
}
