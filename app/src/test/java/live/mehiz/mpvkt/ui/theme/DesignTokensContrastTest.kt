package live.mehiz.mpvkt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class DesignTokensContrastTest {

  private fun linearizeChannel(channel: Float): Double {
    val c = channel.toDouble().coerceIn(0.0, 1.0)
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
  }

  private fun relativeLuminance(color: Color): Double {
    return 0.2126 * linearizeChannel(color.red) +
      0.7152 * linearizeChannel(color.green) +
      0.0722 * linearizeChannel(color.blue)
  }

  private fun compositeOver(foreground: Color, background: Color): Color {
    val outAlpha = foreground.alpha + background.alpha * (1f - foreground.alpha)
    if (outAlpha <= 0f) return Color.Transparent
    val r = (foreground.red * foreground.alpha + background.red * background.alpha * (1f - foreground.alpha)) / outAlpha
    val g = (
      foreground.green * foreground.alpha +
        background.green * background.alpha * (1f - foreground.alpha)
      ) / outAlpha
    val b = (
      foreground.blue * foreground.alpha +
        background.blue * background.alpha * (1f - foreground.alpha)
      ) / outAlpha
    return Color(red = r, green = g, blue = b, alpha = outAlpha)
  }

  private fun contrastRatio(foreground: Color, background: Color): Double {
    val resolvedFg = if (foreground.alpha < 1f) compositeOver(foreground, background) else foreground
    val l1 = relativeLuminance(resolvedFg)
    val l2 = relativeLuminance(background)
    return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
  }

  private fun assertAaContrast(label: String, foreground: Color, background: Color) {
    val ratio = contrastRatio(foreground, background)
    assertTrue(
      "$label contrast ${"%.2f".format(ratio)}:1 is below WCAG AA 4.5:1",
      ratio >= 4.5,
    )
  }

  @Test
  fun lightSchemePairsMeetWcagAaContrast() {
    assertAaContrast("light onPrimary/primary", onPrimaryLight, primaryLight)
    assertAaContrast("light onSecondary/secondary", onSecondaryLight, secondaryLight)
    assertAaContrast("light onTertiary/tertiary", onTertiaryLight, tertiaryLight)
    assertAaContrast("light onError/error", onErrorLight, errorLight)
    assertAaContrast("light onPrimaryContainer/primaryContainer", onPrimaryContainerLight, primaryContainerLight)
    assertAaContrast(
      "light onSecondaryContainer/secondaryContainer",
      onSecondaryContainerLight,
      secondaryContainerLight,
    )
    assertAaContrast("light onTertiaryContainer/tertiaryContainer", onTertiaryContainerLight, tertiaryContainerLight)
    assertAaContrast("light onErrorContainer/errorContainer", onErrorContainerLight, errorContainerLight)
    assertAaContrast("light onBackground/background", onBackgroundLight, backgroundLight)
    assertAaContrast("light onSurface/surface", onSurfaceLight, surfaceLight)
    assertAaContrast("light onSurfaceVariant/surface", onSurfaceVariantLight, surfaceLight)
  }

  @Test
  fun darkSchemePairsMeetWcagAaContrast() {
    assertAaContrast("dark onPrimary/primary", onPrimaryDark, primaryDark)
    assertAaContrast("dark onSecondary/secondary", onSecondaryDark, secondaryDark)
    assertAaContrast("dark onTertiary/tertiary", onTertiaryDark, tertiaryDark)
    assertAaContrast("dark onError/error", onErrorDark, errorDark)
    assertAaContrast("dark onPrimaryContainer/primaryContainer", onPrimaryContainerDark, primaryContainerDark)
    assertAaContrast("dark onSecondaryContainer/secondaryContainer", onSecondaryContainerDark, secondaryContainerDark)
    assertAaContrast("dark onTertiaryContainer/tertiaryContainer", onTertiaryContainerDark, tertiaryContainerDark)
    assertAaContrast("dark onErrorContainer/errorContainer", onErrorContainerDark, errorContainerDark)
    assertAaContrast("dark onBackground/background", onBackgroundDark, backgroundDark)
    assertAaContrast("dark onSurface/surface", onSurfaceDark, surfaceDark)
    assertAaContrast("dark onSurfaceVariant/surface", onSurfaceVariantDark, surfaceDark)
  }

  @Test
  fun hdrSemanticBadgesMeetWcagAaContrast() {
    assertAaContrast("HDR dark", FogColors.HdrDarkContent, FogColors.HdrDarkContainer)
    assertAaContrast("HDR light", FogColors.HdrLightContent, FogColors.HdrLightContainer)
  }

  @Test
  fun playerMutedContentOnHudPillMeetsWcagAaOverWhiteFrame() {
    // Worst-case white video frame behind translucent black HUD pill and muted white text.
    val pillOverWhite = compositeOver(Color.Black.copy(alpha = FogAlpha.HudPill), Color.White)
    val mutedText = Color.White.copy(alpha = FogAlpha.MutedContent)
    assertAaContrast("muted HUD text on pill over white frame", mutedText, pillOverWhite)
  }

  @Test
  fun amoledSurfaceRampIsStrictlyMonotonicInLuminance() {
    val ramp = listOf(
      FogColors.AmoledBackground,
      FogColors.AmoledContainerLow,
      FogColors.AmoledContainer,
      FogColors.AmoledContainerHigh,
      FogColors.AmoledContainerHighest,
    ).map(::relativeLuminance)

    for (i in 0 until ramp.lastIndex) {
      assertTrue(
        "AMOLED ramp index $i (${ramp[i]}) must be strictly darker than ${i + 1} (${ramp[i + 1]})",
        ramp[i] < ramp[i + 1],
      )
    }
    assertEquals(0.0, ramp.first(), 1e-9)
  }

  @Test
  fun computeAdaptiveSideSheetWidthClampsToDesignBounds() {
    assertEquals(FogDimensions.SideSheetMinWidth, computeAdaptiveSideSheetWidth(320.dp))
    assertEquals(FogDimensions.SideSheetMinWidth, computeAdaptiveSideSheetWidth(600.dp))
    assertEquals(360.dp, computeAdaptiveSideSheetWidth(1000.dp))
    assertEquals(FogDimensions.SideSheetMaxWidth, computeAdaptiveSideSheetWidth(1280.dp))
    assertEquals(FogDimensions.SideSheetMaxWidth, computeAdaptiveSideSheetWidth(2000.dp))
  }
}
