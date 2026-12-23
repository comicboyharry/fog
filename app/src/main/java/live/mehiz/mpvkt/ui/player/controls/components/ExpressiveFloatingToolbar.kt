package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogRadii
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing

/**
 * Floating center transport built with Material 3 1.5.0 Expressive buttons.
 *
 * By default (`showSideActions = false && useFloatingButtons = true`), renders airy standalone
 * circular/morphing buttons directly over the video with ZERO bloated background slab:
 * optional slim `Frame Back`, `-10s`, hero `primary`/`onPrimary` `Play/Pause` (`68.dp` landscape /
 * `64.dp` portrait), `+10s`, and optional slim `Frame Step`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFloatingToolbar(
  paused: Boolean,
  onRewindClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onForwardClick: () -> Unit,
  onHdrCalibrationClick: () -> Unit = {},
  onSubtitlesClick: () -> Unit = {},
  onAudioClick: () -> Unit = {},
  onMediaInfoClick: () -> Unit = {},
  onLockClick: () -> Unit = {},
  onMoreClick: () -> Unit = {},
  modifier: Modifier = Modifier,
  expanded: Boolean = true,
  isHdrPassthroughActive: Boolean = false,
  onSubtitlesLongClick: () -> Unit = {},
  onAudioLongClick: () -> Unit = {},
  onMoreLongClick: () -> Unit = {},
  onFrameBackStepClick: () -> Unit = {},
  onFrameStepClick: () -> Unit = {},
  showFrameStep: Boolean = false,
  showSideActions: Boolean = false,
  compact: Boolean = false,
  useFloatingButtons: Boolean = true,
) {
  if (useFloatingButtons && !showSideActions) {
    val showStepButtons = paused && showFrameStep && !compact
    val heroSize = if (compact) {
      FogDimensions.HeroPlaySizePortrait
    } else {
      FogDimensions.HeroPlaySizeLandscape
    }
    val itemSpacing = if (compact) FogSpacing.Large else FogSpacing.Medium

    Row(
      modifier = modifier,
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
    ) {
      if (showStepButtons) {
        ExpressiveRoundActionButton(
          icon = Icons.Rounded.ChevronLeft,
          contentDescription = stringResource(R.string.player_controls_frame_back),
          onClick = onFrameBackStepClick,
          size = FogDimensions.FrameStepSize,
          iconSize = FogDimensions.IconDefault,
        )
      }

      ExpressiveRoundActionButton(
        icon = Icons.Rounded.Replay10,
        contentDescription = stringResource(R.string.player_controls_rewind_10),
        onClick = onRewindClick,
        size = FogDimensions.RoundActionSize,
        iconSize = FogDimensions.IconDefault,
      )

      ExpressiveHeroPlayButton(
        paused = paused,
        onClick = onPlayPauseClick,
        contentDescription = stringResource(
          if (paused) R.string.player_controls_play else R.string.player_controls_pause,
        ),
        size = heroSize,
      )

      ExpressiveRoundActionButton(
        icon = Icons.Rounded.Forward10,
        contentDescription = stringResource(R.string.player_controls_forward_10),
        onClick = onForwardClick,
        size = FogDimensions.RoundActionSize,
        iconSize = FogDimensions.IconDefault,
      )

      if (showStepButtons) {
        ExpressiveRoundActionButton(
          icon = Icons.Rounded.ChevronRight,
          contentDescription = stringResource(R.string.player_controls_frame_step),
          onClick = onFrameStepClick,
          size = FogDimensions.FrameStepSize,
          iconSize = FogDimensions.IconDefault,
        )
      }
    }
    return
  }

  val contentColor = FogColors.PlayerContent
  val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider)

  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val isWide = maxWidth >= 560.dp
    val displayFrameStep = paused && (showFrameStep || (showSideActions && isWide))

    HorizontalFloatingToolbar(
      expanded = expanded,
      modifier = Modifier.border(
        BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerSheenBorder),
        FogShapes.PillFull,
      ),
      colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
        toolbarContainerColor = FogColors.playerTonalGlass(
          surfaceTone = MaterialTheme.colorScheme.surfaceContainerHighest,
          alpha = FogAlpha.FloatingToolbar,
        ),
        toolbarContentColor = contentColor,
      ),
      contentPadding = PaddingValues(horizontal = FogSpacing.Small, vertical = FogSpacing.XSmall),
      shape = FogShapes.PillFull,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        if (displayFrameStep) {
          ControlsButton(
            icon = Icons.Rounded.ChevronLeft,
            title = stringResource(R.string.player_controls_frame_back),
            color = contentColor,
            onClick = onFrameBackStepClick,
          )
        }

        ControlsButton(
          icon = Icons.Rounded.Replay10,
          title = stringResource(R.string.player_controls_rewind_10),
          color = contentColor,
          onClick = onRewindClick,
        )

        ExpressiveMorphToggleButton(
          checked = !paused,
          onCheckedChange = { onPlayPauseClick() },
          icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
          contentDescription = stringResource(
            if (paused) R.string.player_controls_play else R.string.player_controls_pause,
          ),
          iconSize = FogDimensions.IconDefault,
          checkedContainerColor = MaterialTheme.colorScheme.primary,
          uncheckedContainerColor = MaterialTheme.colorScheme.primaryContainer,
          checkedContentColor = MaterialTheme.colorScheme.onPrimary,
          uncheckedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          checkedCornerRadius = FogRadii.ChipSelected,
          uncheckedCornerRadius = FogRadii.Pill,
          modifier = Modifier
            .padding(horizontal = FogSpacing.XSmall)
            .size(
              width = FogDimensions.PlayButtonWidth,
              height = FogDimensions.PlayButtonHeight,
            ),
        )

        ControlsButton(
          icon = Icons.Rounded.Forward10,
          title = stringResource(R.string.player_controls_forward_10),
          color = contentColor,
          onClick = onForwardClick,
        )

        if (displayFrameStep) {
          ControlsButton(
            icon = Icons.Rounded.ChevronRight,
            title = stringResource(R.string.player_controls_frame_step),
            color = contentColor,
            onClick = onFrameStepClick,
          )
        }

        if (showSideActions) {
          VerticalDivider(
            modifier = Modifier
              .padding(horizontal = FogSpacing.XSmall)
              .width(FogDimensions.HairlineBorder)
              .height(FogSpacing.XLarge),
            color = dividerColor,
          )

          ExpressiveMorphToggleButton(
            checked = isHdrPassthroughActive,
            onCheckedChange = { onHdrCalibrationClick() },
            icon = Icons.Rounded.HdrOn,
            contentDescription = stringResource(R.string.player_controls_hdr_calibration),
            iconSize = FogDimensions.IconMedium,
            uncheckedContainerColor = Color.Transparent,
            checkedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            uncheckedContentColor = contentColor,
          )

          if (isWide) {
            ControlsButton(
              icon = Icons.Rounded.Subtitles,
              title = stringResource(R.string.player_controls_subtitles),
              color = contentColor,
              onClick = onSubtitlesClick,
              onLongClick = onSubtitlesLongClick,
            )
            ControlsButton(
              icon = Icons.Rounded.Audiotrack,
              title = stringResource(R.string.player_controls_audio),
              color = contentColor,
              onClick = onAudioClick,
              onLongClick = onAudioLongClick,
            )
            ControlsButton(
              icon = Icons.Rounded.Info,
              title = stringResource(R.string.player_controls_media_info),
              color = contentColor,
              onClick = onMediaInfoClick,
            )
          }

          ControlsButton(
            icon = Icons.Rounded.LockOpen,
            title = stringResource(R.string.player_controls_lock),
            color = contentColor,
            onClick = onLockClick,
          )

          if (isWide) {
            ControlsButton(
              icon = Icons.Rounded.MoreVert,
              title = stringResource(R.string.player_controls_more),
              color = contentColor,
              onClick = onMoreClick,
              onLongClick = onMoreLongClick,
            )
          }
        }
      }
    }
  }
}
