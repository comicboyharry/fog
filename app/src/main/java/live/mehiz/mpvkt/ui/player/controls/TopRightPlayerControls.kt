package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing

/**
 * Slim top-right floating pill holding ONLY unique top-bar utility actions:
 * Decoder chip, Chapters (only when present & enabled), PiP (when supported), and More (`⋮`).
 *
 * HDR, Audio, Subtitles, and Media Info live exclusively in the bottom thumb-reachable cluster so
 * zero icons are duplicated between the top and bottom bars.
 */
@Composable
fun TopRightPlayerControls(
  // decoder
  decoder: Decoder,
  onDecoderClick: () -> Unit,
  onDecoderLongClick: () -> Unit,
  // chapters
  isChaptersVisible: Boolean,
  onChaptersClick: () -> Unit,
  // retained for backwards compatibility; no longer rendered in top pill to prevent duplication
  onSubtitlesClick: () -> Unit = {},
  onSubtitlesLongClick: () -> Unit = {},
  onAudioClick: () -> Unit = {},
  onAudioLongClick: () -> Unit = {},
  // more
  onMoreClick: () -> Unit,
  onMoreLongClick: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  onHdrCalibrationClick: () -> Unit = {},
  onMediaInfoClick: () -> Unit = {},
  isHdrPassthroughActive: Boolean = false,
  isPipAvailable: Boolean = false,
  onPipClick: () -> Unit = {},
) {
  Surface(
    modifier = modifier.height(FogDimensions.HudPillHeight),
    shape = FogShapes.PillFull,
    color = FogColors.PlayerHudPillContainer,
    contentColor = FogColors.PlayerContent,
    border = BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerBorder),
  ) {
    Row(
      modifier = Modifier.padding(start = FogSpacing.XSmall),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.None),
    ) {
      ExpressiveChip(
        label = decoder.title,
        onClick = onDecoderClick,
        onLongClick = onDecoderLongClick,
        borderColor = null,
      )
      if (!compact && isChaptersVisible) {
        ControlsButton(
          icon = Icons.Default.Bookmarks,
          onClick = onChaptersClick,
        )
      }
      if (isPipAvailable && (!compact || !isChaptersVisible)) {
        ControlsButton(
          icon = Icons.Default.PictureInPictureAlt,
          onClick = onPipClick,
        )
      }
      ControlsButton(
        icon = Icons.Default.MoreVert,
        onClick = onMoreClick,
        onLongClick = onMoreLongClick,
      )
    }
  }
}
