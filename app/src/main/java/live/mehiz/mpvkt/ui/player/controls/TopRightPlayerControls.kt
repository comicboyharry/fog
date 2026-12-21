package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogSpacing

@Composable
fun TopRightPlayerControls(
  // decoder
  decoder: Decoder,
  onDecoderClick: () -> Unit,
  onDecoderLongClick: () -> Unit,
  // chapters
  isChaptersVisible: Boolean,
  onChaptersClick: () -> Unit,
  // subtitles
  onSubtitlesClick: () -> Unit,
  onSubtitlesLongClick: () -> Unit,
  // audio
  onAudioClick: () -> Unit,
  onAudioLongClick: () -> Unit,
  // more
  onMoreClick: () -> Unit,
  onMoreLongClick: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  onHdrCalibrationClick: () -> Unit = {},
  onMediaInfoClick: () -> Unit = {},
  isHdrPassthroughActive: Boolean = false,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
  ) {
    ExpressiveChip(
      label = decoder.title,
      onClick = onDecoderClick,
      onLongClick = onDecoderLongClick,
      modifier = Modifier.padding(end = FogSpacing.XSmall),
    )
    if (!compact && isChaptersVisible) {
      ControlsButton(
        icon = Icons.Default.Bookmarks,
        onClick = onChaptersClick,
      )
    }
    ControlsButton(
      icon = Icons.Rounded.HdrOn,
      title = stringResource(R.string.player_controls_hdr_calibration),
      color = if (isHdrPassthroughActive) {
        MaterialTheme.colorScheme.tertiary
      } else {
        FogColors.PlayerContent
      },
      onClick = onHdrCalibrationClick,
    )
    if (!compact) {
      ControlsButton(
        icon = Icons.Rounded.Info,
        title = stringResource(R.string.player_controls_media_info),
        onClick = onMediaInfoClick,
      )
      ControlsButton(
        icon = Icons.Default.Subtitles,
        onClick = onSubtitlesClick,
        onLongClick = onSubtitlesLongClick,
      )
      ControlsButton(
        icon = Icons.Default.Audiotrack,
        onClick = onAudioClick,
        onLongClick = onAudioLongClick,
      )
    }
    ControlsButton(
      icon = Icons.Default.MoreVert,
      onClick = onMoreClick,
      onLongClick = onMoreLongClick,
    )
  }
}
