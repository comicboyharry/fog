package live.mehiz.mpvkt.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFormatUtilsTest {

  @Test
  fun formatDurationHandlesZeroSecondsMinutesAndHours() {
    assertEquals("0s", MediaFormatUtils.formatDuration(-5_000L))
    assertEquals("0s", MediaFormatUtils.formatDuration(0L))
    assertEquals("45s", MediaFormatUtils.formatDuration(45_000L))
    assertEquals("2:05", MediaFormatUtils.formatDuration(125_000L))
    assertEquals("1:01:01", MediaFormatUtils.formatDuration(3_661_000L))
  }

  @Test
  fun formatPlayedProgressClampsAndRejectsNonPositiveValues() {
    assertEquals("", MediaFormatUtils.formatPlayedProgress(0L, 120_000L))
    assertEquals("", MediaFormatUtils.formatPlayedProgress(10_000L, 0L))
    assertEquals("1:00 / 2:00", MediaFormatUtils.formatPlayedProgress(60_000L, 120_000L))
    assertEquals("2:00 / 2:00", MediaFormatUtils.formatPlayedProgress(180_000L, 120_000L))
  }

  @Test
  fun formatFileSizeFormatsBinaryUnits() {
    assertEquals("0 B", MediaFormatUtils.formatFileSize(0L))
    assertEquals("0 B", MediaFormatUtils.formatFileSize(-10L))
    assertEquals("512 B", MediaFormatUtils.formatFileSize(512L))
    assertEquals("1 KB", MediaFormatUtils.formatFileSize(1_024L))
    assertEquals("1.5 MB", MediaFormatUtils.formatFileSize(1_536L * 1_024L))
    assertEquals("2.0 GB", MediaFormatUtils.formatFileSize(2L * 1_024L * 1_024L * 1_024L))
    assertEquals("3.00 TB", MediaFormatUtils.formatFileSize(3L * 1_024L * 1_024L * 1_024L * 1_024L))
  }

  @Test
  fun formatResolutionSupportsPortraitAndLandscape() {
    assertEquals("", MediaFormatUtils.formatResolution(0, 1080))
    assertEquals("", MediaFormatUtils.formatResolutionShort(1920, 0))
    assertEquals("8K", MediaFormatUtils.formatResolutionShort(7680, 4320))
    assertEquals("4K", MediaFormatUtils.formatResolutionShort(3840, 2160))
    assertEquals("4K", MediaFormatUtils.formatResolutionShort(2160, 3840))
    assertEquals("1440p", MediaFormatUtils.formatResolutionShort(2560, 1440))
    assertEquals("1080p", MediaFormatUtils.formatResolutionShort(1920, 1080))
    assertEquals("720p", MediaFormatUtils.formatResolutionShort(1280, 720))
    assertEquals("SD", MediaFormatUtils.formatResolutionShort(640, 480))
    assertEquals("SD", MediaFormatUtils.formatResolutionShort(320, 240))
    assertEquals("1080p (1920×1080)", MediaFormatUtils.formatResolution(1920, 1080))
  }

  @Test
  fun formatAspectRatioMatchesKnownGcdAndFallback() {
    assertEquals("", MediaFormatUtils.formatAspectRatio(0, 0))
    assertEquals("16:9", MediaFormatUtils.formatAspectRatio(1920, 1080))
    assertEquals("9:16", MediaFormatUtils.formatAspectRatio(1080, 1920))
    assertEquals("2.39:1", MediaFormatUtils.formatAspectRatio(2560, 1080))
    assertEquals("4:3", MediaFormatUtils.formatAspectRatio(1440, 1080))
    assertEquals("10:3", MediaFormatUtils.formatAspectRatio(1000, 300))
    assertEquals("2.70:1", MediaFormatUtils.formatAspectRatio(1000, 371))
  }

  @Test
  fun formatFrameRateSnapsStandardAndRejectsInvalid() {
    assertEquals("", MediaFormatUtils.formatFrameRate(Float.NaN))
    assertEquals("", MediaFormatUtils.formatFrameRate(Float.POSITIVE_INFINITY))
    assertEquals("", MediaFormatUtils.formatFrameRate(0f))
    assertEquals("", MediaFormatUtils.formatFrameRate(-24f))
    assertEquals("23.976 fps", MediaFormatUtils.formatFrameRate(23.976f))
    assertEquals("23.976 fps", MediaFormatUtils.formatFrameRate(23.98f))
    assertEquals("29.97 fps", MediaFormatUtils.formatFrameRate(29.97f))
    assertEquals("59.94 fps", MediaFormatUtils.formatFrameRate(59.94f))
    assertEquals("60 fps", MediaFormatUtils.formatFrameRate(60f))
    assertEquals("14.5 fps", MediaFormatUtils.formatFrameRate(14.5f))
    assertEquals("14.125 fps", MediaFormatUtils.formatFrameRate(14.125f))
  }

  @Test
  fun formatBitrateSampleRateChannelsAndDate() {
    assertEquals("", MediaFormatUtils.formatBitrate(0L))
    assertEquals("500 bps", MediaFormatUtils.formatBitrate(500L))
    assertEquals("128 kbps", MediaFormatUtils.formatBitrate(128_000L))
    assertEquals("12.5 Mbps", MediaFormatUtils.formatBitrate(12_500_000L))

    assertEquals("", MediaFormatUtils.formatSampleRate(0))
    assertEquals("48 kHz", MediaFormatUtils.formatSampleRate(48_000))
    assertEquals("44.1 kHz", MediaFormatUtils.formatSampleRate(44_100))

    assertEquals("", MediaFormatUtils.formatChannels(0))
    assertEquals("1.0", MediaFormatUtils.formatChannels(1))
    assertEquals("2.0", MediaFormatUtils.formatChannels(2))
    assertEquals("2.1", MediaFormatUtils.formatChannels(3))
    assertEquals("4.0", MediaFormatUtils.formatChannels(4))
    assertEquals("4.1", MediaFormatUtils.formatChannels(5))
    assertEquals("5.1", MediaFormatUtils.formatChannels(6))
    assertEquals("6.1", MediaFormatUtils.formatChannels(7))
    assertEquals("7.1", MediaFormatUtils.formatChannels(8))
    assertEquals("10.0", MediaFormatUtils.formatChannels(10))

    assertEquals("", MediaFormatUtils.formatDateModified(0L))
    assertTrue(MediaFormatUtils.formatDateModified(1_700_000_000_000L).isNotBlank())
  }
}
