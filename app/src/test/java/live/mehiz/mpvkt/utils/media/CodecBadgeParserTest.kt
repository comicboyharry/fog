package live.mehiz.mpvkt.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodecBadgeParserTest {

  @Test
  fun parseHdrPrecedenceAndSuppression() {
    val hdr10PlusInfo = MediaMetadataInfo(
      displayName = "Demo.HDR10+.HDR10.mkv",
      hdrFormat = "HDR10+",
    )
    val hdr10PlusLabels = CodecBadgeParser.parse(hdr10PlusInfo).map { it.label }
    assertTrue("HDR10+" in hdr10PlusLabels)
    assertFalse("HDR10" in hdr10PlusLabels)

    val dvInfo = MediaMetadataInfo(displayName = "Clip.DoVi.mkv", hdrFormat = "Dolby Vision")
    assertTrue(CodecBadgeParser.parse(dvInfo).any { it.label == "DV" && it.category == BadgeCategory.HDR })

    val st2084Info = MediaMetadataInfo(hdrFormat = "SMPTE ST 2084")
    assertTrue(CodecBadgeParser.parse(st2084Info).any { it.label == "HDR10" })

    val pqInfo = MediaMetadataInfo(hdrFormat = "PQ")
    assertTrue(CodecBadgeParser.parse(pqInfo).any { it.label == "HDR10" })

    val hlgInfo = MediaMetadataInfo(hdrFormat = "HLG")
    assertTrue(CodecBadgeParser.parse(hlgInfo).any { it.label == "HLG" })
  }

  @Test
  fun parseBitDepthPrefers12BitOver10Bit() {
    val bit12 = CodecBadgeParser.parse(MediaMetadataInfo(displayName = "Movie.12bit.10bit.mkv", bitDepth = 12))
    val bit12Labels = bit12.map { it.label }
    assertTrue("12-bit" in bit12Labels)
    assertFalse("10-bit" in bit12Labels)

    val hi10 = CodecBadgeParser.parse(MediaMetadataInfo(displayName = "Anime.Hi10p.mkv"))
    assertTrue(hi10.any { it.label == "10-bit" && it.category == BadgeCategory.BIT_DEPTH })

    val bit8 = CodecBadgeParser.parse(MediaMetadataInfo(displayName = "Clip.mkv", bitDepth = 8))
    assertFalse(bit8.any { it.category == BadgeCategory.BIT_DEPTH })
  }

  @Test
  fun normalizeVideoCodecMapsAliases() {
    assertEquals("HEVC", CodecBadgeParser.normalizeVideoCodec("dvhe.08.06"))
    assertEquals("HEVC", CodecBadgeParser.normalizeVideoCodec("dvh1"))
    assertEquals("HEVC", CodecBadgeParser.normalizeVideoCodec("H.265"))
    assertEquals("AV1", CodecBadgeParser.normalizeVideoCodec("av01.0.08M.10"))
    assertEquals("VP9", CodecBadgeParser.normalizeVideoCodec("vp09"))
    assertEquals("VP8", CodecBadgeParser.normalizeVideoCodec("vp08"))
    assertEquals("H.264", CodecBadgeParser.normalizeVideoCodec("avc1"))
    assertEquals("MPEG-2", CodecBadgeParser.normalizeVideoCodec("mpeg2video"))
    assertEquals("MPEG-4", CodecBadgeParser.normalizeVideoCodec("mp4v"))
    assertEquals("VC-1", CodecBadgeParser.normalizeVideoCodec("wvc1"))
    assertNull(CodecBadgeParser.normalizeVideoCodec(null))
    assertNull(CodecBadgeParser.normalizeVideoCodec("  "))
    assertNull(CodecBadgeParser.normalizeVideoCodec("unknown"))
  }

  @Test
  fun normalizeAudioCodecMapsAliases() {
    assertEquals("TrueHD", CodecBadgeParser.normalizeAudioCodec("mlp"))
    assertEquals("DTS-HD", CodecBadgeParser.normalizeAudioCodec("dts:x"))
    assertEquals("DTS-HD", CodecBadgeParser.normalizeAudioCodec("dts-hd ma"))
    assertEquals("DTS", CodecBadgeParser.normalizeAudioCodec("dts"))
    assertEquals("EAC3", CodecBadgeParser.normalizeAudioCodec("ddp"))
    assertEquals("EAC3", CodecBadgeParser.normalizeAudioCodec("ec-3"))
    assertEquals("AC3", CodecBadgeParser.normalizeAudioCodec("ac-3"))
    assertEquals("FLAC", CodecBadgeParser.normalizeAudioCodec("flac"))
    assertEquals("Opus", CodecBadgeParser.normalizeAudioCodec("opus"))
    assertEquals("AAC", CodecBadgeParser.normalizeAudioCodec("mp4a.40.2"))
    assertEquals("Vorbis", CodecBadgeParser.normalizeAudioCodec("vorbis"))
    assertEquals("MP3", CodecBadgeParser.normalizeAudioCodec("mp3"))
    assertEquals("PCM", CodecBadgeParser.normalizeAudioCodec("raw"))
    assertNull(CodecBadgeParser.normalizeAudioCodec(""))
  }

  @Test
  fun parseDetectsAtmosHintDeduplicatesAndOptionalContainer() {
    val info = MediaMetadataInfo(
      displayName = "Film.HEVC.TrueHD.Atmos.mkv",
      extension = "mkv",
      videoCodec = "hevc",
      audioCodec = "mlp",
      audioFormatHint = "Dolby TrueHD with Dolby Atmos",
    )
    val withoutContainer = CodecBadgeParser.parse(info, includeContainer = false)
    val labels = withoutContainer.map { it.label }
    assertEquals(labels.distinct(), labels)
    assertTrue("HEVC" in labels)
    assertTrue("Atmos" in labels)
    assertTrue("TrueHD" in labels)
    assertFalse("MKV" in labels)

    val withContainer = CodecBadgeParser.parse(info, includeContainer = true)
    assertTrue(withContainer.any { it.label == "MKV" && it.category == BadgeCategory.CONTAINER })

    val blankExt = CodecBadgeParser.parse(info.copy(extension = "  "), includeContainer = true)
    assertFalse(blankExt.any { it.category == BadgeCategory.CONTAINER })
  }

  @Test
  fun selectCornerMicroBadgesRespectsPriorityAndResolutionFilter() {
    val badges = listOf(
      CodecBadge("HLG", BadgeCategory.HDR),
      CodecBadge("HDR10+", BadgeCategory.HDR),
      CodecBadge("DV", BadgeCategory.HDR),
      CodecBadge("AAC", BadgeCategory.AUDIO),
      CodecBadge("TrueHD", BadgeCategory.AUDIO),
      CodecBadge("Atmos", BadgeCategory.AUDIO),
      CodecBadge("H.264", BadgeCategory.VIDEO),
      CodecBadge("AV1", BadgeCategory.VIDEO),
      CodecBadge("HEVC", BadgeCategory.VIDEO),
    )
    val uhd = CodecBadgeParser.selectCornerMicroBadges(width = 3840, height = 2160, badges = badges)
    assertEquals("4K", uhd.resolution)
    assertEquals("DV", uhd.hdr)
    assertEquals("Atmos", uhd.audio)
    assertEquals("HEVC", uhd.video)

    val sd = CodecBadgeParser.selectCornerMicroBadges(width = 640, height = 480, badges = badges)
    assertNull(sd.resolution)

    assertEquals("8K", CodecBadgeParser.selectCornerMicroBadges(7680, 4320, emptyList()).resolution)
    assertEquals("1440p", CodecBadgeParser.selectCornerMicroBadges(2560, 1440, emptyList()).resolution)
    assertEquals("1080p", CodecBadgeParser.selectCornerMicroBadges(1920, 1080, emptyList()).resolution)
    assertEquals("720p", CodecBadgeParser.selectCornerMicroBadges(1280, 720, emptyList()).resolution)
  }
}
