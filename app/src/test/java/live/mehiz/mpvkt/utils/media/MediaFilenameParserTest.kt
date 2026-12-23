package live.mehiz.mpvkt.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaFilenameParserTest {

  @Test
  fun parseBlankInputsReturnsEmptyTitle() {
    assertEquals(ParsedMediaName(title = ""), MediaFilenameParser.parse(""))
    assertEquals(ParsedMediaName(title = ""), MediaFilenameParser.parse("   \t  "))
  }

  @Test
  fun parseStripsKnownVideoExtensionsOnly() {
    val known = MediaFilenameParser.parse("Dune.2021.mkv")
    assertEquals("Dune", known.title)
    assertEquals("2021", known.year)

    val unknownExt = MediaFilenameParser.parse("Sample.video.notext")
    assertEquals("Sample video notext", unknownExt.title)
    assertNull(unknownExt.year)
  }

  @Test
  fun parseHandlesSeasonEpisodeFormats() {
    val standard = MediaFilenameParser.parse("Breaking.Bad.S01E02.1080p.BluRay.x264.mkv")
    assertEquals("Breaking Bad", standard.title)
    assertEquals(1, standard.season)
    assertEquals(2, standard.episode)
    assertNull(standard.episodeEnd)
    assertEquals("S01E02", standard.seasonEpisodeTag)

    val multi = MediaFilenameParser.parse("Severance.S01E02-E03.2160p.WEB-DL.mkv")
    assertEquals("Severance", multi.title)
    assertEquals(1, multi.season)
    assertEquals(2, multi.episode)
    assertEquals(3, multi.episodeEnd)
    assertEquals("S01E02-E03", multi.seasonEpisodeTag)

    val alt = MediaFilenameParser.parse("The.Wire.1x02.720p.mkv")
    assertEquals("The Wire", alt.title)
    assertEquals(1, alt.season)
    assertEquals(2, alt.episode)
    assertEquals("S01E02", alt.seasonEpisodeTag)

    val word = MediaFilenameParser.parse("Arcane Season 1 Episode 2 1080p.mkv")
    assertEquals("Arcane", word.title)
    assertEquals(1, word.season)
    assertEquals(2, word.episode)
    assertEquals("S01E02", word.seasonEpisodeTag)
  }

  @Test
  fun parseHandlesAnimeAndStandaloneEpisodes() {
    val anime = MediaFilenameParser.parse("[SubsPlease] Frieren - 01v2 (1080p) [ABCDEF12].mkv")
    assertEquals("Frieren", anime.title)
    assertNull(anime.season)
    assertEquals(1, anime.episode)
    assertNull(anime.episodeEnd)
    assertEquals("EP01", anime.seasonEpisodeTag)

    val animeRange = MediaFilenameParser.parse("[Group] Show Name - 03-04 [1080p].mkv")
    assertEquals("Show Name", animeRange.title)
    assertEquals(3, animeRange.episode)
    assertEquals(4, animeRange.episodeEnd)
    assertEquals("EP03-04", animeRange.seasonEpisodeTag)

    val standalone = MediaFilenameParser.parse("Documentary.EP03.720p.mkv")
    assertEquals("Documentary", standalone.title)
    assertNull(standalone.season)
    assertEquals(3, standalone.episode)
    assertEquals("EP03", standalone.seasonEpisodeTag)
  }

  @Test
  fun parsePreservesYearInTitleWhenReleaseYearFollows() {
    val parsed = MediaFilenameParser.parse("Blade Runner 2049 (2017) 2160p UHD BluRay HDR10.mkv")
    assertEquals("Blade Runner 2049", parsed.title)
    assertEquals("2017", parsed.year)
  }

  @Test
  fun parseTruncatesAtReleaseStopTokensAndTrailingBrackets() {
    val movie = MediaFilenameParser.parse(
      "Interstellar.2014.IMAX.2160p.UHD.BluRay.REMUX.DV.HDR10+.TrueHD.Atmos.mkv",
    )
    assertEquals("Interstellar", movie.title)
    assertEquals("2014", movie.year)

    val bracketed = MediaFilenameParser.parse("My Movie [Director].mkv")
    assertEquals("My Movie", bracketed.title)
  }

  @Test
  fun parseHandlesOnlyBracketFallbackAndCleanTitle() {
    val onlyBracket = MediaFilenameParser.parse("[OnlyBracket].mkv")
    assertEquals("[OnlyBracket]", onlyBracket.title)

    val filename = "Mr.Robot.S01E01.1080p.mkv"
    assertEquals(MediaFilenameParser.parse(filename).title, MediaFilenameParser.cleanTitle(filename))
    assertEquals("Mr Robot", MediaFilenameParser.cleanTitle(filename))
  }

  @Test
  fun seasonEpisodeTagFormatsAllBranches() {
    assertEquals("S02E05-E06", ParsedMediaName(title = "T", season = 2, episode = 5, episodeEnd = 6).seasonEpisodeTag)
    assertEquals("S02E05", ParsedMediaName(title = "T", season = 2, episode = 5).seasonEpisodeTag)
    assertEquals("EP05-06", ParsedMediaName(title = "T", episode = 5, episodeEnd = 6).seasonEpisodeTag)
    assertEquals("EP05", ParsedMediaName(title = "T", episode = 5).seasonEpisodeTag)
    assertNull(ParsedMediaName(title = "T", season = 2).seasonEpisodeTag)
    assertNull(ParsedMediaName(title = "T").seasonEpisodeTag)
  }
}
