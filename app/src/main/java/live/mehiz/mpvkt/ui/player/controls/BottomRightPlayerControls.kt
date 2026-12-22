package live.mehiz.mpvkt.ui.player.controls

import android.annotation.SuppressLint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentContainer
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogSpacing

private data class BottomRightSegmentItem(
  val icon: ImageVector,
  val description: String,
  val selected: Boolean = false,
  val containerColor: Color? = null,
  val contentColor: Color? = null,
  val borderColor: Color? = null,
  val onClick: () -> Unit,
  val onLongClick: () -> Unit = {},
)

/**
 * Bottom-right thumb-reachable cluster using a connected M3 1.5.0 Expressive ButtonGroup:
 * `[ HDR | Audio | Subtitles | Info | Lock ]` in landscape (`~248.dp`), or
 * `[ HDR | Audio | Subtitles | Lock ]` in portrait (`~198.dp`).
 */
@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("NewApi")
@Composable
fun BottomRightPlayerControls(
  customButton: CustomButtonEntity?,
  customButtonTitle: String,
  isPipAvailable: Boolean,
  onCustomButtonClick: () -> Unit,
  onCustomButtonLongClick: () -> Unit,
  onAspectClick: () -> Unit,
  onPipClick: () -> Unit,
  modifier: Modifier = Modifier,
  showFrameStep: Boolean = false,
  onFrameBackStepClick: () -> Unit = {},
  onFrameStepClick: () -> Unit = {},
  isHdrPassthroughActive: Boolean = false,
  onHdrCalibrationClick: () -> Unit = {},
  onAudioClick: () -> Unit = {},
  onAudioLongClick: () -> Unit = {},
  onSubtitlesClick: () -> Unit = {},
  onSubtitlesLongClick: () -> Unit = {},
  onMediaInfoClick: () -> Unit = {},
  onLockClick: () -> Unit = {},
  compact: Boolean = false,
  showCustomButton: Boolean = true,
) {
  val hdrLabel = stringResource(R.string.player_controls_hdr_calibration)
  val audioLabel = stringResource(R.string.player_controls_audio)
  val subtitlesLabel = stringResource(R.string.player_controls_subtitles)
  val infoLabel = stringResource(R.string.player_controls_media_info)
  val lockLabel = stringResource(R.string.player_controls_lock)

  val hdrActiveContainer = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = FogAlpha.FloatingToolbar)
  val hdrActiveContent = MaterialTheme.colorScheme.onTertiaryContainer
  val hdrActiveBorder = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)

  val segments = buildList {
    add(
      BottomRightSegmentItem(
        icon = Icons.Rounded.HdrOn,
        description = hdrLabel,
        selected = isHdrPassthroughActive,
        containerColor = if (isHdrPassthroughActive) hdrActiveContainer else null,
        contentColor = if (isHdrPassthroughActive) hdrActiveContent else null,
        borderColor = if (isHdrPassthroughActive) hdrActiveBorder else null,
        onClick = onHdrCalibrationClick,
      ),
    )
    add(
      BottomRightSegmentItem(
        icon = Icons.Rounded.Audiotrack,
        description = audioLabel,
        onClick = onAudioClick,
        onLongClick = onAudioLongClick,
      ),
    )
    add(
      BottomRightSegmentItem(
        icon = Icons.Rounded.Subtitles,
        description = subtitlesLabel,
        onClick = onSubtitlesClick,
        onLongClick = onSubtitlesLongClick,
      ),
    )
    if (!compact) {
      add(
        BottomRightSegmentItem(
          icon = Icons.Rounded.Info,
          description = infoLabel,
          onClick = onMediaInfoClick,
        ),
      )
    }
    add(
      BottomRightSegmentItem(
        icon = Icons.Rounded.LockOpen,
        description = lockLabel,
        onClick = onLockClick,
      ),
    )
  }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    if (customButton != null && !compact && showCustomButton) {
      ExpressiveChip(
        label = customButtonTitle,
        selected = true,
        onClick = onCustomButtonClick,
        onLongClick = onCustomButtonLongClick,
      )
    }

    ExpressiveSegmentContainer {
      segments.forEachIndexed { index, item ->
        ExpressiveSegmentButton(
          index = index,
          count = segments.size,
          icon = item.icon,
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
  }
}
