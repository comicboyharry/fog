package live.mehiz.mpvkt.ui.library.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.ui.player.manager.LiveMediaSnapshot
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.computeAdaptiveSideSheetWidth
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.utils.media.CodecBadgeParser
import live.mehiz.mpvkt.utils.media.MediaFormatUtils
import live.mehiz.mpvkt.utils.media.MediaMetadataEngine
import live.mehiz.mpvkt.utils.media.MediaMetadataInfo
import live.mehiz.mpvkt.utils.media.MediaVideoItem
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Convenience overload for opening [MediaInfoSheet] directly from [live.mehiz.mpvkt.ui.player.PlayerActivity]
 * using only the active media [Uri].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaInfoSheet(
  uri: Uri,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  fallbackTitle: String = "",
  playedPositionMs: Long = 0L,
  liveSnapshot: LiveMediaSnapshot? = null,
  useAdaptivePlayerChrome: Boolean = false,
) {
  val context = LocalContext.current
  // Key only by uri so live playback position updates never reset the sheet to a loading spinner.
  var baseVideo by remember(uri) { mutableStateOf<MediaVideoItem?>(null) }
  var hasError by remember(uri) { mutableStateOf(false) }
  var retryTrigger by remember(uri) { mutableIntStateOf(0) }

  LaunchedEffect(uri, fallbackTitle, retryTrigger) {
    hasError = false
    val inspected = try {
      MediaMetadataEngine.inspectSingleUri(
        context = context,
        uri = uri,
        fallbackTitle = fallbackTitle,
        playedPositionMs = playedPositionMs,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      null
    }
    baseVideo = inspected
    hasError = inspected == null
  }

  val video = remember(baseVideo, liveSnapshot, playedPositionMs) {
    val current = baseVideo ?: return@remember null
    val merged = if (liveSnapshot != null) mergeLiveSnapshot(current, liveSnapshot) else current
    if (playedPositionMs > 0L) merged.copy(playedPositionMs = playedPositionMs) else merged
  }

  val isAdaptive = rememberIsAdaptiveMediaInfo(useAdaptivePlayerChrome)
  if (video != null) {
    MediaInfoSheet(
      video = video,
      onDismissRequest = onDismissRequest,
      modifier = modifier,
      useAdaptivePlayerChrome = useAdaptivePlayerChrome,
    )
  } else if (isAdaptive) {
    AdaptiveMediaInfoStateSheet(
      hasError = hasError,
      onRetry = { retryTrigger++ },
      onDismissRequest = onDismissRequest,
      modifier = modifier,
    )
  } else {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(
      onDismissRequest = onDismissRequest,
      sheetState = sheetState,
      shape = FogShapes.SheetTop,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      scrimColor = FogColors.SheetBackdrop,
      modifier = modifier,
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (hasError) 260.dp else 220.dp)
          .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
      ) {
        MediaInfoStateContent(
          hasError = hasError,
          onRetry = { retryTrigger++ },
          onClose = onDismissRequest,
        )
      }
    }
  }
}

@Composable
private fun rememberIsAdaptiveMediaInfo(useAdaptivePlayerChrome: Boolean): Boolean {
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  return useAdaptivePlayerChrome || isLandscape
}

@Composable
private fun MediaInfoStateContent(
  hasError: Boolean,
  onRetry: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(horizontal = MaterialTheme.spacing.large, vertical = FogSpacing.Medium),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    if (hasError) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(FogDimensions.IconLarge),
      )
      Text(
        text = stringResource(R.string.library_load_error),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ExpressiveTonalPillButton(
          label = stringResource(R.string.generic_retry),
          onClick = onRetry,
          tone = ExpressiveTone.Primary,
          selected = true,
          shape = fogConnectedSegmentShape(index = 0, count = 2),
        )
        ExpressiveTonalPillButton(
          label = stringResource(R.string.generic_close),
          onClick = onClose,
          tone = ExpressiveTone.Neutral,
          selected = false,
          shape = fogConnectedSegmentShape(index = 1, count = 2),
        )
      }
    } else {
      FogLoadingIndicator(contained = true)
      Text(
        text = stringResource(R.string.media_info_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AdaptiveMediaInfoStateSheet(
  hasError: Boolean,
  onRetry: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val scrimColor = if (isLandscape) FogColors.PlayerSheetBackdropLandscape else FogColors.PlayerSheetBackdropPortrait
  BackHandler(onBack = onDismissRequest)
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(scrimColor),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismissRequest,
        ),
    )
    Surface(
      modifier = (if (isLandscape) {
        Modifier
          .align(Alignment.CenterEnd)
          .width(computeAdaptiveSideSheetWidth(configuration.screenWidthDp.dp))
          .fillMaxHeight()
      } else {
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .heightIn(max = configuration.screenHeightDp.dp * FogDimensions.BottomSheetMaxHeightFraction)
      }).clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
      ),
      shape = if (isLandscape) FogShapes.SideSheetStart else FogShapes.SheetTop,
      color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = FogAlpha.PanelDefault),
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(
        FogDimensions.HairlineBorder,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.SubtleBorder),
      ),
    ) {
      Box(
        modifier = Modifier
          .then(
            if (isLandscape) {
              Modifier
                .fillMaxSize()
                .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                .padding(end = FogDimensions.CurvedEdgeSafety)
            } else {
              Modifier
                .fillMaxWidth()
                .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            },
          )
          .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Medium),
        contentAlignment = Alignment.Center,
      ) {
        MediaInfoStateContent(
          hasError = hasError,
          onRetry = onRetry,
          onClose = onDismissRequest,
        )
      }
    }
  }
}

@Composable
private fun AdaptiveMediaInfoContainer(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val scrimColor = if (isLandscape) FogColors.PlayerSheetBackdropLandscape else FogColors.PlayerSheetBackdropPortrait
  BackHandler(onBack = onDismissRequest)
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(scrimColor),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismissRequest,
        ),
    )
    Surface(
      modifier = (if (isLandscape) {
        Modifier
          .align(Alignment.CenterEnd)
          .width(computeAdaptiveSideSheetWidth(configuration.screenWidthDp.dp))
          .fillMaxHeight()
      } else {
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .heightIn(max = configuration.screenHeightDp.dp * FogDimensions.BottomSheetMaxHeightFraction)
      }).clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
      ),
      shape = if (isLandscape) FogShapes.SideSheetStart else FogShapes.SheetTop,
      color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = FogAlpha.PanelDefault),
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = BorderStroke(
        FogDimensions.HairlineBorder,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.SubtleBorder),
      ),
    ) {
      if (isLandscape) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(end = FogDimensions.CurvedEdgeSafety),
        ) {
          content()
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(top = FogSpacing.Small),
        ) {
          content()
        }
      }
    }
  }
}

private fun mergeLiveSnapshot(base: MediaVideoItem, live: LiveMediaSnapshot): MediaVideoItem {
  val width = if (live.width > 0) live.width else base.width
  val height = if (live.height > 0) live.height else base.height
  val fps = if (live.fps > 0f) live.fps else base.frameRate
  val videoBitrate = if (live.videoBitrateBps > 0L) live.videoBitrateBps else base.videoBitrateBps
  val audioBitrate = if (live.audioBitrateBps > 0L) live.audioBitrateBps else base.audioBitrateBps
  val totalBitrate = if (videoBitrate > 0L && audioBitrate > 0L) {
    videoBitrate + audioBitrate
  } else {
    base.totalBitrateBps.takeIf { it > 0L } ?: (videoBitrate + audioBitrate)
  }
  val videoCodec = live.videoCodec.ifBlank { base.videoCodec.orEmpty() }.ifBlank { null }
  val audioCodec = live.audioCodec.ifBlank { base.audioCodec.orEmpty() }.ifBlank { null }
  val hdrFormat = when {
    live.hasDolbyVision -> live.hdrLabel.ifBlank { "Dolby Vision" }
    live.hdrLabel.isNotBlank() && !live.hdrLabel.startsWith("SDR") -> live.hdrLabel
    else -> base.hdrFormat
  }
  val bitDepth = if (live.bitDepth > 0) live.bitDepth else base.bitDepth
  val ext = base.extension.ifBlank { live.fileFormat.substringBefore(',').trim() }
  val info = MediaMetadataInfo(
    displayName = base.displayName.ifBlank { live.title },
    extension = ext,
    width = width,
    height = height,
    frameRate = fps,
    videoBitrateBps = videoBitrate,
    audioBitrateBps = audioBitrate,
    totalBitrateBps = totalBitrate,
    videoCodec = videoCodec,
    audioCodec = audioCodec,
    audioChannels = if (live.audioChannels > 0) live.audioChannels else base.audioChannels,
    audioSampleRateHz = if (live.audioSampleRate > 0) live.audioSampleRate else base.audioSampleRateHz,
    audioFormatHint = if (live.hasAtmos) "Atmos" else "",
    bitDepth = bitDepth,
    hdrFormat = hdrFormat,
    subtitleCount = maxOf(live.subtitleCount, base.subtitleCount),
    durationMs = if (live.durationMs > 0L) live.durationMs else base.durationMs,
    maxCll = base.maxCll,
    maxFall = base.maxFall,
    subtitleCodecs = base.subtitleCodecs,
  )
  val badges = CodecBadgeParser.parse(info, includeContainer = true)
  return base.copy(
    title = base.title.ifBlank { live.title },
    extension = ext,
    sizeBytes = if (live.fileSizeBytes > 0L) live.fileSizeBytes else base.sizeBytes,
    durationMs = if (live.durationMs > 0L) live.durationMs else base.durationMs,
    playedPositionMs = if (live.positionMs > 0L) live.positionMs else base.playedPositionMs,
    width = width,
    height = height,
    frameRate = fps,
    videoBitrateBps = videoBitrate,
    audioBitrateBps = audioBitrate,
    totalBitrateBps = totalBitrate,
    videoCodec = videoCodec,
    audioCodec = audioCodec,
    audioChannels = info.audioChannels,
    audioSampleRateHz = info.audioSampleRateHz,
    bitDepth = bitDepth,
    hdrFormat = hdrFormat,
    subtitleCount = info.subtitleCount,
    badges = badges.ifEmpty { base.badges },
    fullPath = base.fullPath?.takeIf { it.isNotBlank() } ?: live.path.takeIf { it.isNotBlank() },
    isMetadataEnriched = true,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MediaInfoSheet(
  video: MediaVideoItem,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  onPlayClick: (() -> Unit)? = null,
  useAdaptivePlayerChrome: Boolean = false,
) {
  val context = LocalContext.current
  val motionScheme = MaterialTheme.motionScheme
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  var enrichedVideo by remember(video.cacheKey) { mutableStateOf(video) }
  var thumbnail by remember(video.cacheKey) {
    mutableStateOf<Bitmap?>(MediaMetadataEngine.getCachedThumbnail(video.uri))
  }
  var isThumbnailLoading by remember(video.cacheKey) { mutableStateOf(thumbnail == null) }
  var showFullDetails by remember { mutableStateOf(true) }

  LaunchedEffect(video) {
    enrichedVideo = if (
      video.isMetadataEnriched ||
      !enrichedVideo.isMetadataEnriched ||
      video.cacheKey != enrichedVideo.cacheKey
    ) {
      video
    } else {
      enrichedVideo.copy(playedPositionMs = video.playedPositionMs)
    }
  }

  LaunchedEffect(video.cacheKey, video.dateModifiedMs, video.sizeBytes) {
    if (thumbnail == null) {
      isThumbnailLoading = true
      try {
        thumbnail = MediaMetadataEngine.extractThumbnail(
          context = context,
          uri = video.uri,
          durationMs = video.durationMs,
          targetWidthPx = 640,
          sizeBytes = video.sizeBytes,
          dateModifiedMs = video.dateModifiedMs,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Leave placeholder visible on unreadable media.
      } finally {
        isThumbnailLoading = false
      }
    }
    if (!enrichedVideo.isMetadataEnriched) {
      try {
        val snapshot = MediaMetadataEngine.extractMetadata(
          context = context,
          uri = video.uri,
          displayName = video.displayName,
          extension = video.extension,
          fallbackWidth = video.width,
          fallbackHeight = video.height,
          fallbackDurationMs = video.durationMs,
          sizeBytes = video.sizeBytes,
          dateModifiedMs = video.dateModifiedMs,
          fullPath = video.fullPath,
        )
        enrichedVideo = MediaMetadataEngine.mergeSnapshot(enrichedVideo, snapshot)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Keep base MediaStore metadata on extraction errors.
      }
    }
  }

  val isAdaptive = rememberIsAdaptiveMediaInfo(useAdaptivePlayerChrome)
  val badgesImmutable = remember(enrichedVideo.badges) { enrichedVideo.badges.toImmutableList() }
  val sheetContent: @Composable () -> Unit = {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = MaterialTheme.spacing.medium)
        .padding(bottom = MaterialTheme.spacing.large)
        .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      // Header thumbnail preview
      VideoThumbnailBox(
        bitmap = thumbnail,
        isLoading = isThumbnailLoading,
        extension = enrichedVideo.extension,
        durationMs = enrichedVideo.durationMs,
        playedPositionMs = enrichedVideo.playedPositionMs,
        progressFraction = enrichedVideo.progressFraction,
        isPartiallyWatched = enrichedVideo.isPartiallyWatched,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f)
          .clip(FogShapes.Thumbnail),
        badges = badgesImmutable,
        width = enrichedVideo.width,
        height = enrichedVideo.height,
        videoCodec = enrichedVideo.videoCodec,
        hdrFormat = enrichedVideo.hdrFormat,
      )

      // Title + Badges
      Column(verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall)) {
        Text(
          text = enrichedVideo.title,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        val metaSub = listOfNotNull(
          enrichedVideo.year,
          enrichedVideo.seasonEpisodeTag,
          MediaFormatUtils.formatResolutionShort(enrichedVideo.width, enrichedVideo.height).takeIf { it.isNotEmpty() },
        ).joinToString(" · ")
        if (metaSub.isNotEmpty()) {
          Text(
            text = metaSub,
            style = MaterialTheme.typography.bodyMedium.tabularNums(),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (enrichedVideo.badges.isNotEmpty()) {
          Spacer(modifier = Modifier.height(FogSpacing.XSmall))
          CodecBadgeRow(badges = enrichedVideo.badges)
        }
      }

      if (onPlayClick != null) {
        Button(
          onClick = {
            onDismissRequest()
            onPlayClick()
          },
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(FogDimensions.IconMedium),
          )
          Spacer(modifier = Modifier.width(FogSpacing.Small))
          Text(text = stringResource(R.string.library_play_video))
        }
      }

      // Copyable full file path
      val displayPath = enrichedVideo.fullPath?.takeIf { it.isNotBlank() } ?: enrichedVideo.uri.toString()
      Surface(
        shape = FogShapes.CardCompact,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .clip(FogShapes.CardCompact)
          .clickable { copyPathToClipboard(context, displayPath) },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              start = MaterialTheme.spacing.small,
              end = MaterialTheme.spacing.extraSmall,
              top = MaterialTheme.spacing.smaller,
              bottom = MaterialTheme.spacing.smaller,
            ),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(FogDimensions.IconMedium),
          )
          Spacer(modifier = Modifier.width(FogSpacing.Medium))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.media_info_section_path),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = displayPath,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = { copyPathToClipboard(context, displayPath) }) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.media_info_copy_path),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(FogDimensions.IconMedium),
            )
          }
        }
      }

      // Expand / collapse toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = { showFullDetails = !showFullDetails },
          modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
        ) {
          Text(
            text = stringResource(
              if (showFullDetails) R.string.media_info_show_less else R.string.media_info_show_more,
            ),
          )
          Spacer(modifier = Modifier.width(FogSpacing.XSmall))
          Icon(
            imageVector = if (showFullDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(FogDimensions.IconMedium),
          )
        }
      }

      // File Section
      val unknown = stringResource(R.string.media_info_unknown)
      val playedSummary = if (enrichedVideo.playedPositionMs > 0L && enrichedVideo.durationMs > 0L) {
        val percent = (enrichedVideo.progressFraction * 100f).roundToInt().coerceIn(0, 100)
        stringResource(
          R.string.media_info_played_progress,
          MediaFormatUtils.formatDuration(enrichedVideo.playedPositionMs.coerceAtMost(enrichedVideo.durationMs)),
          MediaFormatUtils.formatDuration(enrichedVideo.durationMs),
          percent,
        )
      } else {
        stringResource(R.string.media_info_not_started)
      }

      MetadataSectionCard(
        title = stringResource(R.string.media_info_section_file),
        icon = Icons.Rounded.Description,
        rows = buildList {
          add(stringResource(R.string.media_info_filename) to enrichedVideo.displayName)
          if (showFullDetails && enrichedVideo.folderName.isNotBlank()) {
            add(stringResource(R.string.media_info_folder) to enrichedVideo.folderName)
          }
          add(
            stringResource(R.string.media_info_container) to enrichedVideo.extension
              .takeIf { it.isNotBlank() }?.uppercase(Locale.US).orEmpty().ifBlank { unknown },
          )
          add(
            stringResource(R.string.media_info_size) to enrichedVideo.sizeBytes
              .takeIf { it > 0L }?.let(MediaFormatUtils::formatFileSize).orEmpty().ifBlank { unknown },
          )
          add(
            stringResource(R.string.media_info_duration) to enrichedVideo.durationMs
              .takeIf { it > 0L }?.let(MediaFormatUtils::formatDuration).orEmpty().ifBlank { unknown },
          )
          add(stringResource(R.string.media_info_played_time) to playedSummary)
          if (showFullDetails) {
            add(
              stringResource(R.string.media_info_date_modified) to MediaFormatUtils
                .formatDateModified(enrichedVideo.dateModifiedMs)
                .ifBlank { unknown },
            )
          }
        }.toImmutableList(),
      )

      if (showFullDetails) {
        // Video Section
        val sdrLabel = stringResource(R.string.media_info_sdr)
        val maxCll = enrichedVideo.maxCll ?: 0
        val maxFall = enrichedVideo.maxFall ?: 0
        MetadataSectionCard(
          title = stringResource(R.string.media_info_section_video),
          icon = Icons.Rounded.Videocam,
          rows = buildList {
            add(
              stringResource(R.string.media_info_resolution) to MediaFormatUtils
                .formatResolution(enrichedVideo.width, enrichedVideo.height)
                .ifBlank { unknown },
            )
            add(
              stringResource(R.string.media_info_aspect_ratio) to MediaFormatUtils
                .formatAspectRatio(enrichedVideo.width, enrichedVideo.height)
                .ifBlank { unknown },
            )
            add(
              stringResource(R.string.media_info_frame_rate) to MediaFormatUtils
                .formatFrameRate(enrichedVideo.frameRate)
                .ifBlank { unknown },
            )
            add(stringResource(R.string.media_info_video_codec) to (enrichedVideo.videoCodec ?: unknown))
            add(
              stringResource(R.string.media_info_bit_depth) to if (enrichedVideo.bitDepth > 0) {
                stringResource(R.string.media_info_bit_depth_value, enrichedVideo.bitDepth)
              } else {
                unknown
              },
            )
            add(stringResource(R.string.media_info_hdr_format) to (enrichedVideo.hdrFormat ?: sdrLabel))
            when {
              maxCll > 0 && maxFall > 0 -> add(
                stringResource(R.string.media_info_max_cll_fall) to
                  stringResource(R.string.media_info_max_cll_fall_value, maxCll, maxFall),
              )
              maxCll > 0 -> add(
                stringResource(R.string.media_info_max_cll) to
                  stringResource(R.string.media_info_nits_value, maxCll),
              )
              maxFall > 0 -> add(
                stringResource(R.string.media_info_max_fall) to
                  stringResource(R.string.media_info_nits_value, maxFall),
              )
            }
            add(
              stringResource(R.string.media_info_video_bitrate) to MediaFormatUtils
                .formatBitrate(enrichedVideo.videoBitrateBps)
                .ifBlank { unknown },
            )
            add(
              stringResource(R.string.media_info_total_bitrate) to MediaFormatUtils
                .formatBitrate(enrichedVideo.totalBitrateBps)
                .ifBlank { unknown },
            )
          }.toImmutableList(),
        )

        // Audio Section
        MetadataSectionCard(
          title = stringResource(R.string.media_info_section_audio),
          icon = Icons.Rounded.Audiotrack,
          rows = listOf(
            stringResource(R.string.media_info_audio_codec) to (enrichedVideo.audioCodec ?: unknown),
            stringResource(R.string.media_info_audio_channels) to MediaFormatUtils
              .formatChannels(enrichedVideo.audioChannels)
              .ifBlank { unknown },
            stringResource(R.string.media_info_audio_bitrate) to MediaFormatUtils
              .formatBitrate(enrichedVideo.audioBitrateBps)
              .ifBlank { unknown },
            stringResource(R.string.media_info_sample_rate) to MediaFormatUtils
              .formatSampleRate(enrichedVideo.audioSampleRateHz)
              .ifBlank { unknown },
          ).toImmutableList(),
        )

        // Subtitles Section
        MetadataSectionCard(
          title = stringResource(R.string.media_info_section_subtitles),
          icon = Icons.Rounded.Subtitles,
          rows = buildList {
            add(
              stringResource(R.string.media_info_subtitle_tracks) to if (enrichedVideo.subtitleCount > 0) {
                enrichedVideo.subtitleCount.toString()
              } else {
                stringResource(R.string.media_info_none)
              },
            )
            enrichedVideo.subtitleCodecs?.takeIf { it.isNotBlank() }?.let { codecs ->
              add(stringResource(R.string.media_info_subtitle_codecs) to codecs)
            }
          }.toImmutableList(),
        )
      }
    }
  }

  if (isAdaptive) {
    AdaptiveMediaInfoContainer(onDismissRequest = onDismissRequest, modifier = modifier) {
      sheetContent()
    }
  } else {
    ModalBottomSheet(
      onDismissRequest = onDismissRequest,
      sheetState = sheetState,
      shape = FogShapes.SheetTop,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      scrimColor = FogColors.SheetBackdrop,
      modifier = modifier,
    ) {
      Box(modifier = Modifier.navigationBarsPadding()) {
        sheetContent()
      }
    }
  }
}

@Composable
private fun MetadataSectionCard(
  title: String,
  icon: ImageVector,
  rows: ImmutableList<Pair<String, String>>,
) {
  Surface(
    shape = FogShapes.Card,
    color = MaterialTheme.colorScheme.surfaceContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
        modifier = Modifier.padding(bottom = FogSpacing.Small),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(FogDimensions.IconMedium),
        )
        Text(
          text = title.uppercase(Locale.getDefault()),
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      rows.forEachIndexed { index, (label, value) ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = FogSpacing.XSmall),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
          )
          Spacer(modifier = Modifier.width(FogSpacing.Medium))
          Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabularNums().copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.58f),
          )
        }
        if (index < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))
        }
      }
    }
  }
}

private fun copyPathToClipboard(context: Context, path: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
  val copied = runCatching {
    clipboard.setPrimaryClip(ClipData.newPlainText("File path", path))
  }.isSuccess
  // Android 13+ displays its own system clipboard confirmation UI.
  if (copied && Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
    Toast.makeText(context, R.string.media_info_path_copied, Toast.LENGTH_SHORT).show()
  }
}
