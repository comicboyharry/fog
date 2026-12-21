package live.mehiz.mpvkt.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.BlurredEdgeTreatment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val DEFAULT_MAX_SCRIM_BLUR_DP = 24f

/**
 * Applies a layered progressive-blur tinted scrim suitable for top or bottom player overlays.
 *
 * Apply this modifier to a dedicated scrim background layer rather than wrapping crisp icons or
 * text, because Compose 1.13's draw-phase [Modifier.blur] blurs the composable's own content.
 *
 * On API 33+ when [enabled] is true and [isHdrPassthrough] is false, this applies
 * `Modifier.blur { blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops) }` before drawing the
 * tinted vertical gradient so the scrim edge dissolves smoothly. When HDR passthrough is active,
 * blur is disabled, or running below API 33, it falls back to a crisp translucent vertical gradient
 * scrim to preserve HDR rendering accuracy.
 */
fun Modifier.expressiveProgressiveScrim(
  enabled: Boolean,
  isHdrPassthrough: Boolean,
  fromTop: Boolean,
  tintColor: Color = Color.Black,
  maxBlurRadius: Dp = DEFAULT_MAX_SCRIM_BLUR_DP.dp,
): Modifier {
  val useProgressiveBlur = enabled && !isHdrPassthrough && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
  val edgeAlpha = if (useProgressiveBlur) 0.78f else 0.86f
  val midAlpha = if (useProgressiveBlur) 0.38f else 0.44f

  val gradientColors = if (fromTop) {
    listOf(
      tintColor.copy(alpha = edgeAlpha),
      tintColor.copy(alpha = midAlpha),
      Color.Transparent,
    )
  } else {
    listOf(
      Color.Transparent,
      tintColor.copy(alpha = midAlpha),
      tintColor.copy(alpha = edgeAlpha),
    )
  }

  val baseModifier = if (useProgressiveBlur) {
    val stops = if (fromTop) {
      listOf(
        BlurStop(fraction = 0f, radius = maxBlurRadius),
        BlurStop(fraction = 0.55f, radius = maxBlurRadius * 0.35f),
        BlurStop(fraction = 1f, radius = 0.dp),
      )
    } else {
      listOf(
        BlurStop(fraction = 0f, radius = 0.dp),
        BlurStop(fraction = 0.45f, radius = maxBlurRadius * 0.35f),
        BlurStop(fraction = 1f, radius = maxBlurRadius),
      )
    }
    this.blur {
      blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops)
      edgeTreatment = BlurredEdgeTreatment.Rectangle
    }
  } else {
    this
  }

  return baseModifier.background(Brush.verticalGradient(colors = gradientColors))
}
