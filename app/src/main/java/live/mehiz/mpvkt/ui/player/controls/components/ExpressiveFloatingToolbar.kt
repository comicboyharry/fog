package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R

/**
 * Floating pill transport toolbar built with Material 3 1.5.0 [HorizontalFloatingToolbar].
 *
 * Adapts cleanly to narrow portrait viewports by showing core transport + quick HDR/lock actions,
 * and expands to the full playback/power row (frame step when paused, subtitles, audio, media info,
 * more) on wider landscape screens.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFloatingToolbar(
  paused: Boolean,
  onRewindClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onForwardClick: () -> Unit,
  onHdrCalibrationClick: () -> Unit,
  onSubtitlesClick: () -> Unit,
  onAudioClick: () -> Unit,
  onMediaInfoClick: () -> Unit,
  onLockClick: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  expanded: Boolean = true,
  isHdrPassthroughActive: Boolean = false,
  onSubtitlesLongClick: () -> Unit = {},
  onAudioLongClick: () -> Unit = {},
  onMoreLongClick: () -> Unit = {},
  onFrameBackStepClick: () -> Unit = {},
  onFrameStepClick: () -> Unit = {},
) {
  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val isWide = maxWidth >= 500.dp

    HorizontalFloatingToolbar(
      expanded = expanded,
      colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
        toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
        toolbarContentColor = Color.White,
      ),
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
      shape = CircleShape,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (isWide && paused) {
          ControlsButton(
            icon = Icons.Rounded.ChevronLeft,
            title = stringResource(R.string.player_controls_frame_back),
            onClick = onFrameBackStepClick,
          )
        }

        ControlsButton(
          icon = Icons.Rounded.Replay10,
          title = stringResource(R.string.player_controls_rewind_10),
          onClick = onRewindClick,
        )

        ExpressiveMorphToggleButton(
          checked = !paused,
          onCheckedChange = { onPlayPauseClick() },
          icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
          contentDescription = stringResource(
            if (paused) R.string.player_controls_play else R.string.player_controls_pause,
          ),
          iconSize = 26.dp,
          checkedContainerColor = MaterialTheme.colorScheme.primary,
          uncheckedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          checkedContentColor = MaterialTheme.colorScheme.onPrimary,
          uncheckedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          checkedCornerRadius = 14.dp,
          uncheckedCornerRadius = 26.dp,
          modifier = Modifier
            .padding(horizontal = 4.dp)
            .size(width = 56.dp, height = 44.dp),
        )

        ControlsButton(
          icon = Icons.Rounded.Forward10,
          title = stringResource(R.string.player_controls_forward_10),
          onClick = onForwardClick,
        )

        if (isWide && paused) {
          ControlsButton(
            icon = Icons.Rounded.ChevronRight,
            title = stringResource(R.string.player_controls_frame_step),
            onClick = onFrameStepClick,
          )
        }

        VerticalDivider(
          modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp),
          color = Color.White.copy(alpha = 0.2f),
        )

        ExpressiveMorphToggleButton(
          checked = isHdrPassthroughActive,
          onCheckedChange = { onHdrCalibrationClick() },
          icon = Icons.Rounded.HdrOn,
          contentDescription = stringResource(R.string.player_controls_hdr_calibration),
          iconSize = 20.dp,
          uncheckedContainerColor = Color.Transparent,
          checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
          checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          uncheckedContentColor = Color.White,
        )

        if (isWide) {
          ControlsButton(
            icon = Icons.Rounded.Subtitles,
            title = null,
            onClick = onSubtitlesClick,
            onLongClick = onSubtitlesLongClick,
          )
          ControlsButton(
            icon = Icons.Rounded.Audiotrack,
            title = null,
            onClick = onAudioClick,
            onLongClick = onAudioLongClick,
          )
          ControlsButton(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.player_controls_media_info),
            onClick = onMediaInfoClick,
          )
        }

        ControlsButton(
          icon = Icons.Rounded.LockOpen,
          title = stringResource(R.string.player_controls_lock),
          onClick = onLockClick,
        )

        if (isWide) {
          ControlsButton(
            icon = Icons.Rounded.MoreVert,
            title = null,
            onClick = onMoreClick,
            onLongClick = onMoreLongClick,
          )
        }
      }
    }
  }
}
