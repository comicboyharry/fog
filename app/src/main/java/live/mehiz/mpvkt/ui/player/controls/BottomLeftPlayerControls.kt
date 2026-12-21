package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.vivvvek.seeker.Segment
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.Sheets
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.CurrentChapter
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.theme.spacing

@Composable
fun BottomLeftPlayerControls(
  playbackSpeed: Float,
  currentChapter: Segment?,
  showChapterIndicator: Boolean,
  onLockControls: () -> Unit,
  onCycleRotation: () -> Unit,
  onPlaybackSpeedChange: (Float) -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  modifier: Modifier = Modifier,
  abLoopLabel: String? = null,
  onToggleAbLoop: () -> Unit = {},
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
  ) {
    ControlsButton(
      icon = Icons.Default.LockOpen,
      title = stringResource(R.string.player_controls_lock),
      onClick = onLockControls,
    )
    ControlsButton(
      icon = Icons.Default.ScreenRotation,
      onClick = onCycleRotation,
    )
    ExpressiveChip(
      label = stringResource(R.string.player_speed, playbackSpeed),
      selected = playbackSpeed != 1f,
      onClick = { onPlaybackSpeedChange(if (playbackSpeed >= 2f) 0.25f else playbackSpeed + 0.25f) },
      onLongClick = { onOpenSheet(Sheets.PlaybackSpeed) },
    )
    AnimatedVisibility(
      visible = abLoopLabel != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      val label = abLoopLabel ?: return@AnimatedVisibility
      ExpressiveChip(
        label = label,
        icon = Icons.Rounded.Repeat,
        selected = true,
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        onClick = onToggleAbLoop,
      )
    }
    AnimatedVisibility(
      visible = showChapterIndicator && currentChapter != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      CurrentChapter(
        chapter = currentChapter ?: return@AnimatedVisibility,
        onClick = { onOpenSheet(Sheets.Chapters) },
      )
    }
  }
}
