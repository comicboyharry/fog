package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.vivvvek.seeker.Segment
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.Sheets
import live.mehiz.mpvkt.ui.player.controls.components.CurrentChapter
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentContainer
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogSpacing

private data class BottomLeftSegmentItem(
  val icon: ImageVector? = null,
  val label: String? = null,
  val description: String,
  val selected: Boolean = false,
  val containerColor: Color? = null,
  val contentColor: Color? = null,
  val borderColor: Color? = null,
  val onClick: () -> Unit,
  val onLongClick: () -> Unit = {},
)

/**
 * Bottom-left thumb-reachable cluster using a connected M3 1.5.0 Expressive ButtonGroup:
 * `[ 1.00x | Aspect | Rotate | A-B? ]` in landscape, or `[ 1.00x | A-B? ]` in portrait,
 * plus optional [CurrentChapter] pill when wide enough to stay readable (`>= 120.dp`).
 */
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
  onAspectClick: () -> Unit = {},
  compact: Boolean = false,
) {
  val speedLabel = stringResource(R.string.player_speed, playbackSpeed)
  val aspectLabel = stringResource(R.string.player_controls_aspect)
  val rotateLabel = stringResource(R.string.player_controls_rotate)
  val abLoopDescription = stringResource(R.string.player_controls_ab_loop)
  val abContainer = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = FogAlpha.FloatingToolbar)
  val abContent = MaterialTheme.colorScheme.onSecondaryContainer
  val abBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)

  val segments = buildList {
    add(
      BottomLeftSegmentItem(
        label = speedLabel,
        description = speedLabel,
        selected = playbackSpeed != 1f,
        onClick = { onPlaybackSpeedChange(if (playbackSpeed >= 2f) 0.25f else playbackSpeed + 0.25f) },
        onLongClick = { onOpenSheet(Sheets.PlaybackSpeed) },
      ),
    )
    if (!compact) {
      add(
        BottomLeftSegmentItem(
          icon = Icons.Default.AspectRatio,
          description = aspectLabel,
          onClick = onAspectClick,
        ),
      )
      add(
        BottomLeftSegmentItem(
          icon = Icons.Default.ScreenRotation,
          description = rotateLabel,
          onClick = onCycleRotation,
        ),
      )
    }
    if (abLoopLabel != null) {
      // Keep the HUD chip compact ("A-B" / "A" on landscape, icon-only on portrait) so it never
      // overflows or clips Lock; full timestamps remain inside MoreSheet.
      val compactAbLabel = if (compact) {
        null
      } else {
        abLoopLabel.substringBefore(' ').removeSuffix(":").takeIf { it.isNotBlank() }
      }
      add(
        BottomLeftSegmentItem(
          icon = Icons.Rounded.Repeat,
          label = compactAbLabel,
          description = abLoopDescription,
          selected = true,
          containerColor = abContainer,
          contentColor = abContent,
          borderColor = abBorder,
          onClick = onToggleAbLoop,
        ),
      )
    }
  }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    ExpressiveSegmentContainer {
      segments.forEachIndexed { index, item ->
        ExpressiveSegmentButton(
          index = index,
          count = segments.size,
          icon = item.icon,
          label = item.label,
          contentDescription = item.description,
          selected = item.selected,
          containerColor = item.containerColor,
          contentColor = item.contentColor,
          borderColor = item.borderColor,
          onClick = item.onClick,
          onLongClick = item.onLongClick,
        )
      }
    }

    AnimatedVisibility(
      visible = !compact && showChapterIndicator && currentChapter != null,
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
