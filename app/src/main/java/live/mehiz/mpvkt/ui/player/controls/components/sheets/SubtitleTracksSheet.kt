package live.mehiz.mpvkt.ui.player.controls.components.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveMorphChip
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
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
            ExpressiveTonalIconButton(
              icon = Icons.Default.SubtitlesOff,
              contentDescription = stringResource(R.string.power_subs_disable_all),
              onClick = onClearSubtitles,
              tone = ExpressiveTone.Neutral,
            )
          }
          ExpressiveTonalIconButton(
            icon = Icons.Default.Palette,
            contentDescription = stringResource(R.string.player_sheets_subtitles_settings_title),
            onClick = onOpenSubtitleSettings,
            tone = ExpressiveTone.Neutral,
          )
          ExpressiveTonalIconButton(
            icon = Icons.Default.MoreTime,
            contentDescription = stringResource(R.string.player_sheets_sub_delay_card_title),
            onClick = onOpenSubtitleDelay,
            tone = ExpressiveTone.Neutral,
          )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
  val interactionSource = remember { MutableInteractionSource() }
  val isSelected = selected > -1
  val containerColor by animateColorAsState(
    targetValue = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
    } else {
      Color.Transparent
    },
    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
    label = "sub_track_bg",
  )
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.smaller, vertical = 2.dp)
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.98f)
      .clip(FogShapes.CardCompact)
      .background(containerColor)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(
        start = FogSpacing.XSmall,
        end = MaterialTheme.spacing.medium,
        top = FogSpacing.XSmall,
        bottom = FogSpacing.XSmall,
      ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = isSelected,
      onCheckedChange = { _ -> onClick() },
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      )
      if (detail.isNotBlank()) {
        Text(
          detail,
          style = MaterialTheme.typography.labelSmall,
          color = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (onSelectPrimary != null && onSelectSecondary != null) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ExpressiveMorphChip(
          label = stringResource(R.string.power_sub_primary_short),
          selected = selected == 0,
          onClick = onSelectPrimary,
          tone = ExpressiveTone.Primary,
        )
        ExpressiveMorphChip(
          label = stringResource(R.string.power_sub_secondary_short),
          selected = selected == 1,
          onClick = onSelectSecondary,
          tone = ExpressiveTone.Secondary,
        )
      }
    } else if (selected != -1) {
      Spacer(modifier = Modifier.padding(start = FogSpacing.Small))
      Surface(
        shape = FogShapes.Badge,
        color = if (selected == 0) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.secondaryContainer
        },
      ) {
        Text(
          if (selected == 0) {
            stringResource(R.string.power_sub_primary_short)
          } else {
            stringResource(R.string.power_sub_secondary_short)
          },
          color = if (selected == 0) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSecondaryContainer
          },
          modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = 2.dp),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
