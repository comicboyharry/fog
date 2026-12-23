package live.mehiz.mpvkt.ui.library.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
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
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogGradients
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import live.mehiz.mpvkt.utils.media.BadgeCategory
import live.mehiz.mpvkt.utils.media.CodecBadge
import live.mehiz.mpvkt.utils.media.CodecBadgeParser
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
      try {
        thumbnail = MediaMetadataEngine.extractThumbnail(
          context = context,
          uri = video.uri,
          durationMs = video.durationMs,
          sizeBytes = video.sizeBytes,
          dateModifiedMs = video.dateModifiedMs,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Keep fallback placeholder on unreadable media.
      } finally {
        isThumbnailLoading = false
      }
    }
    if (!latestVideo.isMetadataEnriched) {
      try {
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
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Leave base MediaStore fields intact on extraction failure.
      }
    }
  }

  val badgesImmutable = remember(video.badges) { video.badges.toImmutableList() }
  val interactionSource = remember { MutableInteractionSource() }
  val sheenTint = MaterialTheme.colorScheme.onSurface
  val sheenBrush = remember(sheenTint) { FogGradients.cardSurfaceSheen(sheenTint) }
  Card(
    modifier = modifier
      .fillMaxWidth()
      .fogExpressivePressScale(interactionSource, pressedScale = 0.98f)
      .clip(FogShapes.Card)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      ),
    shape = FogShapes.Card,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(sheenBrush),
    ) {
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
        badges = badgesImmutable,
        width = video.width,
        height = video.height,
        videoCodec = video.videoCodec,
        hdrFormat = video.hdrFormat,
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            start = FogSpacing.Medium,
            end = FogSpacing.XSmall,
            top = FogSpacing.Small,
            bottom = FogSpacing.Small,
          ),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
        ) {
          Text(
            text = video.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onInfoClick,
            modifier = Modifier.size(FogDimensions.MinTouchTarget),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = stringResource(R.string.library_video_info),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        val statsText = remember(
          video.year,
          video.seasonEpisodeTag,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = FogSpacing.Small),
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
      try {
        thumbnail = MediaMetadataEngine.extractThumbnail(
          context = context,
          uri = video.uri,
          durationMs = video.durationMs,
          targetWidthPx = 320,
          sizeBytes = video.sizeBytes,
          dateModifiedMs = video.dateModifiedMs,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Keep fallback placeholder on unreadable media.
      } finally {
        isThumbnailLoading = false
      }
    }
    if (!latestVideo.isMetadataEnriched) {
      try {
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
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Leave base MediaStore fields intact on extraction failure.
      }
    }
  }

  val badgesImmutable = remember(video.badges) { video.badges.toImmutableList() }
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .fogExpressivePressScale(interactionSource, pressedScale = 0.98f)
      .clip(FogShapes.CardCompact)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      ),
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
          .aspectRatio(16f / 9f)
          .clip(FogShapes.Thumbnail),
        badges = badgesImmutable,
        width = video.width,
        height = video.height,
        videoCodec = video.videoCodec,
        hdrFormat = video.hdrFormat,
      )
      Spacer(modifier = Modifier.width(FogSpacing.Small))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val statsText = remember(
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
      }
      IconButton(
        onClick = onInfoClick,
        modifier = Modifier.size(FogDimensions.MinTouchTarget),
      ) {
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
  badges: ImmutableList<CodecBadge> = persistentListOf(),
  width: Int = 0,
  height: Int = 0,
  videoCodec: String? = null,
  hdrFormat: String? = null,
) {
  val resolutionLabel = remember(width, height) {
    MediaFormatUtils.formatResolutionShort(width, height)
  }
  val hdrLabel = remember(badges, hdrFormat) {
    badges.firstOrNull { it.category == BadgeCategory.HDR }?.label
      ?: hdrCornerLabel(hdrFormat)
  }
  val topLeftBadges = remember(compact, resolutionLabel, hdrLabel) {
    if (compact) {
      listOfNotNull(hdrLabel?.let { it to true })
    } else {
      listOfNotNull(
        resolutionLabel.takeIf { it.isNotEmpty() }?.let { it to false },
        hdrLabel?.let { it to true },
      )
    }
  }
  val topRightLabel = remember(compact, badges, extension) {
    if (compact) {
      null
    } else {
      topAudioCornerLabel(badges)
        ?: extension.takeIf { it.isNotBlank() }?.let { ".${it.uppercase(Locale.US)}" }
    }
  }
  val bottomLeftCodecLabel = remember(compact, isPartiallyWatched, badges, videoCodec) {
    if (compact || isPartiallyWatched) {
      null
    } else {
      badges.firstOrNull { it.category == BadgeCategory.VIDEO }?.label
        ?: CodecBadgeParser.normalizeVideoCodec(videoCodec)
    }
  }
  val playedText = remember(compact, isPartiallyWatched, playedPositionMs, durationMs) {
    if (!compact && isPartiallyWatched) {
      MediaFormatUtils.formatPlayedProgress(playedPositionMs, durationMs).takeIf { it.isNotEmpty() }
    } else {
      null
    }
  }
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
      val topScrimBrush = remember { FogGradients.thumbnailTopScrim() }
      val bottomScrimBrush = remember { FogGradients.thumbnailBottomScrim() }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.36f)
          .align(Alignment.TopCenter)
          .background(topScrimBrush),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.48f)
          .align(Alignment.BottomCenter)
          .background(bottomScrimBrush),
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

    // Top corners: resolution + HDR (left), top audio/container (right) micro-badges.
    if (topLeftBadges.isNotEmpty() || topRightLabel != null) {
      Row(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .padding(if (compact) FogSpacing.XSmall else FogSpacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        if (topLeftBadges.isNotEmpty()) {
          Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
            verticalAlignment = Alignment.Top,
          ) {
            topLeftBadges.forEach { (label, isHdr) ->
              OverlayPill(
                text = label,
                containerColor = if (isHdr) {
                  MaterialTheme.colorScheme.tertiary.copy(alpha = FogAlpha.PanelDefault)
                } else {
                  FogColors.OverlayBadgeContainer
                },
                contentColor = if (isHdr) {
                  MaterialTheme.colorScheme.onTertiary
                } else {
                  FogColors.OverlayBadgeContent
                },
              )
            }
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
        if (topRightLabel != null) {
          Spacer(modifier = Modifier.width(FogSpacing.XSmall))
          OverlayPill(text = topRightLabel)
        }
      }
    }

    // Bottom corners: watched progress / video codec (left) + duration (right), guaranteed non-overlapping.
    val hasBottomLeft = playedText != null || bottomLeftCodecLabel != null
    val hasDuration = durationMs > 0L
    if (hasBottomLeft || hasDuration) {
      val bottomPad = if (progressFraction > 0f) {
        if (compact) FogSpacing.Small else FogSpacing.Medium
      } else {
        if (compact) FogSpacing.XSmall else FogSpacing.Small
      }
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(
            start = if (compact) FogSpacing.XSmall else FogSpacing.Small,
            end = if (compact) FogSpacing.XSmall else FogSpacing.Small,
            bottom = bottomPad,
          ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        if (hasBottomLeft) {
          Box(modifier = Modifier.weight(1f, fill = false)) {
            if (playedText != null) {
              OverlayPill(
                text = playedText,
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = FogAlpha.PanelDefault),
                contentColor = MaterialTheme.colorScheme.onPrimary,
              )
            } else if (bottomLeftCodecLabel != null) {
              OverlayPill(text = bottomLeftCodecLabel)
            }
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
        if (hasDuration) {
          if (hasBottomLeft) Spacer(modifier = Modifier.width(FogSpacing.XSmall))
          OverlayPill(text = MediaFormatUtils.formatDuration(durationMs))
        }
      }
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
  val base = MaterialTheme.colorScheme.surfaceContainerHigh
  val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
  val sheenColors = remember(base, highlight) { FogGradients.shimmerSheenColors(base, highlight) }
  val transition = rememberInfiniteTransition(label = "thumbnail_shimmer")
  val shimmerProgress = transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1100, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "shimmer_progress",
  )
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(base)
      .clipToBounds(),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          translationX = (shimmerProgress.value * 2f - 1f) * size.width
        }
        .drawWithCache {
          val brush = Brush.linearGradient(
            colors = sheenColors,
            start = Offset.Zero,
            end = Offset(size.width, size.height * 0.25f),
          )
          onDrawBehind {
            drawRect(brush = brush)
          }
        },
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
      modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Micro),
    )
  }
}

private fun hdrCornerLabel(hdrFormat: String?): String? {
  val value = hdrFormat.orEmpty().uppercase(Locale.US)
  if (value.isBlank()) return null
  return when {
    value.contains("DOLBY") || value.contains("DV") -> "DV"
    value.contains("HDR10+") || value.contains("HDR10PLUS") -> "HDR10+"
    value.contains("HDR10") || value.contains("ST 2084") || value.contains("PQ") -> "HDR10"
    value.contains("HLG") -> "HLG"
    value.contains("HDR") -> "HDR"
    else -> null
  }
}

private fun topAudioCornerLabel(badges: List<CodecBadge>): String? {
  val audioLabels = badges.filter { it.category == BadgeCategory.AUDIO }.map { it.label }
  if (audioLabels.isEmpty()) return null
  val priority = listOf(
    "Atmos", "TrueHD", "DTS-HD", "EAC3", "DTS", "FLAC",
    "Opus", "AAC", "AC3", "PCM", "Vorbis", "MP3",
  )
  return priority.firstOrNull { it in audioLabels } ?: audioLabels.firstOrNull()
}

private fun buildStatsLine(video: MediaVideoItem): String {
  val parts = mutableListOf<String>()
  listOfNotNull(video.year, video.seasonEpisodeTag).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { parts += it }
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
  val fps = MediaFormatUtils.formatFrameRate(video.frameRate)
  if (fps.isNotEmpty()) parts += fps
  if (video.sizeBytes > 0L) parts += MediaFormatUtils.formatFileSize(video.sizeBytes)
  if (video.isPartiallyWatched) {
    parts += MediaFormatUtils.formatPlayedProgress(video.playedPositionMs, video.durationMs)
  }
  return parts.joinToString(" · ")
}
