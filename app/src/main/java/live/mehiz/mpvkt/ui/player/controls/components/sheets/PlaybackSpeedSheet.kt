package live.mehiz.mpvkt.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveMorphChip
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.PlayerSheet
import live.mehiz.mpvkt.presentation.components.SliderItem
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.spacing
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private val StandardSpeedPresets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 4.0f)

@Composable
fun PlaybackSpeedSheet(
  speed: Float,
  pitchCorrection: Boolean,
  onPitchCorrectionChange: (Boolean) -> Unit,
  speedPresets: ImmutableList<Float>,
  onSpeedChange: (Float) -> Unit,
  onAddSpeedPreset: (Float) -> Unit,
  onRemoveSpeedPreset: (Float) -> Unit,
  onResetPresets: () -> Unit,
  onMakeDefault: (Float) -> Unit,
  onResetDefault: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  PlayerSheet(onDismissRequest = onDismissRequest) {
    Column(
      modifier
        .verticalScroll(rememberScrollState())
        .padding(vertical = MaterialTheme.spacing.medium),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    ) {
      SliderItem(
        label = stringResource(id = R.string.player_sheets_speed_slider_label),
        value = speed,
        valueText = stringResource(id = R.string.player_speed, speed),
        valueFormatter = { v -> String.format(java.util.Locale.US, "%.2fx", v) },
        onChange = onSpeedChange,
        max = 4f,
        min = 0.25f,
      )
      Text(
        text = stringResource(R.string.power_speed_quick_presets),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium),
      )
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      ) {
        items(
          items = StandardSpeedPresets,
          key = { "std_$it" },
          contentType = { "speed_preset" },
        ) { preset ->
          ExpressiveMorphChip(
            label = stringResource(R.string.player_speed, preset),
            selected = abs(speed - preset) < 0.01f,
            onClick = { onSpeedChange(preset) },
            tone = ExpressiveTone.Secondary,
            useTabularNumbers = true,
          )
        }
      }
      val normalizedSpeed = speed.toFixed(2)
      val isCurrentSpeedSaved = speedPresets.any { abs(it.toFixed(2) - normalizedSpeed) < 0.005f }
      Text(
        text = stringResource(R.string.player_speed_custom_presets),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium),
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = MaterialTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        ExpressiveTonalIconButton(
          icon = Icons.Default.RestartAlt,
          contentDescription = stringResource(R.string.generic_reset),
          onClick = onResetPresets,
          tone = ExpressiveTone.Neutral,
        )
        LazyRow(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          items(
            items = speedPresets,
            key = { "custom_$it" },
            contentType = { "custom_speed_preset" },
          ) { preset ->
            Row(
              modifier = Modifier.animateItem(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
            ) {
              ExpressiveMorphChip(
                label = stringResource(R.string.player_speed, preset),
                selected = abs(speed - preset) < 0.01f,
                onClick = { onSpeedChange(preset) },
                tone = ExpressiveTone.Secondary,
                useTabularNumbers = true,
              )
              ExpressiveTonalIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.generic_remove),
                onClick = { onRemoveSpeedPreset(preset.toFixed(2)) },
                tone = ExpressiveTone.Neutral,
                iconSize = FogDimensions.IconSmall,
              )
            }
          }
        }
        ExpressiveTonalIconButton(
          icon = Icons.Default.Add,
          contentDescription = stringResource(R.string.generic_add),
          onClick = { onAddSpeedPreset(normalizedSpeed) },
          tone = ExpressiveTone.Secondary,
          enabled = !isCurrentSpeedSaved,
        )
      }
      ProvidePreferenceLocals {
        SwitchPreference(
          value = pitchCorrection,
          onValueChange = onPitchCorrectionChange,
          title = { Text(text = stringResource(id = R.string.pref_audio_pitch_correction_title)) },
          summary = { Text(text = stringResource(id = R.string.pref_audio_pitch_correction_summary)) },
        )
      }
      Row(
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        ExpressiveTonalPillButton(
          label = stringResource(id = R.string.player_sheets_speed_make_default),
          onClick = { onMakeDefault(speed) },
          tone = ExpressiveTone.Primary,
          selected = true,
          modifier = Modifier.weight(1f),
        )
        ExpressiveTonalIconButton(
          icon = Icons.Default.RestartAlt,
          contentDescription = stringResource(R.string.generic_reset),
          onClick = onResetDefault,
          tone = ExpressiveTone.Secondary,
        )
      }
    }
  }
}

fun Float.toFixed(precision: Int = 1): Float {
  val factor = 10.0f.pow(precision)
  return (this * factor).roundToInt() / factor
}
