package live.mehiz.mpvkt.utils.media

import java.util.Locale

data class ParsedMediaName(
  val title: String,
  val year: String? = null,
  val season: Int? = null,
  val episode: Int? = null,
  val episodeEnd: Int? = null,
) {
  val seasonEpisodeTag: String?
    get() = when {
      season != null && episode != null && episodeEnd != null -> {
        String.format(Locale.US, "S%02dE%02d-E%02d", season, episode, episodeEnd)
      }
      season != null && episode != null -> {
        String.format(Locale.US, "S%02dE%02d", season, episode)
      }
      episode != null && episodeEnd != null -> {
        String.format(Locale.US, "EP%02d-%02d", episode, episodeEnd)
      }
      episode != null -> {
        String.format(Locale.US, "EP%02d", episode)
      }
      else -> null
    }
}

object MediaFilenameParser {

  private val knownExtensions = setOf(
    "mkv", "mp4", "m4v", "mov", "avi", "wmv", "webm", "flv", "ts", "m2ts",
    "mts", "mpg", "mpeg", "vob", "ogm", "ogv", "divx", "rmvb", "3gp", "f4v",
  )

  private val leadingBracketGroupRegex = Regex("""^(\s*[\[(][^\]\)]{1,32}[\])]\s*)+""")
  private val trailingBracketGroupRegex = Regex("""(\s*[\[(][^\[\]\(\)]{1,32}[\])]\s*)+$""")

  private val seasonEpisodeRegex = Regex(
    """(?:^|[\s._\-\[\(])[Ss](\d{1,2})[\s._\-]*[Ee](\d{1,3})(?:[\s._\-]*[Ee\-]?(\d{1,3}))?(?=$|[\s._\-\]\)])""",
  )
  private val altSeasonEpisodeRegex = Regex(
    """(?:^|[\s._\-\[\(])(\d{1,2})[xX](\d{1,3})(?=$|[\s._\-\]\)])""",
  )
  private val seasonWordRegex = Regex(
    """(?:^|[\s._\-])[Ss]eason[\s._\-]*(\d{1,2})[\s._\-]*[Ee]p(?:isode)?[\s._\-]*(\d{1,3})(?=$|[\s._\-\]\)])""",
  )
  private val animeEpisodeRegex = Regex(
    """\s-\s(\d{1,3})(?:v\d)?(?:[\s._\-]*[-~][\s._\-]*(\d{1,3}))?(?=$|[\s._\-\[\(])""",
  )
  private val standaloneEpRegex = Regex(
    """(?:^|[\s._\-\[\(])[Ee][Pp]?(\d{1,3})(?=$|[\s._\-\]\)])""",
  )

  private val yearRegex = Regex("""(?:^|[\s._\-\(\[])((?:19[2-9]\d)|(?:20[0-3]\d))(?=$|[\s._\-\)\]])""")

  private val releaseStopTokens = listOf(
    "2160p", "1440p", "1080p", "1080i", "720p", "576p", "480p", "360p",
    "4k", "8k", "uhd", "fhd", "hd", "sd",
    "bluray", "blu-ray", "bdrip", "brrip", "bdremux", "remux",
    "web-dl", "webdl", "webrip", "hdtv", "dvdrip", "dvd",
    "hdr10\\+", "hdr10plus", "hdr10", "hdr", "hlg", "dovi", "dv", "dolby[\\s._-]?vision", "sdr",
    "x265", "x264", "h\\.?265", "h\\.?264", "hevc", "avc", "av1", "vp9", "xvid", "divx",
    "10[\\s._-]?bit", "12[\\s._-]?bit", "8[\\s._-]?bit", "hi10p", "hi10",
    "truehd", "atmos", "dts[\\s._-]?hd", "dts[\\s._-]?x", "dts",
    "eac3", "e-ac-3", "ddp", "dd\\+", "ac3", "aac", "flac", "opus", "pcm", "mp3",
    "proper", "repack", "internal", "extended", "unrated", "imax", "hybrid",
    "multi", "dual[\\s._-]?audio", "amzn", "nf", "netflix", "dsnp", "atvp",
    "hmax", "max", "cr", "funimation", "directors[\\s._-]?cut", "theatrical",
  )

  private val releaseStopTokenRegex = Regex(
    """(?:^|[\s._\-\(\[])(${releaseStopTokens.joinToString("|")})(?=$|[\s._\-\)\]])""",
    RegexOption.IGNORE_CASE,
  )

  private val multiSpaceRegex = Regex("""\s{2,}""")
  private val edgePunctuationRegex = Regex("""^[\s._\-:]+|[\s._\-:]+$""")

  fun cleanTitle(filename: String): String = parse(filename).title

  fun parse(filename: String): ParsedMediaName {
    if (filename.isBlank()) return ParsedMediaName(title = "")

    val stem = stripExtension(filename.trim())
    var working = stem.replace(leadingBracketGroupRegex, " ").trim()
    if (working.isEmpty()) working = stem

    var season: Int? = null
    var episode: Int? = null
    var episodeEnd: Int? = null
    var cutIndex = working.length

    val seMatch = seasonEpisodeRegex.find(working)
      ?: altSeasonEpisodeRegex.find(working)
      ?: seasonWordRegex.find(working)
    if (seMatch != null) {
      season = seMatch.groupValues.getOrNull(1)?.toIntOrNull()
      episode = seMatch.groupValues.getOrNull(2)?.toIntOrNull()
      episodeEnd = seMatch.groupValues.getOrNull(3)?.takeIf { it.isNotEmpty() }?.toIntOrNull()
      if (seMatch.range.first > 0) {
        cutIndex = minOf(cutIndex, seMatch.range.first)
      }
    } else {
      val animeMatch = animeEpisodeRegex.find(working)
      if (animeMatch != null) {
        episode = animeMatch.groupValues.getOrNull(1)?.toIntOrNull()
        episodeEnd = animeMatch.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }?.toIntOrNull()
        if (animeMatch.range.first > 0) {
          cutIndex = minOf(cutIndex, animeMatch.range.first)
        }
      } else {
        val epMatch = standaloneEpRegex.find(working)
        if (epMatch != null && epMatch.range.first > 0) {
          episode = epMatch.groupValues.getOrNull(1)?.toIntOrNull()
          cutIndex = minOf(cutIndex, epMatch.range.first)
        }
      }
    }

    val stopMatch = releaseStopTokenRegex.find(working)
    if (stopMatch != null && stopMatch.range.first > 0) {
      cutIndex = minOf(cutIndex, stopMatch.range.first)
    }

    var prefix = working.substring(0, cutIndex)
    var year: String? = null

    val yearMatches = yearRegex.findAll(prefix).toList()
    if (yearMatches.isNotEmpty()) {
      // Take the last year match so titles like "Blade Runner 2049 (2017)" keep "2049" in the title.
      val lastYear = yearMatches.last()
      val candidateTitle = normalizeSpaces(prefix.substring(0, lastYear.range.first))
      if (candidateTitle.isNotEmpty()) {
        year = lastYear.groupValues[1]
        prefix = candidateTitle
      }
    }

    prefix = prefix.replace(trailingBracketGroupRegex, " ")
    val cleaned = normalizeSpaces(prefix)
      .ifEmpty { normalizeSpaces(working) }
      .ifEmpty { stem }

    return ParsedMediaName(
      title = cleaned,
      year = year,
      season = season,
      episode = episode,
      episodeEnd = episodeEnd,
    )
  }

  private fun stripExtension(name: String): String {
    val dotIndex = name.lastIndexOf('.')
    if (dotIndex <= 0 || dotIndex == name.lastIndex) return name
    val ext = name.substring(dotIndex + 1).lowercase(Locale.US)
    return if (ext in knownExtensions) name.substring(0, dotIndex) else name
  }

  private fun normalizeSpaces(raw: String): String = raw
    .replace('.', ' ')
    .replace('_', ' ')
    .replace(multiSpaceRegex, " ")
    .replace(edgePunctuationRegex, "")
    .trim()
}
