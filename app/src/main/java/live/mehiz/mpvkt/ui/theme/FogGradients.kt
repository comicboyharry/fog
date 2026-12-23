package live.mehiz.mpvkt.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance

/**
 * Reusable atmospheric gradient brushes and scrims for FOG.
 *
 * Uses pure Compose Canvas / Brush APIs so rendering stays `minSdk 24` safe without AGSL
 * `RuntimeShader` requirements on older Android releases.
 */
object FogGradients {
  // 13-stop cubic-eased scrim curve to prevent Mach banding on bright HDR video frames
  private val EasedScrimStops: List<Pair<Float, Float>> = listOf(
    0.00f to 1.00f,
    0.19f to 0.738f,
    0.34f to 0.541f,
    0.47f to 0.382f,
    0.565f to 0.278f,
    0.65f to 0.194f,
    0.73f to 0.126f,
    0.802f to 0.075f,
    0.861f to 0.042f,
    0.91f to 0.021f,
    0.952f to 0.008f,
    0.982f to 0.002f,
    1.00f to 0.00f,
  )

  private val BrandHeroBrushDark: Brush = Brush.linearGradient(
    colors = listOf(
      Color(0xFF37143F),
      Color(0xFF693A72),
      Color(0xFF3A4152),
    ),
    start = Offset.Zero,
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
  )

  private val BrandHeroBrushLight: Brush = Brush.linearGradient(
    colors = listOf(
      Color(0xFF693A72),
      Color(0xFF525C71),
    ),
    start = Offset.Zero,
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
  )

  private val DefaultThumbnailTopScrim: Brush = buildEasedVerticalScrim(
    baseColor = Color.Black,
    edgeAlpha = 0.42f,
    fromTop = true,
  )

  private val DefaultThumbnailBottomScrim: Brush = buildEasedVerticalScrim(
    baseColor = Color.Black,
    edgeAlpha = 0.68f,
    fromTop = false,
  )

  fun easedVerticalScrim(
    baseColor: Color,
    edgeAlpha: Float,
    fromTop: Boolean,
  ): Brush = buildEasedVerticalScrim(baseColor, edgeAlpha, fromTop)

  fun brandHeroBrush(isDark: Boolean): Brush =
    if (isDark) BrandHeroBrushDark else BrandHeroBrushLight

  fun cardSurfaceSheen(tint: Color): Brush = Brush.verticalGradient(
    colors = listOf(
      tint.copy(alpha = 0.06f),
      Color.Transparent,
    ),
  )

  fun thumbnailTopScrim(
    baseColor: Color = Color.Black,
    edgeAlpha: Float = 0.42f,
  ): Brush = if (baseColor == Color.Black && edgeAlpha == 0.42f) {
    DefaultThumbnailTopScrim
  } else {
    buildEasedVerticalScrim(baseColor = baseColor, edgeAlpha = edgeAlpha, fromTop = true)
  }

  fun thumbnailBottomScrim(
    baseColor: Color = Color.Black,
    edgeAlpha: Float = 0.68f,
  ): Brush = if (baseColor == Color.Black && edgeAlpha == 0.68f) {
    DefaultThumbnailBottomScrim
  } else {
    buildEasedVerticalScrim(baseColor = baseColor, edgeAlpha = edgeAlpha, fromTop = false)
  }

  fun shimmerSheenColors(
    base: Color,
    highlight: Color,
  ): List<Color> = listOf(base, highlight, base)

  private fun buildEasedVerticalScrim(
    baseColor: Color,
    edgeAlpha: Float,
    fromTop: Boolean,
  ): Brush {
    val clampedEdge = edgeAlpha.coerceIn(0f, 1f)
    val stops = if (fromTop) {
      Array(EasedScrimStops.size) { index ->
        val (fraction, factor) = EasedScrimStops[index]
        fraction to baseColor.copy(alpha = factor * clampedEdge)
      }
    } else {
      Array(EasedScrimStops.size) { index ->
        val (fraction, factor) = EasedScrimStops[EasedScrimStops.lastIndex - index]
        (1f - fraction) to baseColor.copy(alpha = factor * clampedEdge)
      }
    }
    return Brush.verticalGradient(colorStops = *stops)
  }
}

/**
 * Static 3-radial plum / slate-mist / faint amber atmospheric wash built inside [drawWithCache]
 * so frames perform zero allocations and stay OLED-safe when [isAmoled] is enabled.
 */
@Composable
fun Modifier.fogAtmosphericWash(isAmoled: Boolean = false): Modifier {
  val scheme = MaterialTheme.colorScheme
  val primary = scheme.primary
  val secondary = scheme.secondary
  val tertiary = scheme.tertiary
  val isDark = scheme.background.luminance() < 0.5f

  val primaryAlpha = when {
    isAmoled -> 0.10f
    isDark -> 0.16f
    else -> 0.12f
  }
  val secondaryAlpha = when {
    isAmoled -> 0.06f
    isDark -> 0.12f
    else -> 0.10f
  }
  val tertiaryAlpha = when {
    isAmoled -> 0.03f
    isDark -> 0.06f
    else -> 0.04f
  }

  return drawWithCache {
    val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
    val primaryBrush = Brush.radialGradient(
      colors = listOf(primary.copy(alpha = primaryAlpha), Color.Transparent),
      center = Offset(size.width * 0.14f, size.height * 0.08f),
      radius = maxDim * 0.85f,
    )
    val secondaryBrush = Brush.radialGradient(
      colors = listOf(secondary.copy(alpha = secondaryAlpha), Color.Transparent),
      center = Offset(size.width * 0.88f, size.height * 0.06f),
      radius = maxDim * 0.75f,
    )
    val tertiaryBrush = Brush.radialGradient(
      colors = listOf(tertiary.copy(alpha = tertiaryAlpha), Color.Transparent),
      center = Offset(size.width * 0.52f, size.height * 0.78f),
      radius = maxDim * 0.60f,
    )
    onDrawBehind {
      drawRect(brush = primaryBrush)
      drawRect(brush = secondaryBrush)
      drawRect(brush = tertiaryBrush)
    }
  }
}

/**
 * Contains the `@ExperimentalMaterial3ExpressiveApi` opt-in for decorative [MaterialShapes]
 * used strictly on brand emblems and empty states.
 */
object FogDecorativeShapes {
  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun softBurst(): Shape = MaterialShapes.SoftBurst.toShape()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun cookie9Sided(): Shape = MaterialShapes.Cookie9Sided.toShape()

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun clover4Leaf(): Shape = MaterialShapes.Clover4Leaf.toShape()
}
