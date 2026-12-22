package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing

@Composable
fun TopLeftPlayerControls(
  mediaTitle: String,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
  isHdrPassthroughActive: Boolean = false,
  onHdrBadgeClick: (() -> Unit)? = null,
) {
  val pillColor = FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
  Surface(
    modifier = modifier.height(FogDimensions.HudPillHeight),
    shape = FogShapes.PillFull,
    color = pillColor,
    contentColor = FogColors.PlayerContent,
    border = BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerSheenBorder),
  ) {
    Row(
      modifier = Modifier.padding(end = if (isHdrPassthroughActive) FogSpacing.XSmall else FogSpacing.Medium),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      ControlsButton(
        icon = Icons.AutoMirrored.Default.ArrowBack,
        title = stringResource(R.string.player_controls_back),
        onClick = onBackClick,
      )
      Text(
        text = mediaTitle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = FogColors.PlayerContent,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f, fill = false),
      )
      if (isHdrPassthroughActive) {
        ExpressiveChip(
          label = stringResource(R.string.player_controls_hdr_badge),
          selected = true,
          onClick = onHdrBadgeClick,
          containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = FogAlpha.FloatingToolbar),
          contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
        )
      }
    }
  }
}
