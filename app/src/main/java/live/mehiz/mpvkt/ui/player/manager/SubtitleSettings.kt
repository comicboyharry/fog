package live.mehiz.mpvkt.ui.player.manager

import androidx.core.graphics.toColorInt
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import live.mehiz.mpvkt.preferences.SubtitleJustification
import live.mehiz.mpvkt.preferences.SubtitlesPreferences
import live.mehiz.mpvkt.preferences.preference.deleteAndGet
import live.mehiz.mpvkt.ui.player.controls.components.panels.SubColorType
import live.mehiz.mpvkt.ui.player.controls.components.panels.SubtitlesBorderStyle
import live.mehiz.mpvkt.ui.player.controls.components.panels.toColorHexString
import live.mehiz.mpvkt.ui.player.mapState
import kotlin.math.roundToInt

@Suppress("TooManyFunctions")
class SubtitleSettings(
  private val mpv: MPV,
  private val preferences: SubtitlesPreferences,
  scope: CoroutineScope,
  private val asyncWriter: MpvAsyncPropertyWriter,
) {
  val bold: StateFlow<Boolean> = mpv.propFlow("sub-bold", preferences.bold.get())
  val italic: StateFlow<Boolean> = mpv.propFlow("sub-italic", preferences.italic.get())
  val justification: StateFlow<SubtitleJustification> = mpv.propFlow<String>("sub-justify")
    .mapState(scope, preferences.justification::get, SubtitleJustification::byValue)
  val font: StateFlow<String> = mpv.propFlow("sub-font", preferences.font.get())
  val fontSize: StateFlow<Int> = mpv.propFlow("sub-font-size", preferences.fontSize.get())
  val borderStyle: StateFlow<SubtitlesBorderStyle> = mpv.propFlow<String>("sub-border-style")
    .mapState(scope, preferences.borderStyle::get, SubtitlesBorderStyle::byValue)
  val borderSize: StateFlow<Int> = mpv.propFlow("sub-border-size", preferences.borderSize.get())
  val shadowOffset: StateFlow<Int> = mpv.propFlow("sub-shadow-offset", preferences.shadowOffset.get())

  // a choice, not a flag
  val overrideAss: StateFlow<Boolean> = mpv.propFlow<String>("sub-ass-override")
    .mapState(scope, preferences.overrideAssSubs::get) { it == "force" }
  val scale: StateFlow<Float> = mpv.propFlow("sub-scale", preferences.subScale.get())
  val position: StateFlow<Int> = mpv.propFlow("sub-pos", preferences.subPos.get())

  val colors: Map<SubColorType, StateFlow<Int>> = SubColorType.entries.associateWith { type ->
    mpv.propFlow<String>(type.property).mapState(scope, { type.preference(preferences).get() }) { it.toColorInt() }
  }

  val delayMs: StateFlow<Int> = mpv.propFlow<Double>("sub-delay")
    .mapState(scope, preferences.defaultSubDelay::get) { (it * 1000).roundToInt() }
  val secondaryDelayMs: StateFlow<Int> = mpv.propFlow<Double>("secondary-sub-delay")
    .mapState(scope, preferences.defaultSecondarySubDelay::get) { (it * 1000).roundToInt() }
  val speed: StateFlow<Double> = mpv.propFlow("sub-speed", preferences.defaultSubSpeed.get().toDouble())

  fun setBold(value: Boolean) {
    asyncWriter.setBoolean("sub-bold", value)
    asyncWriter.runOffMain { preferences.bold.set(value) }
  }

  fun setItalic(value: Boolean) {
    asyncWriter.setBoolean("sub-italic", value)
    asyncWriter.runOffMain { preferences.italic.set(value) }
  }

  fun setJustification(value: SubtitleJustification) {
    asyncWriter.setString("sub-justify", value.value)
    asyncWriter.runOffMain { preferences.justification.set(value) }
  }

  fun setFont(value: String) {
    asyncWriter.setString("sub-font", value)
    asyncWriter.runOffMain { preferences.font.set(value) }
  }

  fun setFontSize(value: Int, persist: Boolean = true) {
    asyncWriter.setInt("sub-font-size", value)
    if (persist) {
      asyncWriter.runOffMain { preferences.fontSize.set(value) }
    }
  }

  fun setBorderStyle(value: SubtitlesBorderStyle) {
    asyncWriter.setString("sub-border-style", value.value)
    asyncWriter.runOffMain { preferences.borderStyle.set(value) }
  }

  fun setBorderSize(value: Int, persist: Boolean = true) {
    asyncWriter.setInt("sub-border-size", value)
    if (persist) {
      asyncWriter.runOffMain { preferences.borderSize.set(value) }
    }
  }

  fun setShadowOffset(value: Int, persist: Boolean = true) {
    asyncWriter.setInt("sub-shadow-offset", value)
    if (persist) {
      asyncWriter.runOffMain { preferences.shadowOffset.set(value) }
    }
  }

  fun setColor(type: SubColorType, color: Int, persist: Boolean = true) {
    asyncWriter.setString(type.property, color.toColorHexString())
    if (persist) {
      asyncWriter.runOffMain { type.preference(preferences).set(color) }
    }
  }

  fun setOverrideAss(value: Boolean) {
    asyncWriter.setString("sub-ass-override", if (value) "force" else "scale")
    asyncWriter.runOffMain { preferences.overrideAssSubs.set(value) }
  }

  fun setScale(value: Float, persist: Boolean = true) {
    asyncWriter.setFloat("sub-scale", value)
    if (persist) {
      asyncWriter.runOffMain { preferences.subScale.set(value) }
    }
  }

  fun setPosition(value: Int, persist: Boolean = true) {
    asyncWriter.setInt("sub-pos", value)
    if (persist) {
      asyncWriter.runOffMain { preferences.subPos.set(value) }
    }
  }

  fun resetColor(type: SubColorType) {
    asyncWriter.runOffMain {
      asyncWriter.setString(type.property, type.preference(preferences).deleteAndGet().toColorHexString())
    }
  }

  fun resetTypography() {
    asyncWriter.runOffMain {
      asyncWriter.setBoolean("sub-bold", preferences.bold.deleteAndGet())
      asyncWriter.setBoolean("sub-italic", preferences.italic.deleteAndGet())
      asyncWriter.setBoolean("sub-ass-justify", preferences.overrideAssSubs.deleteAndGet())
      asyncWriter.setString("sub-justify", preferences.justification.deleteAndGet().value)
      asyncWriter.setString("sub-font", preferences.font.deleteAndGet())
      asyncWriter.setInt("sub-font-size", preferences.fontSize.deleteAndGet())
      asyncWriter.setInt("sub-border-size", preferences.borderSize.deleteAndGet())
      asyncWriter.setInt("sub-shadow-offset", preferences.shadowOffset.deleteAndGet())
      asyncWriter.setString("sub-border-style", preferences.borderStyle.deleteAndGet().value)
    }
  }

  fun resetMisc() {
    asyncWriter.runOffMain {
      asyncWriter.setInt("sub-pos", preferences.subPos.deleteAndGet())
      asyncWriter.setFloat("sub-scale", preferences.subScale.deleteAndGet())
      preferences.overrideAssSubs.delete()
      asyncWriter.setString("sub-ass-override", "scale")
    }
  }

  fun setDelay(ms: Int) {
    asyncWriter.setDouble("sub-delay", ms / 1000.0)
  }

  fun setSecondaryDelay(ms: Int) {
    asyncWriter.setDouble("secondary-sub-delay", ms / 1000.0)
  }

  fun setSpeed(value: Double) {
    asyncWriter.setDouble("sub-speed", value)
  }

  fun saveDelaysAsDefault() {
    asyncWriter.runOffMain {
      preferences.defaultSubDelay.set(delayMs.value)
      preferences.defaultSecondarySubDelay.set(secondaryDelayMs.value)
    }
  }

  fun resetTiming() {
    setDelay(preferences.defaultSubDelay.get())
    setSecondaryDelay(preferences.defaultSecondarySubDelay.get())
    setSpeed(preferences.defaultSubSpeed.get().toDouble())
  }
}
