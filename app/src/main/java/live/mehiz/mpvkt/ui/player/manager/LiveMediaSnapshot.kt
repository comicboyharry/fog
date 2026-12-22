package live.mehiz.mpvkt.ui.player.manager

import androidx.compose.runtime.Immutable
import `is`.xyz.mpv.MPV
import live.mehiz.mpvkt.ui.player.TrackNode
import live.mehiz.mpvkt.ui.player.formatVideoSignalBadge

/**
 * Snapshot of active playback metadata queried directly from libmpv.
 * Used to enrich MediaInfoSheet live during playback (including network streams).
 */
@Immutable
data class LiveMediaSnapshot(
  val path: String = "",
  val title: String = "",
  val fileFormat: String = "",
  val fileSizeBytes: Long = 0L,
  val durationMs: Long = 0L,
  val positionMs: Long = 0L,
  val width: Int = 0,
  val height: Int = 0,
  val fps: Float = 0f,
  val videoCodec: String = "",
  val videoProfile: String = "",
  val pixelFormat: String = "",
  val bitDepth: Int = 0,
  val primaries: String = "",
  val transfer: String = "",
  val colormatrix: String = "",
  val hdrLabel: String = "",
  val videoBitrateBps: Long = 0L,
  val audioCodec: String = "",
  val audioChannels: Int = 0,
  val audioSampleRate: Int = 0,
  val audioBitrateBps: Long = 0L,
  val subtitleCount: Int = 0,
  val hasDolbyVision: Boolean = false,
  val hasAtmos: Boolean = false,
)

fun captureLiveMediaSnapshot(
  mpv: MPV,
  videoTracks: List<TrackNode> = emptyList(),
  audioTracks: List<TrackNode> = emptyList(),
  subtitleTracks: List<TrackNode> = emptyList(),
): LiveMediaSnapshot {
  if (!mpv.isInitialized) return LiveMediaSnapshot()

  val activeVideo = videoTracks.firstOrNull { it.isSelected } ?: videoTracks.firstOrNull()
  val activeAudio = audioTracks.firstOrNull { it.isSelected } ?: audioTracks.firstOrNull()

  val path = mpv.getPropertyString("path").orEmpty()
  val title = mpv.getPropertyString("media-title").orEmpty()
  val fileFormat = mpv.getPropertyString("file-format").orEmpty()
  val fileSize = mpv.getPropertyLong("file-size") ?: 0L
  val durationMs = ((mpv.getPropertyDouble("duration") ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
  val positionMs = ((mpv.getPropertyDouble("time-pos") ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)

  val width = mpv.getPropertyInt("video-params/w")
    ?: activeVideo?.demuxW?.toInt()
    ?: 0
  val height = mpv.getPropertyInt("video-params/h")
    ?: activeVideo?.demuxH?.toInt()
    ?: 0
  val fps = (
    mpv.getPropertyDouble("container-fps")
      ?: mpv.getPropertyDouble("estimated-vf-fps")
      ?: activeVideo?.demuxFps
      ?: 0.0
    ).toFloat()

  val videoCodec = mpv.getPropertyString("video-codec")
    ?: activeVideo?.codecDesc
    ?: activeVideo?.codec
    ?: ""
  val videoProfile = activeVideo?.codecProfile.orEmpty()
  val pixelFormat = mpv.getPropertyString("video-params/pixelformat").orEmpty()
  val bitDepth = inferBitDepth(pixelFormat)

  val primaries = mpv.getPropertyString("video-params/primaries").orEmpty()
  val transfer = mpv.getPropertyString("video-params/gamma").orEmpty()
  val colormatrix = mpv.getPropertyString("video-params/colormatrix").orEmpty()
  val hasDv = (activeVideo?.dolbyVisionProfile ?: 0L) > 0L ||
    colormatrix.equals("dolbyvision", ignoreCase = true) ||
    videoCodec.contains("dolby", ignoreCase = true)
  val hdrLabel = if (hasDv) {
    val profile = activeVideo?.dolbyVisionProfile?.takeIf { it > 0L }
    if (profile != null) "Dolby Vision Profile $profile" else "Dolby Vision"
  } else {
    formatVideoSignalBadge(primaries = primaries, transfer = transfer, colormatrix = colormatrix)
  }

  val videoBitrate = mpv.getPropertyLong("video-bitrate")
    ?: activeVideo?.demuxBitrate
    ?: 0L

  val audioCodecRaw = mpv.getPropertyString("audio-codec")
    ?: activeAudio?.codecDesc
    ?: activeAudio?.codec
    ?: ""
  val hasAtmos = audioCodecRaw.contains("atmos", ignoreCase = true) ||
    activeAudio?.title?.contains("atmos", ignoreCase = true) == true ||
    activeAudio?.codecProfile?.contains("atmos", ignoreCase = true) == true
  val audioChannels = mpv.getPropertyInt("audio-params/channel-count")
    ?: activeAudio?.demuxChannelCount?.toInt()
    ?: 0
  val audioSampleRate = mpv.getPropertyInt("audio-params/samplerate")
    ?: activeAudio?.demuxSampleRate?.toInt()
    ?: 0
  val audioBitrate = mpv.getPropertyLong("audio-bitrate")
    ?: activeAudio?.demuxBitrate
    ?: 0L

  return LiveMediaSnapshot(
    path = path,
    title = title,
    fileFormat = fileFormat,
    fileSizeBytes = fileSize,
    durationMs = durationMs,
    positionMs = positionMs,
    width = width,
    height = height,
    fps = fps,
    videoCodec = videoCodec,
    videoProfile = videoProfile,
    pixelFormat = pixelFormat,
    bitDepth = bitDepth,
    primaries = primaries,
    transfer = transfer,
    colormatrix = colormatrix,
    hdrLabel = hdrLabel,
    videoBitrateBps = videoBitrate,
    audioCodec = audioCodecRaw,
    audioChannels = audioChannels,
    audioSampleRate = audioSampleRate,
    audioBitrateBps = audioBitrate,
    subtitleCount = subtitleTracks.size,
    hasDolbyVision = hasDv,
    hasAtmos = hasAtmos,
  )
}

private fun inferBitDepth(pixelFormat: String): Int {
  val fmt = pixelFormat.lowercase()
  return when {
    fmt.contains("p12") || fmt.contains("12le") || fmt.contains("12be") -> 12
    fmt.contains("p10") || fmt.contains("10le") || fmt.contains("10be") || fmt == "p010" || fmt == "p010le" -> 10
    fmt.isNotBlank() -> 8
    else -> 0
  }
}
