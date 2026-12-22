package live.mehiz.mpvkt.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Applies a layered progressive-blur tinted scrim suitable for top or bottom player overlays.
 *
 * Apply this modifier to a dedicated scrim background layer rather than wrapping crisp icons or
 * text, because Compose 1.13's draw-phase [Modifier.blur] blurs the composable's own content.
 *
 * On API 33+ when [enabled] is true and [isHdrPassthrough] is false (and [isActivelyDragging] is
 * false to avoid stacking live blur work during 120Hz drags), this applies
 * `Modifier.blur { blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops) }` before drawing the
 * tinted vertical gradient so the scrim edge dissolves smoothly. Otherwise it falls back to a
 * lightweight translucent vertical gradient scrim.
 */
fun Modifier.expressiveProgressiveScrim(
  enabled: Boolean,
  isHdrPassthrough: Boolean,
  fromTop: Boolean,
  tintColor: Color = FogColors.PlayerScrimBase,
  maxBlurRadius: Dp = FogDimensions.MaxScrimBlurRadius,
  isActivelyDragging: Boolean = false,
): Modifier {
  val useProgressiveBlur = enabled &&
    !isHdrPassthrough &&
    !isActivelyDragging &&
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
  val edgeAlpha = if (useProgressiveBlur) FogAlpha.ScrimBlurEdge else FogAlpha.ScrimSolidEdge
  val midAlpha = if (useProgressiveBlur) FogAlpha.ScrimBlurMid else FogAlpha.ScrimSolidMid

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
        BlurStop(fraction = 0.58f, radius = maxBlurRadius * 0.35f),
        BlurStop(fraction = 1f, radius = 0.dp),
      )
    } else {
      listOf(
        BlurStop(fraction = 0f, radius = 0.dp),
        BlurStop(fraction = 0.42f, radius = maxBlurRadius * 0.35f),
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

/**
 * Soft radial vignette behind the open floating center transport so buttons stay crisp over
 * bright HDR highlights without muddying the surrounding frame.
 */
fun Modifier.expressiveCenterVignette(
  vignetteColor: Color = FogColors.PlayerCenterVignette,
): Modifier = this.background(
  Brush.radialGradient(
    colors = listOf(
      vignetteColor,
      vignetteColor.copy(alpha = vignetteColor.alpha * 0.45f),
      Color.Transparent,
    ),
  ),
)
