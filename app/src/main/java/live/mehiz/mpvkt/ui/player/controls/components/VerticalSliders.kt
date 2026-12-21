package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.spacing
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

  val targetNormalHeight by animateFloatAsState(
    targetValue = percentage(coercedValue, range) * normalFraction,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "vsliderheight",
  )

  Box(
    modifier = modifier
      .height(136.dp)
      .aspectRatio(0.18f)
      .clip(RoundedCornerShape(16.dp))
      .background(Color.White.copy(alpha = 0.16f)),
    contentAlignment = Alignment.BottomCenter,
  ) {
    if (hasBoostZone) {
      // Visual boost zone (>100% up to cap/200%) tinted subtly at top
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .fillMaxHeight(boostZoneFraction)
          .background(overflowColor.copy(alpha = 0.18f)),
      )
      // Divider line marking the 100% threshold
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = (136 * normalFraction).dp)
          .fillMaxWidth()
          .height(1.5.dp)
          .background(Color.White.copy(alpha = 0.65f)),
      )
    }

    Box(
      Modifier
        .fillMaxWidth()
        .fillMaxHeight(targetNormalHeight)
        .background(fillColor),
    )

    if (overflowRange != null && overflowRange.endInclusive > overflowRange.start && overflowValue != null) {
      val overflowFraction by animateFloatAsState(
        targetValue = percentage(
          overflowValue.coerceIn(overflowRange.start, overflowRange.endInclusive),
          overflowRange,
        ),
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "vslideroverflowheight",
      )
      if (overflowFraction > 0f) {
        Box(
          Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = (136 * normalFraction).dp)
            .fillMaxWidth()
            .fillMaxHeight(overflowFraction * boostZoneFraction)
            .background(overflowColor),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
  val shape = RoundedCornerShape(24.dp)

  Column(
    modifier = modifier
      .clip(shape)
      .background(Color.Black.copy(alpha = 0.56f))
      .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), shape)
      .padding(horizontal = MaterialTheme.spacing.small, vertical = MaterialTheme.spacing.small),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = stringResource(R.string.value_percentage_int, percent),
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      fontWeight = FontWeight.SemiBold,
      color = Color.White,
      textAlign = TextAlign.Center,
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
      tint = Color.White,
      modifier = Modifier.size(20.dp),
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
  val shape = RoundedCornerShape(24.dp)
  val accentColor = if (isBoostActive) MaterialTheme.colorScheme.tertiary else Color.White

  Column(
    modifier = modifier
      .clip(shape)
      .background(Color.Black.copy(alpha = 0.56f))
      .border(
        BorderStroke(
          width = 1.dp,
          color = if (isBoostActive) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
          } else {
            Color.White.copy(alpha = 0.14f)
          },
        ),
        shape,
      )
      .padding(horizontal = MaterialTheme.spacing.small, vertical = MaterialTheme.spacing.small),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    Text(
      text = if (isBoostActive && displayAsPercentage) {
        stringResource(R.string.player_volume_boost_label, (volumePercent + boostVolume).coerceAtLeast(100))
      } else {
        getVolumeSliderText(safeVolume, mpvVolume, boostVolume, volumePercent, displayAsPercentage)
      },
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      fontWeight = if (isBoostActive) FontWeight.Bold else FontWeight.SemiBold,
      color = accentColor,
      textAlign = TextAlign.Center,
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
      modifier = Modifier.size(20.dp),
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
