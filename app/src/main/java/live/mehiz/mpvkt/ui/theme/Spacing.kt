package live.mehiz.mpvkt.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp

@Immutable
data class Spacing(
  val extraSmall: Dp = FogSpacing.XSmall,
  val smaller: Dp = FogSpacing.Small,
  val small: Dp = FogSpacing.Medium,
  val medium: Dp = FogSpacing.Large,
  val large: Dp = FogSpacing.XLarge,
  val larger: Dp = FogSpacing.XXLarge,
  val extraLarge: Dp = FogSpacing.TouchTarget,
  val largest: Dp = FogSpacing.Hero,
)

@Suppress("CompositionLocalAllowlist")
val LocalSpacing = compositionLocalOf { Spacing() }

val MaterialTheme.spacing
  @Composable
  @ReadOnlyComposable
  get() = LocalSpacing.current
