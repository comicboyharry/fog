package live.mehiz.mpvkt.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.em

private val DefaultTypography = Typography()

/**
 * FOG's Material 3 typography scale with tightened optical tracking on headings and slightly
 * expanded tracking on micro labels for crisp readability on dense media cards and HUD badges.
 */
val FogTypography: Typography = Typography(
  displayLarge = DefaultTypography.displayLarge.copy(letterSpacing = (-0.02).em),
  headlineLarge = DefaultTypography.headlineLarge.copy(letterSpacing = (-0.015).em),
  headlineMedium = DefaultTypography.headlineMedium.copy(letterSpacing = (-0.015).em),
  headlineSmall = DefaultTypography.headlineSmall.copy(letterSpacing = (-0.015).em),
  titleLarge = DefaultTypography.titleLarge.copy(letterSpacing = (-0.015).em),
  labelMedium = DefaultTypography.labelMedium.copy(letterSpacing = 0.04.em),
  labelSmall = DefaultTypography.labelSmall.copy(letterSpacing = 0.06.em),
)
