package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import kotlin.math.abs

private val DYNAMIC_SPEED_TIERS = listOf(1.5f, 2f, 3f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerUpdate(modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
  val pillColor = FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
  Box(
    modifier = modifier
      .clip(FogShapes.Pill)
      .background(pillColor)
      .border(BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerSheenBorder), FogShapes.Pill)
      .padding(vertical = FogSpacing.Small, horizontal = FogSpacing.Large)
      .animateContentSize(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
    contentAlignment = Alignment.Center,
  ) { content() }
}

@Composable
fun TextPlayerUpdate(text: String, modifier: Modifier = Modifier) {
  PlayerUpdate(modifier) {
    Text(
      text = text,
      color = FogColors.PlayerContent,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun MultipleSpeedPlayerUpdate(currentSpeed: Float, modifier: Modifier = Modifier, showHint: Boolean = false) {
  PlayerUpdate(modifier) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Text(
          androidx.compose.ui.res.stringResource(R.string.player_speed, currentSpeed),
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.bodyLarge.tabularNums(),
          color = MaterialTheme.colorScheme.primary,
        )
        Icon(
          Icons.Filled.DoubleArrow,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(FogDimensions.IconMedium),
        )
      }
      if (showHint) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DYNAMIC_SPEED_TIERS.forEach { tier ->
            val isActive = abs(currentSpeed - tier) < 0.05f
            Text(
              text = androidx.compose.ui.res.stringResource(R.string.player_speed, tier),
              style = MaterialTheme.typography.labelSmall.tabularNums(),
              fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
              color = if (isActive) FogColors.PlayerContent else FogColors.PlayerContentMuted,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ZoomPlayerUpdate(zoomPercent: Int, isReset: Boolean = false, modifier: Modifier = Modifier) {
  PlayerUpdate(modifier) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
    ) {
      Icon(
        imageVector = Icons.Rounded.ZoomIn,
        contentDescription = null,
        tint = if (isReset) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(FogDimensions.IconMedium),
      )
      Text(
        text = if (isReset) {
          androidx.compose.ui.res.stringResource(R.string.player_gesture_zoom_reset)
        } else {
          androidx.compose.ui.res.stringResource(R.string.player_gesture_zoom_percent, zoomPercent)
        },
        color = FogColors.PlayerContent,
        style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
      )
    }
  }
}

@Composable
@Preview
private fun PreviewMultipleSpeedPlayerUpdate() {
  MultipleSpeedPlayerUpdate(currentSpeed = 2f, showHint = true)
}
