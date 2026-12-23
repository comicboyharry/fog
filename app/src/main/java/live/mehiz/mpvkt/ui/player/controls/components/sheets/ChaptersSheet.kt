package live.mehiz.mpvkt.ui.player.controls.components.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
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
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.PlayerSheet
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold

@Composable
fun ChaptersSheet(
  chapters: ImmutableList<Segment>,
  currentChapter: Segment,
  onClick: (Segment) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  PlayerSheet(onDismissRequest) {
    LazyColumn(
      modifier = modifier.padding(vertical = MaterialTheme.spacing.medium),
    ) {
      itemsIndexed(
        items = chapters,
        key = { index, chapter -> "${index}_${chapter.start}" },
        contentType = { _, _ -> "chapter_row" },
      ) { index, chapter ->
        ChapterTrack(
          chapter = chapter,
          index = index,
          selected = currentChapter == chapter,
          onClick = { onClick(chapter) },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChapterTrack(chapter: Segment, index: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val interactionSource = remember { MutableInteractionSource() }
  val containerColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.64f)
    } else {
      Color.Transparent
    },
    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
    label = "chapter_track_bg",
  )
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.smaller, vertical = FogSpacing.Micro)
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.98f)
      .clip(FogShapes.CardCompact)
      .background(containerColor)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(vertical = FogSpacing.Small, horizontal = MaterialTheme.spacing.medium),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Text(
      stringResource(R.string.player_sheets_track_title_wo_lang, index + 1, chapter.name),
      color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      maxLines = 2,
      modifier = Modifier.weight(1f),
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      Utils.prettyTime(chapter.start.toInt()),
      style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
      color = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      modifier = Modifier
        .clip(FogShapes.Pill)
        .background(
          if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
        )
        .padding(horizontal = FogSpacing.Small, vertical = FogSpacing.XSmall),
    )
  }
}
