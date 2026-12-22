package live.mehiz.mpvkt.utils.media

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class BadgeCategory {
  HDR,
  VIDEO,
  AUDIO,
  BIT_DEPTH,
  CONTAINER,
}

@Immutable
@Serializable
data class CodecBadge(
  val label: String,
  val category: BadgeCategory,
)

@Immutable
data class CornerBadges(
  val resolution: String? = null,
  val hdr: String? = null,
  val audio: String? = null,
  val video: String? = null,
)

object CodecBadgeParser {

  private val cornerHdrPriority = listOf("DV", "HDR10+", "HDR10", "HLG")
  private val cornerAudioPriority = listOf("Atmos", "TrueHD", "DTS-HD", "DTS", "EAC3", "AC3", "FLAC", "Opus", "AAC")
  private val cornerVideoPriority = listOf("HEVC", "AV1", "VP9", "H.264")

  private val dvRegex = Regex(
    """(?:^|[\s._\-\[\(])(dovi|dv|dolby[\s._-]?vision)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val hdr10PlusRegex = Regex(
    """(?:^|[\s._\-\[\(])(hdr10\+|hdr10plus)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val hdr10Regex = Regex(
    """(?:^|[\s._\-\[\(])(hdr10|hdr)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val hlgRegex = Regex(
    """(?:^|[\s._\-\[\(])(hlg)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val bit12Regex = Regex(
    """(?:^|[\s._\-\[\(])(12[\s._-]?bit)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val bit10Regex = Regex(
    """(?:^|[\s._\-\[\(])(10[\s._-]?bit|hi10p?)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val atmosRegex = Regex(
    """(?:^|[\s._\-\[\(])(atmos)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val trueHdRegex = Regex(
    """(?:^|[\s._\-\[\(])(true[\s._-]?hd|thd)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val dtsHdRegex = Regex(
    """(?:^|[\s._\-\[\(])(dts[\s._-]?hd(?:[\s._-]?ma)?|dts[\s._-]?x)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val dtsRegex = Regex(
    """(?:^|[\s._\-\[\(])(dts)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val eac3Regex = Regex(
    """(?:^|[\s._\-\[\(])(e[\s._-]?ac[\s._-]?3|ddp|dd\+)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val ac3Regex = Regex(
    """(?:^|[\s._\-\[\(])(ac[\s._-]?3|dd5\.1|dd2\.0)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val flacRegex = Regex(
    """(?:^|[\s._\-\[\(])(flac)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val opusRegex = Regex(
    """(?:^|[\s._\-\[\(])(opus)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val aacRegex = Regex(
    """(?:^|[\s._\-\[\(])(aac)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )

  fun parse(
    info: MediaMetadataInfo,
    includeContainer: Boolean = false,
  ): List<CodecBadge> {
    val badges = mutableListOf<CodecBadge>()
    val added = mutableSetOf<String>()

    fun addBadge(label: String, category: BadgeCategory) {
      if (added.add(label)) {
        badges += CodecBadge(label = label, category = category)
      }
    }

    val name = info.displayName
    val hdrText = info.hdrFormat.orEmpty()
    val hdrUpper = hdrText.uppercase(Locale.US)

    // HDR badges
    val isDv = hdrUpper.contains("DOLBY") || hdrUpper.contains("DV") || dvRegex.containsMatchIn(name)
    val isHdr10Plus = hdrUpper.contains("HDR10+") ||
      hdrUpper.contains("HDR10PLUS") ||
      hdr10PlusRegex.containsMatchIn(name)
    val isHdr10 = hdrUpper.contains("HDR10") ||
      hdrUpper.contains("ST 2084") ||
      hdrUpper.contains("PQ") ||
      (hdr10Regex.containsMatchIn(name) && !isHdr10Plus)
    val isHlg = hdrUpper.contains("HLG") || hlgRegex.containsMatchIn(name)

    if (isDv) addBadge("DV", BadgeCategory.HDR)
    if (isHdr10Plus) addBadge("HDR10+", BadgeCategory.HDR)
    if (!isHdr10Plus && isHdr10) addBadge("HDR10", BadgeCategory.HDR)
    if (isHlg) addBadge("HLG", BadgeCategory.HDR)

    // Bit depth badge
    when {
      info.bitDepth >= 12 || bit12Regex.containsMatchIn(name) -> addBadge("12-bit", BadgeCategory.BIT_DEPTH)
      info.bitDepth >= 10 || bit10Regex.containsMatchIn(name) -> addBadge("10-bit", BadgeCategory.BIT_DEPTH)
    }

    // Video codec badge
    val videoLabel = normalizeVideoCodec(info.videoCodec) ?: detectVideoCodecFromName(name)
    if (videoLabel != null) {
      addBadge(videoLabel, BadgeCategory.VIDEO)
    }

    // Audio codec badges
    val audioRaw = info.audioCodec.orEmpty()
    val isAtmos = audioRaw.contains("atmos", ignoreCase = true) ||
      info.audioFormatHint.contains("atmos", ignoreCase = true) ||
      atmosRegex.containsMatchIn(name)
    if (isAtmos) addBadge("Atmos", BadgeCategory.AUDIO)

    val audioLabel = normalizeAudioCodec(audioRaw) ?: detectAudioCodecFromName(name)
    if (audioLabel != null) {
      addBadge(audioLabel, BadgeCategory.AUDIO)
    } else if (trueHdRegex.containsMatchIn(name)) {
      addBadge("TrueHD", BadgeCategory.AUDIO)
    } else if (dtsHdRegex.containsMatchIn(name)) {
      addBadge("DTS-HD", BadgeCategory.AUDIO)
    } else if (dtsRegex.containsMatchIn(name)) {
      addBadge("DTS", BadgeCategory.AUDIO)
    }

    // Optional container badge
    if (includeContainer && info.extension.isNotBlank()) {
      addBadge(info.extension.uppercase(Locale.US), BadgeCategory.CONTAINER)
    }

    return badges
  }

  fun selectCornerMicroBadges(
    width: Int,
    height: Int,
    badges: List<CodecBadge>,
  ): CornerBadges {
    val resolution = MediaFormatUtils.formatResolutionShort(width, height).takeIf {
      it == "8K" || it == "4K" || it == "1440p" || it == "1080p" || it == "720p"
    }
    val labels = badges.mapTo(HashSet(badges.size)) { it.label }
    return CornerBadges(
      resolution = resolution,
      hdr = cornerHdrPriority.firstOrNull { it in labels },
      audio = cornerAudioPriority.firstOrNull { it in labels },
      video = cornerVideoPriority.firstOrNull { it in labels },
    )
  }

  fun normalizeVideoCodec(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val value = raw.lowercase(Locale.US)
    return when {
      value.contains("dolby-vision") || value.contains("dvhe") || value.contains("dvh1") -> "HEVC"
      value.contains("hevc") || value.contains("h265") || value.contains("h.265") || value.contains("x265") -> "HEVC"
      value.contains("av01") || value.contains("av1") -> "AV1"
      value.contains("vp9") || value.contains("vp09") -> "VP9"
      value.contains("vp8") || value.contains("vp08") -> "VP8"
      value.contains("avc") || value.contains("h264") || value.contains("h.264") || value.contains("x264") -> "H.264"
      value.contains("mpeg2") || value.contains("mpeg-2") -> "MPEG-2"
      value.contains("mpeg4") || value.contains("mp4v") -> "MPEG-4"
      value.contains("vc-1") || value.contains("vc1") || value.contains("wvc1") -> "VC-1"
      else -> null
    }
  }

  fun normalizeAudioCodec(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val value = raw.lowercase(Locale.US)
    return when {
      value.contains("true-hd") || value.contains("truehd") || value.contains("mlp") -> "TrueHD"
      value.contains("dts-hd") || value.contains("dtshd") || value.contains("dts:x") || value.contains("dts-x") -> {
        "DTS-HD"
      }
      value.contains("dts") -> "DTS"
      value.contains("eac3") || value.contains("e-ac-3") || value.contains("ec-3") || value.contains("ddp") -> "EAC3"
      value.contains("ac3") || value.contains("ac-3") -> "AC3"
      value.contains("flac") -> "FLAC"
      value.contains("opus") -> "Opus"
      value.contains("mp4a") || value.contains("aac") -> "AAC"
      value.contains("vorbis") -> "Vorbis"
      value.contains("mpeg") || value.contains("mp3") -> "MP3"
      value.contains("pcm") || value.contains("raw") -> "PCM"
      else -> null
    }
  }

  private fun detectVideoCodecFromName(name: String): String? {
    val lower = name.lowercase(Locale.US)
    return when {
      lower.contains("hevc") || lower.contains("x265") || lower.contains("h265") || lower.contains("h.265") -> "HEVC"
      Regex("""(?:^|[\s._\-\[\(])av1(?=$|[\s._\-\]\)])""").containsMatchIn(lower) -> "AV1"
      lower.contains("vp9") -> "VP9"
      lower.contains("x264") || lower.contains("h264") || lower.contains("h.264") ||
        Regex("""(?:^|[\s._\-\[\(])avc(?=$|[\s._\-\]\)])""").containsMatchIn(lower) -> "H.264"
      else -> null
    }
  }

  private fun detectAudioCodecFromName(name: String): String? = when {
    trueHdRegex.containsMatchIn(name) -> "TrueHD"
    dtsHdRegex.containsMatchIn(name) -> "DTS-HD"
    dtsRegex.containsMatchIn(name) -> "DTS"
    eac3Regex.containsMatchIn(name) -> "EAC3"
    ac3Regex.containsMatchIn(name) -> "AC3"
    flacRegex.containsMatchIn(name) -> "FLAC"
    opusRegex.containsMatchIn(name) -> "Opus"
    aacRegex.containsMatchIn(name) -> "AAC"
    else -> null
  }
}
