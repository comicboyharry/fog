package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveSegmentContainer
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing

private data class TopRightSegmentAction(
  val icon: ImageVector,
  val description: String,
  val onClick: () -> Unit,
  val onLongClick: () -> Unit = {},
)

/**
 * Top-right controls pairing a semantic Decoder pill (`HW+`/`HW` calm primaryContainer, `Auto`
 * neutral tonal glass, `SW` unmistakable errorContainer warning) with a connected M3 1.5.0
 * Expressive ButtonGroup (`[ PiP? | Chapters? | More ]`).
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
  val isSoftwareDecoder = decoder == Decoder.SW
  val isHardwareDecoder = decoder == Decoder.HW || decoder == Decoder.HWPlus
  val decoderContainer = when {
    isSoftwareDecoder -> MaterialTheme.colorScheme.errorContainer.copy(alpha = FogAlpha.FloatingToolbar)
    isHardwareDecoder -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = FogAlpha.FloatingToolbar)
    else -> FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
  }
  val decoderContent = when {
    isSoftwareDecoder -> MaterialTheme.colorScheme.onErrorContainer
    isHardwareDecoder -> MaterialTheme.colorScheme.onPrimaryContainer
    else -> FogColors.PlayerContent
  }
  val decoderBorder = when {
    isSoftwareDecoder -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
    isHardwareDecoder -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    else -> FogColors.PlayerSheenBorder
  }
  val swWarningDescription = stringResource(R.string.player_controls_decoder_sw_warning)
  val chaptersLabel = stringResource(R.string.player_controls_chapters)
  val pipLabel = stringResource(R.string.player_controls_pip)
  val moreLabel = stringResource(R.string.player_controls_more)

  val actions = buildList {
    if (isPipAvailable && (!compact || !isChaptersVisible)) {
      add(
        TopRightSegmentAction(
          icon = Icons.Default.PictureInPictureAlt,
          description = pipLabel,
          onClick = onPipClick,
        ),
      )
    }
    if (!compact && isChaptersVisible) {
      add(
        TopRightSegmentAction(
          icon = Icons.Default.Bookmarks,
          description = chaptersLabel,
          onClick = onChaptersClick,
        ),
      )
    }
    add(
      TopRightSegmentAction(
        icon = Icons.Default.MoreVert,
        description = moreLabel,
        onClick = onMoreClick,
        onLongClick = onMoreLongClick,
      ),
    )
  }

  Row(
    modifier = modifier.height(FogDimensions.HudPillHeight),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    ExpressiveChip(
      label = decoder.title,
      onClick = onDecoderClick,
      onLongClick = onDecoderLongClick,
      containerColor = decoderContainer,
      contentColor = decoderContent,
      borderColor = decoderBorder,
      modifier = if (isSoftwareDecoder) {
        Modifier.semantics { contentDescription = swWarningDescription }
      } else {
        Modifier
      },
    )

    ExpressiveSegmentContainer {
      actions.forEachIndexed { index, action ->
        ExpressiveSegmentButton(
          index = index,
          count = actions.size,
          icon = action.icon,
          contentDescription = action.description,
          onClick = action.onClick,
          onLongClick = action.onLongClick,
          iconSize = FogDimensions.IconMedium,
        )
      }
    }
  }
}
