package live.mehiz.mpvkt.presentation.components

import androidx.annotation.IntRange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import live.mehiz.mpvkt.ui.theme.spacing
import kotlin.math.roundToInt

@Composable
fun TintedSliderItem(
  label: String,
  value: Int,
  valueText: String,
  onChange: (Int) -> Unit,
  max: Int,
  tint: Color,
  modifier: Modifier = Modifier,
  min: Int = 0,
  onChangeFinished: (() -> Unit)? = null,
  icon: @Composable (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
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

  val displayedText = if (isDragging) {
    localValue.roundToInt().coerceIn(min, max).toString()
  } else {
    valueText
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.extraSmall,
      ),
  ) {
    SliderValueHeader(
      label = label,
      valueText = displayedText,
      icon = icon,
    )
    TintedSlider(
      value = localValue,
      onValueChange = { raw ->
        isDragging = true
        localValue = raw.coerceIn(min.toFloat(), max.toFloat())
        val snapped = localValue.roundToInt().coerceIn(min, max)
        if (snapped != lastEmitted.roundToInt()) {
          lastEmitted = snapped.toFloat()
          if (snapped == min || snapped == max) {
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
      modifier = Modifier.fillMaxWidth(),
      valueRange = min.toFloat()..max.toFloat(),
      steps = 0,
      tint = tint,
    )
  }
}

@Composable
fun TintedSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  @IntRange steps: Int = 0,
  onValueChangeFinished: (() -> Unit)? = null,
  tint: Color = MaterialTheme.colorScheme.primaryContainer,
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
  val colors = remember(tint) { generateSliderColors(tint) }
  Slider(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    valueRange = valueRange,
    steps = steps,
    onValueChangeFinished = onValueChangeFinished,
    colors = colors,
    interactionSource = interactionSource,
  )
}

@Preview
@Composable
private fun PreviewTintedSliderRed() {
  TintedSlider(
    0.5f,
    {},
    tint = Color.Red,
  )
}

@Preview
@Composable
private fun PreviewTintedSliderItemRed() {
  TintedSliderItem(
    "Red",
    128,
    "128",
    {},
    255,
    tint = Color.Red,
  )
}

fun generateSliderColors(baseColor: Color): SliderColors {
  fun darken(color: Color, factor: Float): Color {
    val red = (color.red * factor).coerceIn(0f, 1f)
    val green = (color.green * factor).coerceIn(0f, 1f)
    val blue = (color.blue * factor).coerceIn(0f, 1f)
    return Color(red, green, blue, color.alpha)
  }

  fun lighten(color: Color, factor: Float): Color {
    val red = (color.red + (1f - color.red) * factor).coerceIn(0f, 1f)
    val green = (color.green + (1f - color.green) * factor).coerceIn(0f, 1f)
    val blue = (color.blue + (1f - color.blue) * factor).coerceIn(0f, 1f)
    return Color(red, green, blue, color.alpha)
  }

  return SliderColors(
    thumbColor = baseColor,
    activeTrackColor = lighten(baseColor, 0.2f),
    activeTickColor = lighten(baseColor, 0.4f),
    inactiveTrackColor = darken(baseColor, 0.2f),
    inactiveTickColor = darken(baseColor, 0.4f),
    disabledThumbColor = baseColor.copy(alpha = 0.5f),
    disabledActiveTrackColor = lighten(baseColor, 0.2f).copy(alpha = 0.5f),
    disabledActiveTickColor = lighten(baseColor, 0.4f).copy(alpha = 0.5f),
    disabledInactiveTrackColor = darken(baseColor, 0.2f).copy(alpha = 0.5f),
    disabledInactiveTickColor = darken(baseColor, 0.4f).copy(alpha = 0.5f),
  )
}
