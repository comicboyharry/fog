package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold

@Composable
fun CurrentChapter(chapter: Segment, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
  val pillColor = FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
  Box(
    modifier = modifier
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .widthIn(min = FogDimensions.ChapterPillMinWidth, max = FogDimensions.ChapterPillMaxWidth)
      .clip(FogShapes.Pill)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .clip(FogShapes.Pill)
        .background(pillColor)
        .border(BorderStroke(FogDimensions.HairlineBorder, FogColors.PlayerSheenBorder), FogShapes.Pill)
        .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Small),
    ) {
      AnimatedContent(
        targetState = chapter,
        transitionSpec = {
          if (targetState.start > initialState.start) {
            (slideInVertically { height -> height } + fadeIn())
              .togetherWith(slideOutVertically { height -> -height } + fadeOut())
          } else {
            (slideInVertically { height -> -height } + fadeIn())
              .togetherWith(slideOutVertically { height -> height } + fadeOut())
          }.using(
            SizeTransform(clip = false),
          )
        },
        label = "Chapter",
      ) { currentChapter ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
        ) {
          Icon(
            imageVector = Icons.Default.Bookmarks,
            contentDescription = null,
            modifier = Modifier.size(FogDimensions.IconSmall),
            tint = FogColors.PlayerContent,
          )
          Text(
            text = Utils.prettyTime(currentChapter.start.toInt()),
            style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
            maxLines = 1,
            overflow = TextOverflow.Clip,
            color = MaterialTheme.colorScheme.tertiary,
          )
          Text(
            text = Typography.bullet.toString(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            color = FogColors.PlayerContentMuted,
            overflow = TextOverflow.Clip,
          )
          Text(
            text = currentChapter.name,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
            color = FogColors.PlayerContent,
          )
        }
      }
    }
  }
}
