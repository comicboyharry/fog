package live.mehiz.mpvkt.ui.library.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.manager.LiveMediaSnapshot
import live.mehiz.mpvkt.ui.theme.spacing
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
) {
  val context = LocalContext.current
  var inspectedVideo by remember(uri, playedPositionMs, liveSnapshot) { mutableStateOf<MediaVideoItem?>(null) }

  LaunchedEffect(uri, fallbackTitle, playedPositionMs, liveSnapshot) {
    val base = MediaMetadataEngine.inspectSingleUri(
      context = context,
      uri = uri,
      fallbackTitle = fallbackTitle,
      playedPositionMs = playedPositionMs,
    )
    inspectedVideo = if (liveSnapshot != null) mergeLiveSnapshot(base, liveSnapshot) else base
  }

  val video = inspectedVideo
  if (video != null) {
    MediaInfoSheet(
      video = video,
      onDismissRequest = onDismissRequest,
      modifier = modifier,
    )
  } else {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(
      onDismissRequest = onDismissRequest,
      sheetState = sheetState,
      modifier = modifier,
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(220.dp)
          .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
          CircularProgressIndicator()
          Text(
            text = stringResource(R.string.media_info_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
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
  val totalBitrate = (videoBitrate + audioBitrate).takeIf { it > 0L } ?: base.totalBitrateBps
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaInfoSheet(
  video: MediaVideoItem,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  onPlayClick: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  var enrichedVideo by remember(video.cacheKey, video.playedPositionMs) { mutableStateOf(video) }
  var thumbnail by remember(video.cacheKey) {
    mutableStateOf<Bitmap?>(MediaMetadataEngine.getCachedThumbnail(video.uri))
  }
  var isThumbnailLoading by remember(video.cacheKey) { mutableStateOf(thumbnail == null) }
  var showFullDetails by remember { mutableStateOf(true) }

  LaunchedEffect(video) {
    if (video.isMetadataEnriched || video.cacheKey != enrichedVideo.cacheKey ||
      video.playedPositionMs != enrichedVideo.playedPositionMs
    ) {
      enrichedVideo = video
    }
  }

  LaunchedEffect(video.cacheKey, video.dateModifiedMs, video.sizeBytes) {
    if (thumbnail == null) {
      isThumbnailLoading = true
      thumbnail = MediaMetadataEngine.extractThumbnail(context, video.uri, video.durationMs, targetWidthPx = 640)
      isThumbnailLoading = false
    }
    if (!enrichedVideo.isMetadataEnriched) {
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
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    sheetState = sheetState,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = MaterialTheme.spacing.medium)
        .padding(bottom = MaterialTheme.spacing.large)
        .navigationBarsPadding()
        .animateContentSize(),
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
          .clip(RoundedCornerShape(18.dp)),
      )

      // Title + Badges
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = enrichedVideo.title,
          style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        val metaSub = listOfNotNull(
          enrichedVideo.year,
          enrichedVideo.seasonEpisodeTag,
          MediaFormatUtils.formatResolutionShort(enrichedVideo.width, enrichedVideo.height).takeIf { it.isNotEmpty() },
        ).joinToString(" · ")
        if (metaSub.isNotEmpty()) {
          Text(
            text = metaSub,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        if (enrichedVideo.badges.isNotEmpty()) {
          Spacer(modifier = Modifier.height(2.dp))
          CodecBadgeRow(badges = enrichedVideo.badges)
        }
      }

      if (onPlayClick != null) {
        Button(
          onClick = {
            onDismissRequest()
            onPlayClick()
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.library_play_video))
        }
      }

      // Copyable full file path
      val displayPath = enrichedVideo.fullPath?.takeIf { it.isNotBlank() } ?: enrichedVideo.uri.toString()
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .clickable { copyPathToClipboard(context, displayPath) },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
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
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      // Expand / collapse toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = { showFullDetails = !showFullDetails }) {
          Text(
            text = stringResource(
              if (showFullDetails) R.string.media_info_show_less else R.string.media_info_show_more,
            ),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = if (showFullDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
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
        },
      )

      if (showFullDetails) {
        // Video Section
        val sdrLabel = stringResource(R.string.media_info_sdr)
        MetadataSectionCard(
          title = stringResource(R.string.media_info_section_video),
          icon = Icons.Rounded.Videocam,
          rows = listOf(
            stringResource(R.string.media_info_resolution) to MediaFormatUtils
              .formatResolution(enrichedVideo.width, enrichedVideo.height)
              .ifBlank { unknown },
            stringResource(R.string.media_info_aspect_ratio) to MediaFormatUtils
              .formatAspectRatio(enrichedVideo.width, enrichedVideo.height)
              .ifBlank { unknown },
            stringResource(R.string.media_info_frame_rate) to MediaFormatUtils
              .formatFrameRate(enrichedVideo.frameRate)
              .ifBlank { unknown },
            stringResource(R.string.media_info_video_codec) to (enrichedVideo.videoCodec ?: unknown),
            stringResource(R.string.media_info_bit_depth) to if (enrichedVideo.bitDepth > 0) {
              stringResource(R.string.media_info_bit_depth_value, enrichedVideo.bitDepth)
            } else {
              unknown
            },
            stringResource(R.string.media_info_hdr_format) to (enrichedVideo.hdrFormat ?: sdrLabel),
            stringResource(R.string.media_info_video_bitrate) to MediaFormatUtils
              .formatBitrate(enrichedVideo.videoBitrateBps)
              .ifBlank { unknown },
            stringResource(R.string.media_info_total_bitrate) to MediaFormatUtils
              .formatBitrate(enrichedVideo.totalBitrateBps)
              .ifBlank { unknown },
          ),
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
          ),
        )

        // Subtitles Section
        MetadataSectionCard(
          title = stringResource(R.string.media_info_section_subtitles),
          icon = Icons.Rounded.Subtitles,
          rows = listOf(
            stringResource(R.string.media_info_subtitle_tracks) to if (enrichedVideo.subtitleCount > 0) {
              enrichedVideo.subtitleCount.toString()
            } else {
              stringResource(R.string.media_info_none)
            },
          ),
        )
      }
    }
  }
}

@Composable
private fun MetadataSectionCard(
  title: String,
  icon: ImageVector,
  rows: List<Pair<String, String>>,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title.uppercase(Locale.US),
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
          ),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      rows.forEachIndexed { index, (label, value) ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.44f),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.56f),
          )
        }
        if (index < rows.lastIndex) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
      }
    }
  }
}

private fun copyPathToClipboard(context: Context, path: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
  clipboard.setPrimaryClip(ClipData.newPlainText("File path", path))
  Toast.makeText(context, R.string.media_info_path_copied, Toast.LENGTH_SHORT).show()
}
