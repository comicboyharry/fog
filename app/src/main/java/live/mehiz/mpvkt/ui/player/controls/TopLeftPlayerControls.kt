package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.theme.spacing

@Composable
fun TopLeftPlayerControls(
  mediaTitle: String,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
  isHdrPassthroughActive: Boolean = false,
  onHdrBadgeClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
  ) {
    ControlsButton(
      icon = Icons.AutoMirrored.Default.ArrowBack,
      onClick = onBackClick,
    )
    Text(
      text = mediaTitle,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      color = Color.White,
      fontWeight = FontWeight.SemiBold,
      style = MaterialTheme.typography.titleMedium.copy(
        shadow = Shadow(color = Color.Black.copy(alpha = 0.65f), blurRadius = 6f),
      ),
      modifier = Modifier.weight(1f, fill = false),
    )
    if (isHdrPassthroughActive) {
      ExpressiveChip(
        label = stringResource(R.string.player_controls_hdr_badge),
        selected = true,
        onClick = onHdrBadgeClick,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 4.dp),
      )
    }
  }
}
