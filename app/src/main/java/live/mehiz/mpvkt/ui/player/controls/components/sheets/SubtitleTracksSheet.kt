package live.mehiz.mpvkt.ui.player.controls.components.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.player.TrackNode
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import me.zhanghai.compose.preference.FooterPreference
import me.zhanghai.compose.preference.ProvidePreferenceLocals

@Composable
fun SubtitlesSheet(
  tracks: ImmutableList<TrackNode>,
  onSelect: (Int) -> Unit,
  onAddSubtitle: () -> Unit,
  onOpenSubtitleSettings: () -> Unit,
  onOpenSubtitleDelay: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  primarySubId: Int? = null,
  secondarySubId: Int? = null,
  onSelectPrimary: ((Int?) -> Unit)? = null,
  onSelectSecondary: ((Int?) -> Unit)? = null,
  onClearSubtitles: (() -> Unit)? = null,
) {
  GenericTracksSheet(
    tracks = tracks,
    key = { it.id },
    onDismissRequest = onDismissRequest,
    header = {
      AddTrackRow(
        stringResource(R.string.player_sheets_add_ext_sub),
        onAddSubtitle,
        actions = {
          if (onClearSubtitles != null) {
            IconButton(onClick = onClearSubtitles) {
              Icon(Icons.Default.SubtitlesOff, contentDescription = stringResource(R.string.power_subs_disable_all))
            }
          }
          IconButton(onClick = onOpenSubtitleSettings) {
            Icon(
              Icons.Default.Palette,
              contentDescription = stringResource(R.string.player_sheets_subtitles_settings_title),
            )
          }
          IconButton(onClick = onOpenSubtitleDelay) {
            Icon(
              Icons.Default.MoreTime,
              contentDescription = stringResource(R.string.player_sheets_sub_delay_card_title),
            )
          }
        },
      )
    },
    track = { track ->
      val isPrimary = primarySubId != null && track.id == primarySubId
      val isSecondary = secondarySubId != null && track.id == secondarySubId
      val selectionSlot = when {
        isPrimary -> 0
        isSecondary -> 1
        else -> track.mainSelection?.toInt() ?: -1
      }
      val subtitleDetail = buildList {
        track.codec?.uppercase()?.let { add(it) }
        if (track.external == true) add("EXT")
        if (track.forced == true) add("FORCED")
      }.joinToString(" · ")
      SubtitleTrackRow(
        title = getTrackTitle(track),
        detail = subtitleDetail,
        selected = selectionSlot,
        onClick = { onSelect(track.id) },
        onSelectPrimary = onSelectPrimary?.let { fn -> { fn(track.id) } },
        onSelectSecondary = onSelectSecondary?.let { fn -> { fn(track.id) } },
      )
    },
    footer = {
      ProvidePreferenceLocals {
        FooterPreference(
          summary = {
            Text(stringResource(R.string.player_sheets_subtitles_footer_secondary_sid_no_styles))
          },
        )
      }
    },
    modifier = modifier,
  )
}

@Composable
fun SubtitleTrackRow(
  title: String,
  selected: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  detail: String = "",
  onSelectPrimary: (() -> Unit)? = null,
  onSelectSecondary: (() -> Unit)? = null,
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
  ) {
    Checkbox(
      selected > -1,
      onCheckedChange = { _ -> onClick() },
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        fontStyle = if (selected > -1) FontStyle.Italic else FontStyle.Normal,
        fontWeight = if (selected > -1) FontWeight.Bold else FontWeight.Normal,
      )
      if (detail.isNotBlank()) {
        Text(
          detail,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (onSelectPrimary != null && onSelectSecondary != null) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = selected == 0,
          onClick = onSelectPrimary,
          label = { Text(stringResource(R.string.power_sub_primary_short)) },
        )
        FilterChip(
          selected = selected == 1,
          onClick = onSelectSecondary,
          label = { Text(stringResource(R.string.power_sub_secondary_short)) },
        )
      }
    } else if (selected != -1) {
      Spacer(modifier = Modifier.padding(start = FogSpacing.Small))
      Surface(
        shape = FogShapes.Badge,
        color = if (selected == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
      ) {
        Text(
          if (selected == 0) {
            stringResource(R.string.power_sub_primary_short)
          } else {
            stringResource(R.string.power_sub_secondary_short)
          },
          modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = 2.dp),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
