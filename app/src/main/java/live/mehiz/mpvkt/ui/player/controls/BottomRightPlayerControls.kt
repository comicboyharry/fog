package live.mehiz.mpvkt.ui.player.controls

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveMorphToggleButton
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing

/**
 * Bottom-right thumb-reachable cluster inside a slim translucent pill:
 * HDR morph toggle, Audio, Subtitles, Info (wide), and Lock (plus optional configured custom
 * button). PiP lives in the top-right pill, Aspect in the bottom-left pill, and Frame Step inside
 * the center transport pill when paused on wide screens — zero duplication across the entire HUD.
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
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    if (customButton != null && !compact) {
      Box {
        Button(
          onClick = {},
          modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
        ) {
          Text(text = customButtonTitle)
        }
        Box(
          modifier = Modifier
            .matchParentSize()
            .combinedClickable(
              onClick = onCustomButtonClick,
              onLongClick = onCustomButtonLongClick,
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ),
        )
      }
    }

    Surface(
      modifier = Modifier.height(FogDimensions.HudPillHeight),
      shape = FogShapes.PillFull,
      color = FogColors.PlayerHudPillContainer,
      contentColor = FogColors.PlayerContent,
      border = BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerBorder),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = FogSpacing.XSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.None),
      ) {
        ExpressiveMorphToggleButton(
          checked = isHdrPassthroughActive,
          onCheckedChange = { onHdrCalibrationClick() },
          icon = Icons.Rounded.HdrOn,
          contentDescription = stringResource(R.string.player_controls_hdr_calibration),
          iconSize = FogDimensions.IconMedium,
          uncheckedContainerColor = Color.Transparent,
          checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
          checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          uncheckedContentColor = FogColors.PlayerContent,
        )
        ControlsButton(
          icon = Icons.Rounded.Audiotrack,
          onClick = onAudioClick,
          onLongClick = onAudioLongClick,
        )
        ControlsButton(
          icon = Icons.Rounded.Subtitles,
          onClick = onSubtitlesClick,
          onLongClick = onSubtitlesLongClick,
        )
        if (!compact) {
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
      }
    }
  }
}
