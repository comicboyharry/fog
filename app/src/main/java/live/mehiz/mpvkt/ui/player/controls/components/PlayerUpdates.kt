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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.spacing
import kotlin.math.abs

private val DYNAMIC_SPEED_TIERS = listOf(1.5f, 2f, 3f)

@Composable
fun PlayerUpdate(modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
  val shape = RoundedCornerShape(24.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(Color.Black.copy(alpha = 0.62f))
      .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), shape)
      .padding(vertical = MaterialTheme.spacing.smaller, horizontal = MaterialTheme.spacing.medium)
      .animateContentSize(),
    contentAlignment = Alignment.Center,
  ) { content() }
}

@Composable
fun TextPlayerUpdate(text: String, modifier: Modifier = Modifier) {
  PlayerUpdate(modifier) {
    Text(
      text = text,
      color = Color.White,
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
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          stringResource(R.string.player_speed, currentSpeed),
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.primary,
        )
        Icon(
          Icons.Filled.DoubleArrow,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      if (showHint) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DYNAMIC_SPEED_TIERS.forEach { tier ->
            val isActive = abs(currentSpeed - tier) < 0.05f
            Text(
              text = stringResource(R.string.player_speed, tier),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
              color = if (isActive) Color.White else Color.White.copy(alpha = 0.5f),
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
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.ZoomIn,
        contentDescription = null,
        tint = if (isReset) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (isReset) {
          stringResource(R.string.player_gesture_zoom_reset)
        } else {
          stringResource(R.string.player_gesture_zoom_percent, zoomPercent)
        },
        color = Color.White,
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
@Preview
private fun PreviewMultipleSpeedPlayerUpdate() {
  MultipleSpeedPlayerUpdate(currentSpeed = 2f, showHint = true)
}
