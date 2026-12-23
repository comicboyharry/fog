package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import kotlin.math.abs
import kotlin.math.roundToInt

fun percentage(value: Float, range: ClosedFloatingPointRange<Float>): Float {
  val span = range.endInclusive - range.start
  if (span <= 0f) return 0f
  return ((value - range.start) / span).coerceIn(0f, 1f)
}

fun percentage(value: Int, range: ClosedRange<Int>): Float {
  val span = range.endInclusive - range.start
  if (span <= 0) return 0f
  return ((value - range.start).toFloat() / span).coerceIn(0f, 1f)
}

/**
 * Draw-phase vertical level indicator used for brightness and volume/boost gesture HUD pills.
 * Animates exclusively inside [Canvas] for zero layout passes during 120Hz drags.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VerticalSlider(
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  modifier: Modifier = Modifier,
  overflowValue: Float? = null,
  overflowRange: ClosedFloatingPointRange<Float>? = null,
  fillColor: Color = MaterialTheme.colorScheme.primary,
  overflowColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val coercedValue = value.coerceIn(range.start, range.endInclusive)
  val hasBoostZone = overflowRange != null && overflowRange.endInclusive > overflowRange.start
  val normalFraction = if (hasBoostZone) 0.65f else 1f
  val boostZoneFraction = 1f - normalFraction

  val normalHeightState = animateFloatAsState(
    targetValue = percentage(coercedValue, range) * normalFraction,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "vsliderheight",
  )

  val targetOverflow = if (overflowRange != null && overflowRange.endInclusive > overflowRange.start &&
    overflowValue != null
  ) {
    percentage(
      overflowValue.coerceIn(overflowRange.start, overflowRange.endInclusive),
      overflowRange,
    )
  } else {
    0f
  }
  val overflowHeightState = animateFloatAsState(
    targetValue = targetOverflow,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "vslideroverflowheight",
  )

  val trackColor = FogColors.PlayerInactiveTrack
  val thresholdColor = FogColors.PlayerContent.copy(alpha = 0.65f)

  Canvas(
    modifier = modifier
      .height(FogDimensions.VerticalSliderHeight)
      .width(FogDimensions.VerticalSliderWidth)
      .clip(FogShapes.CardCompact)
      .background(trackColor),
  ) {
    val w = size.width
    val h = size.height

    if (hasBoostZone) {
      val boostZoneH = h * boostZoneFraction
      drawRect(
        color = overflowColor.copy(alpha = 0.18f),
        topLeft = Offset.Zero,
        size = Size(w, boostZoneH),
      )
      drawLine(
        color = thresholdColor,
        start = Offset(0f, boostZoneH),
        end = Offset(w, boostZoneH),
        strokeWidth = 1.5.dp.toPx(),
      )
    }

    val normalH = (h * normalHeightState.value.coerceIn(0f, 1f))
    if (normalH > 0f) {
      drawRect(
        color = fillColor,
        topLeft = Offset(0f, h - normalH),
        size = Size(w, normalH),
      )
    }

    val overflowFrac = overflowHeightState.value.coerceIn(0f, 1f)
    if (hasBoostZone && overflowFrac > 0f) {
      val overflowH = h * overflowFrac * boostZoneFraction
      val baseY = h * boostZoneFraction
      drawRect(
        color = overflowColor,
        topLeft = Offset(0f, baseY - overflowH),
        size = Size(w, overflowH),
      )
    }
  }
}

@Composable
fun VerticalSlider(
  value: Int,
  range: ClosedRange<Int>,
  modifier: Modifier = Modifier,
  overflowValue: Int? = null,
  overflowRange: ClosedRange<Int>? = null,
  fillColor: Color = MaterialTheme.colorScheme.primary,
  overflowColor: Color = MaterialTheme.colorScheme.tertiary,
) {
  val floatRange = range.start.toFloat()..range.endInclusive.toFloat()
  val floatOverflowRange = overflowRange?.let { it.start.toFloat()..it.endInclusive.toFloat() }
  VerticalSlider(
    value = value.toFloat(),
    range = floatRange,
    modifier = modifier,
    overflowValue = overflowValue?.toFloat(),
    overflowRange = floatOverflowRange,
    fillColor = fillColor,
    overflowColor = overflowColor,
  )
}

@Composable
fun BrightnessSlider(brightness: Float, range: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier) {
  val safeBrightness = brightness.coerceIn(range.start, range.endInclusive)
  val percent = (percentage(safeBrightness, range) * 100f).roundToInt()
  val pillColor = FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)

  Column(
    modifier = modifier
      .widthIn(min = FogDimensions.GesturePillWidth)
      .clip(FogShapes.Pill)
      .background(pillColor)
      .border(BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerSheenBorder), FogShapes.Pill)
      .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Medium),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    Text(
      text = stringResource(R.string.value_percentage_int, percent),
      style = MaterialTheme.typography.labelSmall.tabularSemiBold(),
      color = FogColors.PlayerContent,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
    VerticalSlider(
      value = safeBrightness,
      range = range,
      fillColor = MaterialTheme.colorScheme.secondary,
    )
    Icon(
      imageVector = when (percentage(safeBrightness, range)) {
        in 0f..0.3f -> Icons.Default.BrightnessLow
        in 0.3f..0.6f -> Icons.Default.BrightnessMedium
        in 0.6f..1f -> Icons.Default.BrightnessHigh
        else -> Icons.Default.BrightnessMedium
      },
      contentDescription = null,
      tint = FogColors.PlayerContent,
      modifier = Modifier.size(FogDimensions.IconMedium),
    )
  }
}

@Composable
fun VolumeSlider(
  volume: Int,
  mpvVolume: Int,
  range: ClosedRange<Int>,
  boostRange: ClosedRange<Int>?,
  modifier: Modifier = Modifier,
  displayAsPercentage: Boolean = false,
) {
  val safeVolume = volume.coerceIn(range.start, range.endInclusive)
  val volumePercent = (percentage(safeVolume, range) * 100).roundToInt()
  val boostVolume = mpvVolume - 100
  val isBoostActive = boostVolume > 0
  val isFullSystemBoost = isBoostActive && volumePercent >= 100
  val accentColor = if (isBoostActive) MaterialTheme.colorScheme.tertiary else FogColors.PlayerContent
  val pillColor = FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)

  Column(
    modifier = modifier
      .widthIn(min = FogDimensions.GesturePillWidth)
      .clip(FogShapes.Pill)
      .background(pillColor)
      .border(
        BorderStroke(
          width = FogDimensions.HairlineBorder,
          color = if (isBoostActive) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
          } else {
            FogColors.PlayerSheenBorder
          },
        ),
        FogShapes.Pill,
      )
      .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Medium),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    Text(
      text = if (isFullSystemBoost && displayAsPercentage) {
        stringResource(R.string.player_volume_boost_label, mpvVolume)
      } else {
        getVolumeSliderText(safeVolume, mpvVolume, boostVolume, volumePercent, displayAsPercentage)
      },
      style = MaterialTheme.typography.labelSmall.tabularSemiBold().copy(
        fontWeight = if (isBoostActive) FontWeight.Bold else FontWeight.SemiBold,
      ),
      color = accentColor,
      textAlign = TextAlign.Center,
      maxLines = 1,
    )
    VerticalSlider(
      value = if (displayAsPercentage) volumePercent else safeVolume,
      range = if (displayAsPercentage) 0..100 else range,
      overflowValue = boostVolume.coerceAtLeast(0),
      overflowRange = boostRange?.takeIf { it.endInclusive > it.start },
      fillColor = MaterialTheme.colorScheme.primary,
      overflowColor = MaterialTheme.colorScheme.tertiary,
    )
    Icon(
      imageVector = when (volumePercent) {
        0 -> Icons.AutoMirrored.Default.VolumeOff
        in 0..30 -> Icons.AutoMirrored.Default.VolumeMute
        in 30..60 -> Icons.AutoMirrored.Default.VolumeDown
        else -> Icons.AutoMirrored.Default.VolumeUp
      },
      contentDescription = null,
      tint = accentColor,
      modifier = Modifier.size(FogDimensions.IconMedium),
    )
  }
}

val getVolumeSliderText: @Composable (Int, Int, Int, Int, Boolean) -> String =
  { volume, mpvVolume, boostVolume, percentage, displayAsPercentage ->
    when (mpvVolume - 100) {
      0 -> if (displayAsPercentage) {
        stringResource(R.string.value_percentage_int, percentage)
      } else {
        "$volume"
      }

      in 0..1000 -> {
        if (displayAsPercentage) {
          stringResource(R.string.volume_slider_percentage_positive_boost, percentage, boostVolume)
        } else {
          stringResource(R.string.volume_slider_steps_positive_boost, volume, boostVolume)
        }
      }

      in -100..-1 -> {
        if (displayAsPercentage) {
          stringResource(R.string.volume_slider_percentage_negative_boost, percentage, abs(boostVolume))
        } else {
          stringResource(R.string.volume_slider_steps_negative_boost, volume, abs(boostVolume))
        }
      }

      else -> {
        if (displayAsPercentage) {
          stringResource(R.string.volume_slider_percentage_other, percentage, boostVolume)
        } else {
          stringResource(R.string.volume_slider_steps_other, volume, boostVolume)
        }
      }
    }
  }
