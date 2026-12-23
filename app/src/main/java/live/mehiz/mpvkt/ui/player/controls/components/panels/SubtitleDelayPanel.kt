package live.mehiz.mpvkt.ui.player.controls.components.panels

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import kotlinx.coroutines.delay
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.OutlinedNumericChooser
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import kotlin.math.round

@Composable
fun SubtitleDelayPanel(
  delayMs: Int,
  secondaryDelayMs: Int,
  speed: Double,
  onSpeedChange: (Double) -> Unit,
  onDelayChange: (Int) -> Unit,
  onSecondaryDelayChange: (Int) -> Unit,
  onApply: () -> Unit,
  onReset: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onDismissRequest)
  var affectedSubtitle by remember { mutableStateOf(SubtitleDelayType.Primary) }
  AdaptiveDelayPanelContainer(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
  ) {
    SubtitleDelayCard(
      delayMs = if (affectedSubtitle == SubtitleDelayType.Secondary) secondaryDelayMs else delayMs,
      onDelayChange = {
        when (affectedSubtitle) {
          SubtitleDelayType.Both -> {
            onDelayChange(it)
            onSecondaryDelayChange(it)
          }

          SubtitleDelayType.Primary -> onDelayChange(it)

          else -> onSecondaryDelayChange(it)
        }
      },
      speed = speed.toFloat(),
      onSpeedChange = { onSpeedChange(round(it * 1000) / 1000.0) },
      affectedSubtitle = affectedSubtitle,
      onTypeChange = { affectedSubtitle = it },
      onApply = onApply,
      onReset = onReset,
      onClose = onDismissRequest,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
fun SubtitleDelayCard(
  delayMs: Int,
  onDelayChange: (Int) -> Unit,
  speed: Float,
  onSpeedChange: (Float) -> Unit,
  affectedSubtitle: SubtitleDelayType,
  onTypeChange: (SubtitleDelayType) -> Unit,
  onApply: () -> Unit,
  onReset: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isTiming by remember { mutableStateOf(false) }
  DelayCard(
    delayMs = delayMs,
    onDelayChange = onDelayChange,
    onApply = onApply,
    onReset = onReset,
    onTimingStateChange = { isTiming = it },
    title = {
      SubtitleDelayTitle(
        affectedSubtitle = affectedSubtitle,
        onClose = onClose,
        onTypeChange = onTypeChange,
        typeSwitchEnabled = !isTiming,
      )
    },
    extraSettings = {
      when (affectedSubtitle) {
        SubtitleDelayType.Primary -> {
          OutlinedNumericChooser(
            label = { Text(stringResource(R.string.player_sheets_sub_delay_card_speed)) },
            value = speed,
            onChange = onSpeedChange,
            max = 10f,
            step = .01f,
            min = .1f,
          )
        }

        else -> {}
      }
    },
    delayType = DelayType.Subtitle,
    modifier = modifier,
  )
}

enum class SubtitleDelayType(@StringRes val title: Int) {
  Primary(R.string.player_sheets_sub_delay_subtitle_type_primary),
  Secondary(R.string.player_sheets_sub_delay_subtitle_type_secondary),
  Both(R.string.player_sheets_sub_delay_subtitle_type_primary_and_secondary),
}

@Composable
fun DelayCard(
  delayMs: Int,
  onDelayChange: (Int) -> Unit,
  onApply: () -> Unit,
  onReset: () -> Unit,
  title: @Composable () -> Unit,
  delayType: DelayType,
  modifier: Modifier = Modifier,
  onTimingStateChange: (Boolean) -> Unit = {},
  extraSettings: @Composable ColumnScope.() -> Unit = {},
) {
  var delay by remember { mutableIntStateOf(delayMs) }
  var isDirectionPositive by remember { mutableStateOf<Boolean?>(null) }
  var wasTiming by remember { mutableStateOf(false) }
  val currentOnTimingStateChange by rememberUpdatedState(onTimingStateChange)
  val currentOnDelayChange by rememberUpdatedState(onDelayChange)

  LaunchedEffect(delayMs, isDirectionPositive) {
    if (isDirectionPositive == null) {
      delay = delayMs
    }
  }
  Card(
    shape = FogShapes.PanelCard,
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize(),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
  ) {
    Column(
      Modifier
        .verticalScroll(rememberScrollState())
        .padding(
          horizontal = FogSpacing.Medium,
          vertical = FogSpacing.Small,
        ),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
    ) {
      title()
      OutlinedNumericChooser(
        label = { Text(stringResource(R.string.player_sheets_sub_delay_card_delay)) },
        value = if (isDirectionPositive != null) delay else delayMs,
        onChange = onDelayChange,
        step = 50,
        min = Int.MIN_VALUE,
        max = Int.MAX_VALUE,
        suffix = { Text(stringResource(R.string.generic_unit_ms)) },
      )
      Column(
        modifier = Modifier.animateContentSize(),
      ) { extraSettings() }
      // true (heard -> spotted), false (spotted -> heard)
      Row(
        horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
      ) {
        LaunchedEffect(isDirectionPositive) {
          val positive = isDirectionPositive
          currentOnTimingStateChange(positive != null)
          if (positive == null) {
            if (wasTiming) {
              wasTiming = false
              currentOnDelayChange(delay)
            }
            return@LaunchedEffect
          }
          wasTiming = true
          val startingDelay = delayMs
          val timerStart = System.currentTimeMillis()
          while (true) {
            val elapsed = System.currentTimeMillis() - timerStart
            delay = startingDelay + (if (positive) elapsed else -elapsed).toInt()
            // Arbitrary delay of 20ms
            delay(20)
          }
        }
        val firstTimingActive = isDirectionPositive == (delayType == DelayType.Audio)
        val secondTimingActive = isDirectionPositive == (delayType == DelayType.Subtitle)
        ExpressiveTonalPillButton(
          label = stringResource(
            if (delayType == DelayType.Audio) {
              R.string.player_sheets_sub_delay_audio_sound_heard
            } else {
              R.string.player_sheets_sub_delay_subtitle_voice_heard
            },
          ),
          onClick = {
            isDirectionPositive = if (isDirectionPositive == null) delayType == DelayType.Audio else null
          },
          tone = ExpressiveTone.Secondary,
          selected = firstTimingActive,
          enabled = !firstTimingActive,
          shape = fogConnectedSegmentShape(index = 0, count = 2),
          modifier = Modifier.weight(1f),
        )
        ExpressiveTonalPillButton(
          label = stringResource(
            if (delayType == DelayType.Audio) {
              R.string.player_sheets_sub_delay_sound_sound_spotted
            } else {
              R.string.player_sheets_sub_delay_subtitle_text_seen
            },
          ),
          onClick = {
            isDirectionPositive = if (isDirectionPositive == null) delayType != DelayType.Audio else null
          },
          tone = ExpressiveTone.Secondary,
          selected = secondTimingActive,
          enabled = !secondTimingActive,
          shape = fogConnectedSegmentShape(index = 1, count = 2),
          modifier = Modifier.weight(1f),
        )
      }
      if (isDirectionPositive != null) {
        Text(
          text = stringResource(R.string.player_sync_tap_next),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ExpressiveTonalPillButton(
          label = stringResource(R.string.player_sheets_delay_set_as_default),
          onClick = onApply,
          tone = ExpressiveTone.Primary,
          selected = true,
          enabled = isDirectionPositive == null,
          modifier = Modifier.weight(1f),
        )
        ExpressiveTonalIconButton(
          icon = Icons.Default.Refresh,
          contentDescription = stringResource(R.string.generic_reset),
          onClick = onReset,
          tone = ExpressiveTone.Secondary,
          enabled = isDirectionPositive == null,
        )
      }
    }
  }
}

@Composable
fun SubtitleDelayTitle(
  affectedSubtitle: SubtitleDelayType,
  onClose: () -> Unit,
  onTypeChange: (SubtitleDelayType) -> Unit,
  modifier: Modifier = Modifier,
  typeSwitchEnabled: Boolean = true,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    modifier = modifier
      .fillMaxWidth()
      .height(FogDimensions.HudPillHeight),
  ) {
    Text(
      text = stringResource(R.string.player_sheets_sub_delay_card_title),
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    var showDropDownMenu by remember { mutableStateOf(false) }
    Row(
      modifier = Modifier
        .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
        .alpha(if (typeSwitchEnabled) 1f else 0.38f)
        .clickable(enabled = typeSwitchEnabled) { showDropDownMenu = true },
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .clip(FogShapes.Pill)
          .background(MaterialTheme.colorScheme.secondaryContainer)
          .padding(
            start = FogSpacing.Medium,
            end = FogSpacing.XSmall,
            top = FogSpacing.XSmall,
            bottom = FogSpacing.XSmall,
          ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(affectedSubtitle.title),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          Icons.Default.ArrowDropDown,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(FogDimensions.IconSmall),
        )
      }
      DropdownMenu(
        expanded = showDropDownMenu,
        onDismissRequest = { showDropDownMenu = false },
      ) {
        SubtitleDelayType.entries.forEach {
          DropdownMenuItem(
            text = { Text(stringResource(it.title)) },
            onClick = {
              onTypeChange(it)
              showDropDownMenu = false
            },
          )
        }
      }
    }
    Spacer(Modifier.weight(1f))
    ExpressiveTonalIconButton(
      icon = Icons.Default.Close,
      contentDescription = stringResource(R.string.generic_close),
      onClick = onClose,
      tone = ExpressiveTone.Neutral,
    )
  }
}

enum class DelayType {
  Audio,
  Subtitle,
}
