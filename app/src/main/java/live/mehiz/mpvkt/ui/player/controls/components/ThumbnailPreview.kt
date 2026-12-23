package live.mehiz.mpvkt.ui.player.controls.components

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import `is`.xyz.mpv.Utils
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.ui.player.manager.Thumbnailer
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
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
  val thumbAlphaState = animateFloatAsState(
    targetValue = if (visible && aspect != null) 1f else 0f,
    label = "thumbnail_alpha",
  )
  val placeholderAlphaState = animateFloatAsState(
    targetValue = if (visible && aspect == null) 1f else 0f,
    label = "thumbnail_placeholder_alpha",
  )
  val timerSpacePx = with(density) { (FogDimensions.SeekbarTimerWidth + FogSpacing.XSmall).toPx() }
  val previewWidthPx = with(density) { FogDimensions.PreviewThumbWidth.toPx() }
  val borderColor = FogColors.PlayerSheenBorder
  val shape = FogShapes.Thumbnail

  BoxWithConstraints(modifier) {
    val maxWidthPx = with(density) { maxWidth.toPx() }
    val progress = if (duration > 0f) (position / duration).coerceIn(0f, 1f) else 0f
    val centerPx = timerSpacePx + (maxWidthPx - timerSpacePx * 2f).coerceAtLeast(0f) * progress
    val clampedX = (centerPx - previewWidthPx / 2f)
      .coerceIn(0f, (maxWidthPx - previewWidthPx).coerceAtLeast(0f))

    Column(
      modifier = Modifier
        .offset { IntOffset(x = clampedX.roundToInt(), y = 0) }
        .width(FogDimensions.PreviewThumbWidth),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      // Crisp floating scrub timestamp chip always sits above the preview or directly over the thumb
      Text(
        text = Utils.prettyTime(position.coerceIn(0f, duration.coerceAtLeast(0f)).roundToInt()),
        color = FogColors.PlayerContent,
        style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
        maxLines = 1,
        modifier = Modifier
          .clip(FogShapes.Pill)
          .background(FogColors.PlayerScrubChipContainer)
          .border(BorderStroke(FogDimensions.HairlineBorder, borderColor), FogShapes.Pill)
          .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.XSmall),
      )

      // Mount TextureView as soon as scrubbing starts (regardless of aspect) so attachSurface() fires
      // and breaks the lazy Thumbnailer initialization deadlock; keep a tonal loading frame visible
      // until the first decoded frame is ready.
      if (visible) {
        Box(
          modifier = Modifier
            .width(FogDimensions.PreviewThumbWidth)
            .aspectRatio(aspect ?: (16f / 9f))
            .clip(shape)
            .background(
              FogColors.playerTonalGlass(
                surfaceTone = MaterialTheme.colorScheme.surfaceContainerHigh,
                alpha = 0.88f,
              ),
            )
            .border(FogDimensions.HairlineBorder, borderColor, shape),
          contentAlignment = Alignment.Center,
        ) {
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
              .fillMaxSize()
              .graphicsLayer { this.alpha = thumbAlphaState.value },
          )

          if (placeholderAlphaState.value > 0.01f) {
            FogLoadingIndicator(
              modifier = Modifier
                .size(FogSpacing.XXLarge)
                .graphicsLayer { this.alpha = placeholderAlphaState.value },
              contained = false,
            )
          }
        }
      }
    }
  }
}
