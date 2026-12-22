package live.mehiz.mpvkt.ui.player.controls.components.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.TrackNode
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums

@Composable
fun AudioTracksSheet(
  tracks: ImmutableList<TrackNode>,
  onSelect: (TrackNode) -> Unit,
  onAddAudioTrack: () -> Unit,
  onOpenDelayPanel: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  GenericTracksSheet(
    tracks = tracks,
    key = { it.id },
    onDismissRequest = onDismissRequest,
    header = {
      AddTrackRow(
        stringResource(R.string.player_sheets_add_ext_audio),
        onAddAudioTrack,
        actions = {
          IconButton(onClick = onOpenDelayPanel) {
            Icon(
              Icons.Default.MoreTime,
              contentDescription = stringResource(R.string.player_sheets_audio_delay_card_title),
            )
          }
        },
      )
    },
    track = { node ->
      AudioTrackRow(
        title = getTrackTitle(node),
        detail = formatAudioTrackDetail(node),
        isSelected = node.isSelected,
        onClick = { onSelect(node) },
      )
    },
    modifier = modifier,
  )
}

@Composable
fun AudioTrackRow(
  title: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  detail: String = "",
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .clickable(onClick = onClick)
      .padding(
        start = MaterialTheme.spacing.smaller,
        end = MaterialTheme.spacing.medium,
        top = FogSpacing.XSmall,
        bottom = FogSpacing.XSmall,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
  ) {
    RadioButton(
      isSelected,
      onClick,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
      )
      if (detail.isNotBlank()) {
        Text(
          detail,
          style = MaterialTheme.typography.labelSmall.tabularNums(),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun formatAudioTrackDetail(track: TrackNode): String = buildList {
  track.codec?.let { codec ->
    val norm = when (codec.lowercase()) {
      "eac3" -> "EAC3"
      "ac3" -> "AC3"
      "truehd" -> "TrueHD"
      "dts" -> if (track.codecProfile?.contains("HD", ignoreCase = true) == true) "DTS-HD" else "DTS"
      "flac" -> "FLAC"
      "opus" -> "Opus"
      "aac" -> "AAC"
      else -> codec.uppercase()
    }
    add(norm)
  }
  track.demuxChannels?.takeIf { it.isNotBlank() }?.let { add(it) }
    ?: track.demuxChannelCount?.let { count ->
      add(
        when (count) {
          8L -> "7.1"
          6L -> "5.1"
          2L -> "2.0"
          1L -> "1.0"
          else -> "${count}ch"
        },
      )
    }
  track.demuxSampleRate?.takeIf { it > 0 }?.let { add("${it / 1000} kHz") }
  track.demuxBitrate?.takeIf { it > 0 }?.let { add("${it / 1000} kbps") }
  if (track.external == true) add("EXT")
}.joinToString(" · ")
