package live.mehiz.mpvkt.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import kotlin.math.roundToInt

private const val MAX_DISCRETE_SLIDER_SPAN = 20
private const val FLOAT_DEFAULT_PRECISION = 100f
private const val FLOAT_FINE_PRECISION = 1000f

/**
 * Shared Pixel-native slider header with left-aligned label and right-aligned tabular numeric
 * readout so values never jitter horizontally while dragging at 60/120Hz.
 */
@Composable
fun SliderValueHeader(
  label: String,
  valueText: String,
  modifier: Modifier = Modifier,
  icon: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    if (icon != null) {
      icon()
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = valueText,
      style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.End,
      maxLines = 1,
      modifier = Modifier.widthIn(min = FogDimensions.SliderValueMinWidth),
    )
  }
}

@Composable
fun SliderItem(
  label: String,
  value: Int,
  valueText: String,
  onChange: (Int) -> Unit,
  max: Int,
  modifier: Modifier = Modifier,
  min: Int = 0,
  onChangeFinished: (() -> Unit)? = null,
  valueFormatter: ((Int) -> String)? = null,
  compact: Boolean = false,
  icon: @Composable (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  val span = (max - min).coerceAtLeast(1)
  var isDragging by remember { mutableStateOf(false) }
  var localValue by remember { mutableFloatStateOf(value.coerceIn(min, max).toFloat()) }
  var lastEmitted by remember { mutableFloatStateOf(value.coerceIn(min, max).toFloat()) }

  LaunchedEffect(value, isDragging) {
    if (!isDragging) {
      val synced = value.coerceIn(min, max).toFloat()
      localValue = synced
      lastEmitted = synced
    }
  }

  val displayedInt = localValue.roundToInt().coerceIn(min, max)
  val displayedText = if (isDragging) {
    valueFormatter?.invoke(displayedInt) ?: displayedInt.toString()
  } else {
    valueText
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = if (compact) FogSpacing.Small else MaterialTheme.spacing.medium,
        vertical = if (compact) FogSpacing.None else MaterialTheme.spacing.extraSmall,
      ),
  ) {
    SliderValueHeader(
      label = label,
      valueText = displayedText,
      icon = icon,
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .then(if (compact) Modifier.height(FogDimensions.CompactSliderHeight) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      Slider(
        value = localValue,
        onValueChange = { raw ->
          isDragging = true
          localValue = raw.coerceIn(min.toFloat(), max.toFloat())
          val snapped = localValue.roundToInt().coerceIn(min, max)
          val previous = lastEmitted.roundToInt()
          if (snapped != previous) {
            lastEmitted = snapped.toFloat()
            if (snapped == 0 || snapped == min || snapped == max) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onChange(snapped)
          }
        },
        onValueChangeFinished = {
          isDragging = false
          val finalValue = localValue.roundToInt().coerceIn(min, max)
          localValue = finalValue.toFloat()
          lastEmitted = finalValue.toFloat()
          onChange(finalValue)
          onChangeFinished?.invoke()
        },
        valueRange = min.toFloat()..max.toFloat(),
        steps = if (span in 2..MAX_DISCRETE_SLIDER_SPAN) span - 1 else 0,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
fun SliderItem(
  label: String,
  value: Float,
  valueText: String,
  onChange: (Float) -> Unit,
  max: Float,
  modifier: Modifier = Modifier,
  steps: Int = 0,
  min: Float = 0f,
  onChangeFinished: (() -> Unit)? = null,
  valueFormatter: ((Float) -> String)? = null,
  compact: Boolean = false,
  icon: @Composable (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  val precision = if (max - min < 0.5f) FLOAT_FINE_PRECISION else FLOAT_DEFAULT_PRECISION
  var isDragging by remember { mutableStateOf(false) }
  var localValue by remember { mutableFloatStateOf(value.coerceIn(min, max)) }
  var lastEmitted by remember {
    mutableFloatStateOf(
      ((value.coerceIn(min, max) * precision).roundToInt() / precision).coerceIn(min, max),
    )
  }
  var lastBoundaryTick by remember { mutableStateOf<Float?>(null) }

  LaunchedEffect(value, isDragging, precision) {
    if (!isDragging) {
      val synced = value.coerceIn(min, max)
      localValue = synced
      lastEmitted = ((synced * precision).roundToInt() / precision).coerceIn(min, max)
    }
  }

  val displayedText = if (isDragging) {
    valueFormatter?.invoke(localValue) ?: String.format(java.util.Locale.US, "%.2f", localValue)
  } else {
    valueText
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = if (compact) FogSpacing.Small else MaterialTheme.spacing.medium,
        vertical = if (compact) FogSpacing.None else MaterialTheme.spacing.extraSmall,
      ),
  ) {
    SliderValueHeader(
      label = label,
      valueText = displayedText,
      icon = icon,
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .then(if (compact) Modifier.height(FogDimensions.CompactSliderHeight) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      Slider(
        value = localValue,
        onValueChange = { raw ->
          isDragging = true
          val clamped = raw.coerceIn(min, max)
          val snapped = ((clamped * precision).roundToInt() / precision).coerceIn(min, max)
          localValue = clamped
          val hitBoundary = when {
            clamped == min -> min
            clamped == max -> max
            else -> null
          }
          if (hitBoundary != null && hitBoundary != lastBoundaryTick) {
            lastBoundaryTick = hitBoundary
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          } else if (hitBoundary == null) {
            lastBoundaryTick = null
          }
          if (snapped != lastEmitted) {
            lastEmitted = snapped
            onChange(snapped)
          }
        },
        onValueChangeFinished = {
          isDragging = false
          lastBoundaryTick = null
          val finalValue = ((localValue * precision).roundToInt() / precision).coerceIn(min, max)
          localValue = finalValue
          lastEmitted = finalValue
          onChange(finalValue)
          onChangeFinished?.invoke()
        },
        valueRange = min..max,
        steps = steps,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
fun VerticalSliderItem(
  label: String,
  value: Int,
  valueText: String,
  onChange: (Int) -> Unit,
  max: Int,
  modifier: Modifier = Modifier,
  min: Int = 0,
  icon: @Composable () -> Unit = {},
) {
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = modifier
      .fillMaxHeight()
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.larger),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    icon()
    VerticalSlider(
      value = value,
      min = min,
      max = max,
      onValueChange = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onChange(it)
      },
      modifier = Modifier.weight(1f),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
fun VerticalSlider(value: Int, min: Int, max: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
  var isDragging by remember { mutableStateOf(false) }
  var localValue by remember { mutableFloatStateOf(value.coerceIn(min, max).toFloat()) }
  LaunchedEffect(value, isDragging) {
    if (!isDragging) localValue = value.coerceIn(min, max).toFloat()
  }
  Slider(
    modifier = modifier
      .graphicsLayer {
        rotationZ = 270f
        transformOrigin = TransformOrigin(0f, 0f)
      }
      .layout { measurable, constraints ->
        val placeable = measurable.measure(
          Constraints(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth,
          ),
        )
        layout(placeable.height, placeable.width) {
          placeable.place(-placeable.width, 0)
        }
      }
      .width(180.dp)
      .height(FogDimensions.MinTouchTarget),
    value = localValue,
    valueRange = min.toFloat()..max.toFloat(),
    onValueChange = {
      isDragging = true
      localValue = it
      onValueChange(it.roundToInt())
    },
    onValueChangeFinished = {
      isDragging = false
      onValueChange(localValue.roundToInt())
    },
  )
}

@Preview
@Composable
private fun PreviewVerticalSliderItem() {
  VerticalSliderItem(
    "Level",
    1,
    "2",
    {},
    5,
  )
}
