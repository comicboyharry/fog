package live.mehiz.mpvkt.ui.player.controls.components.sheets

import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.preferences.AudioChannels
import live.mehiz.mpvkt.presentation.components.PlayerSheet
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums

private val SleepTimerMinutes = listOf(15, 30, 45, 60, 90)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MoreSheet(
  backgroundPlayback: Boolean,
  statisticsPage: Int,
  audioChannels: AudioChannels,
  remainingTime: Int,
  onStartTimer: (Int) -> Unit,
  onBackgroundPlaybackChange: (Boolean) -> Unit,
  onStatisticsPageChange: (Int) -> Unit,
  onCustomButtonClick: (CustomButtonEntity) -> Unit,
  onCustomButtonLongClick: (CustomButtonEntity) -> Unit,
  onAudioChannelsChange: (AudioChannels) -> Unit,
  onDismissRequest: () -> Unit,
  onEnterFiltersPanel: () -> Unit,
  customButtons: ImmutableList<CustomButtonEntity>,
  modifier: Modifier = Modifier,
  onFrameBackStep: (() -> Unit)? = null,
  onFrameStep: (() -> Unit)? = null,
  abLoopLabel: String? = null,
  onCycleAbLoop: (() -> Unit)? = null,
  onClearAbLoop: (() -> Unit)? = null,
  sleepTimerEndOfVideo: Boolean = false,
  onStartSleepTimerEndOfVideo: (() -> Unit)? = null,
  onOpenHdrCalibration: (() -> Unit)? = null,
  onOpenMediaInfo: (() -> Unit)? = null,
  onEnterPip: (() -> Unit)? = null,
) {
  PlayerSheet(
    onDismissRequest,
    modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(id = R.string.player_sheets_more_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconToggleButton(
            checked = backgroundPlayback,
            onCheckedChange = onBackgroundPlaybackChange,
          ) {
            Icon(
              if (backgroundPlayback) Icons.Default.Headset else Icons.Default.HeadsetOff,
              contentDescription = stringResource(R.string.pref_enable_background_playback),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          var isSleepTimerDialogShown by remember { mutableStateOf(false) }
          TextButton(onClick = { isSleepTimerDialogShown = true }) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
              Text(
                text = when {
                  sleepTimerEndOfVideo -> stringResource(R.string.power_sleep_eof_short)
                  remainingTime == 0 -> stringResource(R.string.timer_title)
                  else -> stringResource(
                    R.string.timer_remaining,
                    DateUtils.formatElapsedTime(remainingTime.toLong()),
                  )
                },
                style = MaterialTheme.typography.labelLarge.tabularNums(),
              )
            }
          }
          if (isSleepTimerDialogShown) {
            TimePickerDialog(
              remainingTime = remainingTime,
              onDismissRequest = { isSleepTimerDialogShown = false },
              onTimeSelect = onStartTimer,
            )
          }
          TextButton(onClick = onEnterFiltersPanel) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
              Icon(imageVector = Icons.Default.Tune, contentDescription = null)
              Text(text = stringResource(id = R.string.player_sheets_filters_title))
            }
          }
        }
      }

      if (
        onFrameBackStep != null ||
        onFrameStep != null ||
        onCycleAbLoop != null ||
        onOpenHdrCalibration != null ||
        onOpenMediaInfo != null ||
        onEnterPip != null
      ) {
        Text(
          text = stringResource(R.string.power_controls_section),
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
        ) {
          if (onFrameBackStep != null) {
            AssistChip(
              onClick = onFrameBackStep,
              label = { Text(stringResource(R.string.power_frame_back)) },
              leadingIcon = { Icon(Icons.Default.SkipPrevious, contentDescription = null) },
            )
          }
          if (onFrameStep != null) {
            AssistChip(
              onClick = onFrameStep,
              label = { Text(stringResource(R.string.power_frame_forward)) },
              leadingIcon = { Icon(Icons.Default.SkipNext, contentDescription = null) },
            )
          }
          if (onCycleAbLoop != null) {
            FilterChip(
              selected = abLoopLabel != null,
              onClick = onCycleAbLoop,
              label = { Text(abLoopLabel ?: stringResource(R.string.power_ab_loop)) },
              leadingIcon = { Icon(Icons.Default.Loop, contentDescription = null) },
              trailingIcon = if (abLoopLabel != null && onClearAbLoop != null) {
                {
                  Icon(
                    Icons.Default.Clear,
                    contentDescription = stringResource(R.string.power_ab_loop_clear),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onClearAbLoop),
                  )
                }
              } else {
                null
              },
            )
          }
          if (onOpenHdrCalibration != null) {
            AssistChip(
              onClick = onOpenHdrCalibration,
              label = { Text(stringResource(R.string.power_hdr_calibration)) },
              leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
            )
          }
          if (onOpenMediaInfo != null) {
            AssistChip(
              onClick = onOpenMediaInfo,
              label = { Text(stringResource(R.string.power_media_info)) },
              leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
            )
          }
          if (onEnterPip != null) {
            AssistChip(
              onClick = onEnterPip,
              label = { Text(stringResource(R.string.power_enter_pip)) },
              leadingIcon = { Icon(Icons.Default.PictureInPictureAlt, contentDescription = null) },
            )
          }
        }
      }

      Text(
        text = stringResource(R.string.power_sleep_presets),
        style = MaterialTheme.typography.titleSmall,
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        item(key = "sleep_off", contentType = "sleep_chip") {
          FilterChip(
            selected = remainingTime == 0 && !sleepTimerEndOfVideo,
            onClick = { onStartTimer(0) },
            label = { Text(stringResource(R.string.player_sheets_tracks_off)) },
          )
        }
        items(
          items = SleepTimerMinutes,
          key = { "sleep_$it" },
          contentType = { "sleep_chip" },
        ) { minutes ->
          val seconds = minutes * 60
          FilterChip(
            selected = !sleepTimerEndOfVideo && remainingTime in (seconds - 30)..(seconds + 30),
            onClick = { onStartTimer(seconds) },
            label = { Text("${minutes}m", style = MaterialTheme.typography.labelLarge.tabularNums()) },
          )
        }
        if (onStartSleepTimerEndOfVideo != null) {
          item(key = "sleep_eof", contentType = "sleep_chip") {
            FilterChip(
              selected = sleepTimerEndOfVideo,
              onClick = onStartSleepTimerEndOfVideo,
              label = { Text(stringResource(R.string.power_sleep_eof)) },
            )
          }
        }
      }

      Text(
        text = stringResource(R.string.player_sheets_stats_page_title),
        style = MaterialTheme.typography.titleSmall,
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(
          count = 6,
          key = { "stats_$it" },
          contentType = { "stats_chip" },
        ) { page ->
          FilterChip(
            label = {
              Text(
                text = if (page == 0) {
                  stringResource(R.string.player_sheets_tracks_off)
                } else {
                  stringResource(R.string.player_sheets_stats_page_chip, page)
                },
                style = MaterialTheme.typography.labelLarge.tabularNums(),
              )
            },
            onClick = { onStatisticsPageChange(page) },
            selected = statisticsPage == page,
          )
        }
      }

      if (customButtons.isNotEmpty()) {
        Text(
          text = stringResource(id = R.string.player_sheets_custom_buttons_title),
          style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          maxItemsInEachRow = Int.MAX_VALUE,
        ) {
          customButtons.forEach { button ->

            val inputChipInteractionSource = remember { MutableInteractionSource() }

            Box {
              FilterChip(
                onClick = {},
                label = { Text(text = button.title) },
                selected = false,
                interactionSource = inputChipInteractionSource,
              )
              Box(
                modifier = Modifier
                  .matchParentSize()
                  .combinedClickable(
                    onClick = { onCustomButtonClick(button) },
                    onLongClick = { onCustomButtonLongClick(button) },
                    interactionSource = inputChipInteractionSource,
                    indication = null,
                  ),
              )
            }
          }
        }
      }
      Text(
        text = stringResource(id = R.string.pref_audio_channels),
        style = MaterialTheme.typography.titleSmall,
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(
          items = AudioChannels.entries,
          key = { "ch_${it.name}" },
          contentType = { "channel_chip" },
        ) {
          FilterChip(
            selected = audioChannels == it,
            onClick = { onAudioChannelsChange(it) },
            label = { Text(text = stringResource(id = it.title)) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
  onDismissRequest: () -> Unit,
  onTimeSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  remainingTime: Int = 0,
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = FogShapes.Dialog,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = modifier.padding(MaterialTheme.spacing.medium),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .width(IntrinsicSize.Max)
          .animateContentSize()
          .padding(MaterialTheme.spacing.medium),
      ) {
        var currentLayoutType by rememberSaveable { mutableIntStateOf(0) }
        Text(
          text = stringResource(
            id = if (currentLayoutType == 1) {
              R.string.timer_picker_pick_time
            } else {
              R.string.timer_picker_enter_timer
            },
          ),
        )

        val state = rememberTimePickerState(
          remainingTime / 3600,
          (remainingTime % 3600) / 60,
          is24Hour = true,
        )
        Box(
          contentAlignment = Alignment.Center,
        ) {
          if (currentLayoutType == 1) {
            TimePicker(state = state)
          } else {
            TimeInput(state = state)
          }
        }
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          IconButton(onClick = { currentLayoutType = if (currentLayoutType == 0) 1 else 0 }) {
            Icon(
              imageVector = if (currentLayoutType == 0) Icons.Outlined.Schedule else Icons.Default.KeyboardAlt,
              contentDescription = stringResource(
                if (currentLayoutType == 0) {
                  R.string.timer_picker_pick_time
                } else {
                  R.string.timer_picker_enter_timer
                },
              ),
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDismissRequest) {
              Text(stringResource(id = R.string.generic_cancel))
            }
            Spacer(modifier = Modifier.width(MaterialTheme.spacing.smaller))
            TextButton(
              onClick = {
                onTimeSelect(state.hour * 3600 + state.minute * 60)
                onDismissRequest()
              },
            ) {
              Text(stringResource(id = R.string.generic_ok))
            }
          }
        }
      }
    }
  }
}
