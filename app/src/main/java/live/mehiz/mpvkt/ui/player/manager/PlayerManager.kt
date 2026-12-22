package live.mehiz.mpvkt.ui.player.manager

import android.content.Context
import `is`.xyz.mpv.MPV
import kotlinx.coroutines.CoroutineScope
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.di.AppGraph

class PlayerManager(private val mpv: MPV, context: Context, graph: AppGraph, scope: CoroutineScope) {
  val asyncWriter = MpvAsyncPropertyWriter(mpv, scope)
  val playback = PlaybackState(mpv, context, graph.playerPreferences, graph.json, scope, asyncWriter)
  val tracks = TracksState(mpv, context, graph.json, scope, asyncWriter)
  val subtitles = SubtitleSettings(mpv, graph.subtitlesPreferences, scope, asyncWriter)
  val audio = AudioSettings(mpv, context, graph.audioPreferences, scope, asyncWriter)
  val video = VideoSettings(
    mpv,
    graph.decoderPreferences,
    graph.advancedPreferences,
    graph.playerPreferences,
    scope,
    asyncWriter,
  )
  val lua = LuaManager(mpv, playback, graph.playerPreferences, scope)
  val thumbnailer = Thumbnailer(mpv, context, graph.decoderPreferences, scope)

  fun keypress(keyCode: String) {
    asyncWriter.submitCommand("keypress", keyCode)
  }

  fun runCustomButton(button: CustomButtonEntity, longPress: Boolean = false) {
    asyncWriter.submitCommand("script-message", "call_button_${button.id}" + if (longPress) "_long" else "")
  }

  fun getVideoTransform(): Triple<Double, Double, Double> = Triple(
    mpv.getPropertyDouble("video-zoom") ?: 0.0,
    mpv.getPropertyDouble("video-pan-x") ?: 0.0,
    mpv.getPropertyDouble("video-pan-y") ?: 0.0,
  )

  fun setVideoZoomAndPan(zoom: Double, panX: Double, panY: Double) {
    asyncWriter.submitVideoTransform(zoom, panX, panY)
  }
}
