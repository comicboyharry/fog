package live.mehiz.mpvkt.ui.library.components

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import live.mehiz.mpvkt.utils.media.MediaFormatUtils
import live.mehiz.mpvkt.utils.media.MediaMetadataEngine
import live.mehiz.mpvkt.utils.media.MediaVideoItem
import java.util.Locale

@Composable
fun VideoCard(
  video: MediaVideoItem,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
  onMetadataEnriched: (MediaVideoItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val latestVideo by rememberUpdatedState(video)
  var thumbnail by remember(video.cacheKey) {
    mutableStateOf(MediaMetadataEngine.getCachedThumbnail(video.uri))
  }
  var isThumbnailLoading by remember(video.cacheKey) {
    mutableStateOf(thumbnail == null)
  }

  LaunchedEffect(video.cacheKey, video.dateModifiedMs, video.sizeBytes) {
    if (thumbnail == null) {
      isThumbnailLoading = true
      thumbnail = MediaMetadataEngine.extractThumbnail(
        context = context,
        uri = video.uri,
        durationMs = video.durationMs,
        sizeBytes = video.sizeBytes,
        dateModifiedMs = video.dateModifiedMs,
      )
      isThumbnailLoading = false
    }
    if (!latestVideo.isMetadataEnriched) {
      val snapshot = MediaMetadataEngine.extractMetadata(
        context = context,
        uri = latestVideo.uri,
        displayName = latestVideo.displayName,
        extension = latestVideo.extension,
        fallbackWidth = latestVideo.width,
        fallbackHeight = latestVideo.height,
        fallbackDurationMs = latestVideo.durationMs,
        sizeBytes = latestVideo.sizeBytes,
        dateModifiedMs = latestVideo.dateModifiedMs,
        fullPath = latestVideo.fullPath,
      )
      onMetadataEnriched(MediaMetadataEngine.mergeSnapshot(latestVideo, snapshot))
    }
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(FogShapes.Card)
      .clickable(onClick = onClick),
    shape = FogShapes.Card,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      VideoThumbnailBox(
        bitmap = thumbnail,
        isLoading = isThumbnailLoading,
        extension = video.extension,
        durationMs = video.durationMs,
        playedPositionMs = video.playedPositionMs,
        progressFraction = video.progressFraction,
        isPartiallyWatched = video.isPartiallyWatched,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            start = MaterialTheme.spacing.medium,
            end = MaterialTheme.spacing.extraSmall,
            top = MaterialTheme.spacing.small,
            bottom = MaterialTheme.spacing.small,
          ),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = video.title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            val secondaryTag = listOfNotNull(video.year, video.seasonEpisodeTag).joinToString(" · ")
            if (secondaryTag.isNotEmpty()) {
              Text(
                text = secondaryTag,
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(onClick = onInfoClick) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = stringResource(R.string.library_video_info),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        val statsText = remember(
          video.width,
          video.height,
          video.frameRate,
          video.videoBitrateBps,
          video.totalBitrateBps,
          video.sizeBytes,
          video.dateModifiedMs,
        ) {
          buildStatsLine(video)
        }
        if (statsText.isNotEmpty()) {
          Text(
            text = statsText,
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = MaterialTheme.spacing.small),
          )
        }

        if (video.badges.isNotEmpty()) {
          Spacer(modifier = Modifier.height(FogSpacing.XSmall))
          CodecBadgeRow(
            badges = video.badges,
            modifier = Modifier.padding(end = MaterialTheme.spacing.small),
          )
        }
      }
    }
  }
}

@Composable
fun VideoCardCompact(
  video: MediaVideoItem,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
  onMetadataEnriched: (MediaVideoItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val latestVideo by rememberUpdatedState(video)
  var thumbnail by remember(video.cacheKey) {
    mutableStateOf(MediaMetadataEngine.getCachedThumbnail(video.uri))
  }
  var isThumbnailLoading by remember(video.cacheKey) {
    mutableStateOf(thumbnail == null)
  }

  LaunchedEffect(video.cacheKey, video.dateModifiedMs, video.sizeBytes) {
    if (thumbnail == null) {
      isThumbnailLoading = true
      thumbnail = MediaMetadataEngine.extractThumbnail(
        context = context,
        uri = video.uri,
        durationMs = video.durationMs,
        targetWidthPx = 320,
        sizeBytes = video.sizeBytes,
        dateModifiedMs = video.dateModifiedMs,
      )
      isThumbnailLoading = false
    }
    if (!latestVideo.isMetadataEnriched) {
      val snapshot = MediaMetadataEngine.extractMetadata(
        context = context,
        uri = latestVideo.uri,
        displayName = latestVideo.displayName,
        extension = latestVideo.extension,
        fallbackWidth = latestVideo.width,
        fallbackHeight = latestVideo.height,
        fallbackDurationMs = latestVideo.durationMs,
        sizeBytes = latestVideo.sizeBytes,
        dateModifiedMs = latestVideo.dateModifiedMs,
        fullPath = latestVideo.fullPath,
      )
      onMetadataEnriched(MediaMetadataEngine.mergeSnapshot(latestVideo, snapshot))
    }
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(FogShapes.CardCompact)
      .clickable(onClick = onClick),
    shape = FogShapes.CardCompact,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(FogSpacing.Small),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      VideoThumbnailBox(
        bitmap = thumbnail,
        isLoading = isThumbnailLoading,
        extension = video.extension,
        durationMs = video.durationMs,
        playedPositionMs = video.playedPositionMs,
        progressFraction = video.progressFraction,
        isPartiallyWatched = video.isPartiallyWatched,
        compact = true,
        modifier = Modifier
          .width(FogDimensions.CompactThumbWidth)
          .aspectRatio(16f / 10f)
          .clip(FogShapes.Thumbnail),
      )
      Spacer(modifier = Modifier.width(FogSpacing.Medium))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        val statsText = remember(
          video.width,
          video.height,
          video.frameRate,
          video.videoBitrateBps,
          video.totalBitrateBps,
          video.sizeBytes,
          video.playedPositionMs,
          video.durationMs,
        ) {
          buildCompactStatsLine(video)
        }
        if (statsText.isNotEmpty()) {
          Text(
            text = statsText,
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (video.badges.isNotEmpty()) {
          CodecBadgeRow(badges = video.badges, maxBadges = 4)
        }
      }
      IconButton(onClick = onInfoClick) {
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = stringResource(R.string.library_video_info),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(FogDimensions.IconMedium),
        )
      }
    }
  }
}

@Composable
internal fun VideoThumbnailBox(
  bitmap: Bitmap?,
  isLoading: Boolean,
  extension: String,
  durationMs: Long,
  playedPositionMs: Long,
  progressFraction: Float,
  isPartiallyWatched: Boolean,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  Box(
    modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (compact) 32.dp else FogSpacing.Hero)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, FogColors.OverlayGradientEnd),
            ),
          ),
      )
    } else if (isLoading) {
      ThumbnailShimmerPlaceholder(compact = compact)
    } else {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Movie,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = FogAlpha.DisabledContent),
          modifier = Modifier.size(if (compact) FogDimensions.IconLarge else FogDimensions.IconHero),
        )
      }
    }

    // File extension pill (top-left)
    if (extension.isNotBlank()) {
      OverlayPill(
        text = ".${extension.uppercase(Locale.US)}",
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(if (compact) FogSpacing.XSmall else FogSpacing.Small),
      )
    }

    // Played progress text pill (bottom-left, only for rich card when partially watched)
    if (!compact && isPartiallyWatched) {
      val playedText = MediaFormatUtils.formatPlayedProgress(playedPositionMs, durationMs)
      if (playedText.isNotEmpty()) {
        OverlayPill(
          text = playedText,
          containerColor = MaterialTheme.colorScheme.primary.copy(alpha = FogAlpha.PanelDefault),
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(
              start = FogSpacing.Small,
              bottom = if (progressFraction > 0f) FogSpacing.Medium else FogSpacing.Small,
            ),
        )
      }
    }

    // Duration pill (bottom-right)
    if (durationMs > 0L) {
      OverlayPill(
        text = MediaFormatUtils.formatDuration(durationMs),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(
            end = if (compact) FogSpacing.XSmall else FogSpacing.Small,
            bottom = if (progressFraction > 0f) {
              if (compact) FogSpacing.Small else FogSpacing.Medium
            } else {
              if (compact) FogSpacing.XSmall else FogSpacing.Small
            },
          ),
      )
    }

    // Watched progress bar along bottom edge
    if (progressFraction > 0f) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(4.dp)
          .align(Alignment.BottomCenter)
          .background(FogColors.PlayerInactiveTrack),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(progressFraction)
            .height(4.dp)
            .background(MaterialTheme.colorScheme.primary),
        )
      }
    }
  }
}

@Composable
private fun ThumbnailShimmerPlaceholder(compact: Boolean) {
  val transition = rememberInfiniteTransition(label = "thumbnail_shimmer")
  val pulseAlpha by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.72f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "shimmer_alpha",
  )
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { alpha = pulseAlpha }
        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
    Icon(
      imageVector = Icons.Rounded.Movie,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = FogAlpha.DisabledContent),
      modifier = Modifier.size(if (compact) FogDimensions.IconDefault else FogDimensions.IconHero),
    )
  }
}

@Composable
private fun OverlayPill(
  text: String,
  modifier: Modifier = Modifier,
  containerColor: Color = FogColors.OverlayBadgeContainer,
  contentColor: Color = FogColors.OverlayBadgeContent,
) {
  Surface(
    modifier = modifier,
    shape = FogShapes.ThumbnailOverlay,
    color = containerColor,
    contentColor = contentColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.tabularSemiBold(),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = 2.dp),
    )
  }
}

private fun buildStatsLine(video: MediaVideoItem): String {
  val parts = mutableListOf<String>()
  val res = MediaFormatUtils.formatResolutionShort(video.width, video.height)
  if (res.isNotEmpty()) parts += res
  val fps = MediaFormatUtils.formatFrameRate(video.frameRate)
  if (fps.isNotEmpty()) parts += fps
  val bitrate = MediaFormatUtils.formatBitrate(
    video.totalBitrateBps.takeIf { it > 0L } ?: video.videoBitrateBps,
  )
  if (bitrate.isNotEmpty()) parts += bitrate
  if (video.sizeBytes > 0L) parts += MediaFormatUtils.formatFileSize(video.sizeBytes)
  val date = MediaFormatUtils.formatDateModified(video.dateModifiedMs)
  if (date.isNotEmpty()) parts += date
  return parts.joinToString(" · ")
}

private fun buildCompactStatsLine(video: MediaVideoItem): String {
  val parts = mutableListOf<String>()
  val res = MediaFormatUtils.formatResolutionShort(video.width, video.height)
  if (res.isNotEmpty()) parts += res
  val fps = MediaFormatUtils.formatFrameRate(video.frameRate)
  if (fps.isNotEmpty()) parts += fps
  if (video.sizeBytes > 0L) parts += MediaFormatUtils.formatFileSize(video.sizeBytes)
  if (video.isPartiallyWatched) {
    parts += MediaFormatUtils.formatPlayedProgress(video.playedPositionMs, video.durationMs)
  }
  return parts.joinToString(" · ")
}
