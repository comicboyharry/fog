package live.mehiz.mpvkt.ui.player.manager

import android.content.Context
import android.media.AudioManager
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import live.mehiz.mpvkt.preferences.AudioChannels
import live.mehiz.mpvkt.preferences.AudioPreferences
import live.mehiz.mpvkt.ui.player.mapState
import kotlin.math.roundToInt

class AudioSettings(
  private val mpv: MPV,
  context: Context,
  private val preferences: AudioPreferences,
  scope: CoroutineScope,
  private val asyncWriter: MpvAsyncPropertyWriter,
) {
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  val delayMs: StateFlow<Int> = mpv.propFlow<Double>("audio-delay")
    .mapState(scope, preferences.defaultAudioDelay::get) { (it * 1000).roundToInt() }

  val channels: StateFlow<AudioChannels> = preferences.audioChannels.stateIn(scope)

  val normalizeDownmix: StateFlow<Boolean> = preferences.normalizeDownmix.stateIn(scope)

  val pitchCorrection: StateFlow<Boolean> = combine(
    preferences.audioPitchCorrection.changes(),
    mpv.propFlow<Boolean>("audio-pitch-correction"),
  ) { preferred, current -> preferred || current == true }
    .stateIn(scope, SharingStarted.Eagerly, preferences.audioPitchCorrection.get())

  val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
  private val _streamVolume = MutableStateFlow(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
  val streamVolume = _streamVolume.asStateFlow()
  val mpvVolume: StateFlow<Int> = mpv.propFlow("volume", 100)
  private val maxMpvVolume: StateFlow<Int> = mpv.propFlow("volume-max", preferences.volumeBoostCap.get() + 100)
  private val boostCap: Int get() = (maxMpvVolume.value - 100).coerceAtLeast(0)

  fun changeVolumeBy(change: Int) {
    if (boostCap > 0 && streamVolume.value == maxVolume) {
      if (mpvVolume.value == 100 && change < 0) setStreamVolume(streamVolume.value + change)
      val boosted = (mpvVolume.value + change).coerceAtLeast(100)
      if (boosted in 100..boostCap + 100) {
        setMpvVolume(boosted)
        return
      }
    }
    setStreamVolume(streamVolume.value + change)
  }

  fun setStreamVolume(volume: Int) {
    val newVolume = volume.coerceIn(0..maxVolume)
    _streamVolume.value = newVolume
    asyncWriter.runOffMain {
      audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, 0)
    }
  }

  fun setMpvVolume(volume: Int) {
    asyncWriter.setInt("volume", volume)
  }

  fun refreshStreamVolume() {
    _streamVolume.value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).also {
      if (it < maxVolume) setMpvVolume(100)
    }
  }

  fun setDelay(ms: Int) {
    asyncWriter.setDouble("audio-delay", ms / 1000.0)
  }

  fun saveDelayAsDefault() {
    asyncWriter.runOffMain { preferences.defaultAudioDelay.set(delayMs.value) }
  }

  fun resetDelay() {
    setDelay(preferences.defaultAudioDelay.get())
  }

  fun setChannels(channels: AudioChannels) {
    // the two use different properties, clear the other one
    if (channels == AudioChannels.ReverseStereo) {
      asyncWriter.setString(AudioChannels.AutoSafe.property, AudioChannels.AutoSafe.value)
    } else {
      asyncWriter.setString(AudioChannels.ReverseStereo.property, "")
    }
    asyncWriter.setString(channels.property, channels.value)
    asyncWriter.runOffMain { preferences.audioChannels.set(channels) }
  }

  fun setPitchCorrection(enabled: Boolean) {
    asyncWriter.setBoolean("audio-pitch-correction", enabled)
    asyncWriter.runOffMain { preferences.audioPitchCorrection.set(enabled) }
  }

  fun setNormalizeDownmix(enabled: Boolean) {
    asyncWriter.setBoolean("audio-normalize-downmix", enabled)
    asyncWriter.runOffMain { preferences.normalizeDownmix.set(enabled) }
  }

  fun setVolumeBoostCap(cap: Int) {
    val clamped = cap.coerceIn(0, 200)
    val maxVolumePct = 100 + clamped
    asyncWriter.setInt("volume-max", maxVolumePct)
    asyncWriter.runOffMain { preferences.volumeBoostCap.set(clamped) }
    if (mpvVolume.value > maxVolumePct) {
      setMpvVolume(maxVolumePct)
    }
  }
}
