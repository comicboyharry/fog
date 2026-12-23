package live.mehiz.mpvkt.ui.player

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HdrCalibrationTest {

  @Test
  fun fromMpvValueIsCaseInsensitiveAndFallsBackToAuto() {
    assertEquals(ToneMappingAlgorithm.BT2390, ToneMappingAlgorithm.fromMpvValue("BT.2390"))
    assertEquals(ToneMappingAlgorithm.ST2094_40, ToneMappingAlgorithm.fromMpvValue("st2094-40"))
    assertEquals(ToneMappingAlgorithm.Spline, ToneMappingAlgorithm.fromMpvValue("SPLINE"))
    assertEquals(ToneMappingAlgorithm.Auto, ToneMappingAlgorithm.fromMpvValue("unknown-curve"))

    assertEquals(GamutMappingMode.Perceptual, GamutMappingMode.fromMpvValue("PERCEPTUAL"))
    assertEquals(GamutMappingMode.Desaturate, GamutMappingMode.fromMpvValue("desaturate"))
    assertEquals(GamutMappingMode.Auto, GamutMappingMode.fromMpvValue("invalid"))
  }

  @Test
  fun hdrPeakPresetLabelFormatsSpecialAndGenericValues() {
    assertEquals("Auto", hdrPeakPresetLabel(0))
    assertEquals("1500 Peak", hdrPeakPresetLabel(1500))
    assertEquals("1200 HBM", hdrPeakPresetLabel(1200))
    assertEquals("600 Typ", hdrPeakPresetLabel(600))
    assertEquals("1000 nits", hdrPeakPresetLabel(1000))
  }

  @Test
  fun isHdrSignalIdentifiesHdrAndSdrCombinations() {
    assertTrue(isHdrSignal("", "PQ", ""))
    assertTrue(isHdrSignal("", "st2084", ""))
    assertTrue(isHdrSignal("", "hlg", ""))
    assertTrue(isHdrSignal("", "", "DolbyVision"))
    assertTrue(isHdrSignal("", "", "ictcp"))
    assertTrue(isHdrSignal("BT.2020", "", ""))

    assertFalse(isHdrSignal("bt.709", "bt.1886", "bt.709"))
    assertFalse(isHdrSignal("", "", ""))
  }

  @Test
  fun formatVideoSignalBadgeAvoidsDuplicateBt2020() {
    assertEquals("Dolby Vision · BT.2020", formatVideoSignalBadge("bt.2020", "pq", "dolbyvision"))
    assertEquals("HDR10 / PQ · BT.2020", formatVideoSignalBadge("bt.2020", "pq", ""))
    assertEquals("HLG · BT.2020", formatVideoSignalBadge("bt.2020", "hlg", ""))
    assertEquals("BT.2020", formatVideoSignalBadge("bt.2020", "", ""))
    assertEquals("SDR", formatVideoSignalBadge("", "", ""))
    assertEquals("SDR · BT.709", formatVideoSignalBadge("bt.709", "bt.1886", ""))
    assertEquals("SDR · Display P3", formatVideoSignalBadge("display-p3", "", ""))
  }

  @Test
  fun videoPresetsStayWithinCalibrationBounds() {
    for (preset in VideoPreset.entries) {
      assertTrue("${preset.name} title blank", preset.title.isNotBlank())
      assertTrue(
        "${preset.name} targetPeak out of bounds: ${preset.targetPeak}",
        preset.targetPeak == 0 || preset.targetPeak in HDR_PEAK_MIN..HDR_PEAK_MAX,
      )
      assertTrue(
        "${preset.name} toneMappingParam out of bounds: ${preset.toneMappingParam}",
        preset.toneMappingParam in TONE_MAPPING_PARAM_MIN..TONE_MAPPING_PARAM_MAX,
      )
      assertTrue(
        "${preset.name} contrastRecovery out of bounds: ${preset.contrastRecovery}",
        preset.contrastRecovery in HDR_CONTRAST_RECOVERY_MIN..HDR_CONTRAST_RECOVERY_MAX,
      )
    }
  }

  @Test
  fun customHdrPresetRoundTripsViaKotlinxSerialization() {
    val json = Json { encodeDefaults = true }
    val original = CustomHdrPreset(
      name = "OLED Reference",
      targetPeak = 1000,
      toneMapping = ToneMappingAlgorithm.Spline.mpvValue,
      gamutMapping = GamutMappingMode.Perceptual.mpvValue,
      toneMappingParam = 0.25f,
      contrastRecovery = 0.4f,
      hdrPassthrough = true,
      hdrComputePeak = false,
      brightness = 2,
      contrast = 5,
      gamma = -1,
      saturation = 3,
      hue = 0,
      debanding = Debanding.GPU.name,
    )
    val encoded = json.encodeToString(original)
    val decoded = json.decodeFromString<CustomHdrPreset>(encoded)
    assertEquals(original, decoded)
  }

  @Test
  fun formatMpvFloatUsesUsLocaleDecimalSeparator() {
    val previous = Locale.getDefault()
    try {
      Locale.setDefault(Locale.FRANCE)
      assertEquals("0.30", formatMpvFloat(0.3f))
      assertEquals("1.25", formatMpvFloat(1.25f))
    } finally {
      Locale.setDefault(previous)
    }
  }
}
