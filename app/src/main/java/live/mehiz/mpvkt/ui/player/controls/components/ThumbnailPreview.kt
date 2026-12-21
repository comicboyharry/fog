package live.mehiz.mpvkt.ui.player.controls.components

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import live.mehiz.mpvkt.ui.player.manager.Thumbnailer
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import kotlin.math.roundToInt

// Heavily modified version of https://github.com/animiruorg/Animiru/blob/01f551864b6ae0f9b3228318ce10a5b262c20640/app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/ThumbnailPreview.kt
@Composable
fun ThumbnailPreview(
  thumbnailer: Thumbnailer,
  visible: Boolean,
  aspect: Float?,
  position: Float,
  duration: Float,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val alphaState = animateFloatAsState(
    targetValue = if (visible && aspect != null) 1f else 0f,
    label = "thumbnail_alpha",
  )
  val timerSpacePx = with(density) { (FogDimensions.SeekbarTimerWidth + FogSpacing.XSmall).toPx() }
  val previewWidthPx = with(density) { FogDimensions.PreviewThumbWidth.toPx() }
  val borderColor = FogColors.PlayerBorder
  val shape = FogShapes.Thumbnail

  BoxWithConstraints(modifier) {
    val maxWidthPx = with(density) { maxWidth.toPx() }
    val progress = if (duration > 0f) (position / duration).coerceIn(0f, 1f) else 0f
    val centerPx = timerSpacePx + (maxWidthPx - timerSpacePx * 2f).coerceAtLeast(0f) * progress
    val clampedX = (centerPx - previewWidthPx / 2f)
      .coerceIn(0f, (maxWidthPx - previewWidthPx).coerceAtLeast(0f))

    AndroidView(
      factory = { context ->
        TextureView(context).apply {
          surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            private var surface: Surface? = null

            override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
              surface = Surface(texture).also { thumbnailer.attachSurface(it, width, height) }
            }

            override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) =
              thumbnailer.resizeSurface(width, height)

            override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
              thumbnailer.detachSurface()
              surface?.release()
              surface = null
              return true
            }

            override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
          }
        }
      },
      modifier = Modifier
        .offset { IntOffset(x = clampedX.roundToInt(), y = 0) }
        .width(FogDimensions.PreviewThumbWidth)
        .aspectRatio(aspect ?: (16f / 9f))
        .graphicsLayer { this.alpha = alphaState.value }
        .clip(shape)
        .border(FogDimensions.HairlineBorder, borderColor, shape),
    )
  }
}
