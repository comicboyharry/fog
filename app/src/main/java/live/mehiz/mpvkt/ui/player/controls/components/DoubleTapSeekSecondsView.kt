package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import kotlin.math.PI
import kotlin.math.sin

private const val CYCLE_DURATION_MS = 720
private const val CHEVRON_COUNT = 3

/**
 * YouTube-style staggered chevron pulse animation shown during double-tap seeking.
 */
@Composable
fun DoubleTapSeekTriangles(isForward: Boolean, modifier: Modifier = Modifier) {
  val infiniteTransition = rememberInfiniteTransition(label = "double_tap_chevron_pulse")
  val phase by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = CYCLE_DURATION_MS, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "chevron_wave_phase",
  )

  val rotation = if (isForward) 0f else 180f
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy((-2).dp),
    modifier = modifier.rotate(rotation),
  ) {
    repeat(CHEVRON_COUNT) { index ->
      val offsetPhase = (phase - index * 0.22f).mod(1f)
      val wave = sin(offsetPhase * PI).toFloat().coerceIn(0f, 1f)
      val alpha = 0.22f + wave * 0.78f
      val scale = 0.88f + wave * 0.18f
      val shiftPx = wave * 4f
      DoubleTapArrow(alpha = alpha, scale = scale, translationX = shiftPx)
    }
  }
}

@Composable
private fun DoubleTapArrow(alpha: Float, scale: Float, translationX: Float) {
  Icon(
    painter = painterResource(R.drawable.ic_play_seek_triangle),
    contentDescription = null,
    modifier = Modifier
      .size(width = 16.dp, height = 20.dp)
      .graphicsLayer {
        this.alpha = alpha
        this.scaleX = scale
        this.scaleY = scale
        this.translationX = translationX
      },
    tint = Color.White,
  )
}
