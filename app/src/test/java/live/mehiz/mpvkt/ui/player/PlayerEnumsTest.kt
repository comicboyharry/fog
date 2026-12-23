package live.mehiz.mpvkt.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerEnumsTest {

  @Test
  fun getDecoderFromValueHandlesExactMatchesAndFallbackChains() {
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("auto-copy"))
    assertEquals(Decoder.Auto, Decoder.getDecoderFromValue("auto"))
    assertEquals(Decoder.SW, Decoder.getDecoderFromValue("no"))
    assertEquals(Decoder.HW, Decoder.getDecoderFromValue("mediacodec-copy"))
    assertEquals(Decoder.HWPlus, Decoder.getDecoderFromValue("mediacodec"))

    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue(Decoder.HW_FALLBACK_CHAIN))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("mediacodec-copy,mediacodec,no"))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("mediacodec-copy,no"))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("mediacodec,no"))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("auto-copy,no"))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("auto,no"))

    assertEquals(Decoder.HWPlus, Decoder.getDecoderFromValue("mediacodec,mediacodec-copy"))
    assertEquals(Decoder.HW, Decoder.getDecoderFromValue("mediacodec-copy-extra"))
    assertEquals(Decoder.HWPlus, Decoder.getDecoderFromValue("mediacodec-extra"))
    assertEquals(Decoder.SW, Decoder.getDecoderFromValue(""))
    assertEquals(Decoder.SW, Decoder.getDecoderFromValue("   "))
    assertEquals(Decoder.AutoCopy, Decoder.getDecoderFromValue("unknown-hwdec"))
  }

  @Test
  fun getActiveDecoderFromHwdecCurrentResolvesRuntimeState() {
    assertEquals(
      Decoder.SW,
      Decoder.getActiveDecoderFromHwdecCurrent("mediacodec", Decoder.HWPlus, tryHw = false),
    )
    assertEquals(
      Decoder.HW,
      Decoder.getActiveDecoderFromHwdecCurrent("", Decoder.HW, tryHw = true),
    )
    assertEquals(
      Decoder.SW,
      Decoder.getActiveDecoderFromHwdecCurrent("  ", Decoder.SW, tryHw = true),
    )
    assertEquals(
      Decoder.SW,
      Decoder.getActiveDecoderFromHwdecCurrent("no", Decoder.AutoCopy, tryHw = true),
    )
    assertEquals(
      Decoder.HW,
      Decoder.getActiveDecoderFromHwdecCurrent("mediacodec-copy", Decoder.AutoCopy, tryHw = true),
    )
    assertEquals(
      Decoder.HWPlus,
      Decoder.getActiveDecoderFromHwdecCurrent("mediacodec", Decoder.AutoCopy, tryHw = true),
    )
    assertEquals(
      Decoder.AutoCopy,
      Decoder.getActiveDecoderFromHwdecCurrent("auto-copy", Decoder.Auto, tryHw = true),
    )
  }

  @Test
  fun videoFiltersAndDebandSettingsHaveValidPropertiesAndRanges() {
    val filterProps = VideoFilters.entries.map { it.mpvProperty }
    assertTrue(filterProps.all { it.isNotBlank() })
    assertEquals(filterProps.size, filterProps.distinct().size)

    val debandProps = DebandSettings.entries.map { it.mpvProperty }
    assertTrue(debandProps.all { it.isNotBlank() })
    assertEquals(debandProps.size, debandProps.distinct().size)
    assertTrue(DebandSettings.entries.all { it.start < it.end })
  }

  @Test
  fun customKeyCodesAreDistinctAndNonBlank() {
    val codes = CustomKeyCodes.entries.map { it.keyCode }
    assertTrue(codes.all { it.startsWith("0x") && it.length > 2 })
    assertEquals(codes.size, codes.distinct().size)
  }
}
