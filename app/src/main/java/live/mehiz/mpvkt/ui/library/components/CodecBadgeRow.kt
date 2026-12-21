package live.mehiz.mpvkt.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.utils.media.BadgeCategory
import live.mehiz.mpvkt.utils.media.CodecBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodecBadgeRow(
  badges: List<CodecBadge>,
  modifier: Modifier = Modifier,
  maxBadges: Int = Int.MAX_VALUE,
) {
  if (badges.isEmpty()) return
  val visibleBadges = if (badges.size > maxBadges) badges.take(maxBadges) else badges
  FlowRow(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    visibleBadges.forEach { badge ->
      CodecBadgeChip(badge = badge)
    }
  }
}

@Composable
fun CodecBadgeChip(
  badge: CodecBadge,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDark = colorScheme.surface.luminance() < 0.5f

  val containerColor: Color
  val contentColor: Color
  val border: BorderStroke?

  when (badge.category) {
    BadgeCategory.HDR -> {
      if (isDark) {
        containerColor = FogColors.HdrDarkContainer
        contentColor = FogColors.HdrDarkContent
        border = BorderStroke(FogDimensions.HairlineBorder, FogColors.HdrDarkBorder)
      } else {
        containerColor = FogColors.HdrLightContainer
        contentColor = FogColors.HdrLightContent
        border = BorderStroke(FogDimensions.HairlineBorder, FogColors.HdrLightBorder)
      }
    }

    BadgeCategory.BIT_DEPTH -> {
      containerColor = colorScheme.secondaryContainer
      contentColor = colorScheme.onSecondaryContainer
      border = null
    }

    BadgeCategory.VIDEO -> {
      containerColor = colorScheme.primaryContainer
      contentColor = colorScheme.onPrimaryContainer
      border = null
    }

    BadgeCategory.AUDIO -> {
      containerColor = colorScheme.surfaceContainerHigh
      contentColor = colorScheme.onSurfaceVariant
      border = BorderStroke(FogDimensions.HairlineBorder, colorScheme.outlineVariant)
    }

    BadgeCategory.CONTAINER -> {
      containerColor = colorScheme.surfaceContainerHighest
      contentColor = colorScheme.onSurfaceVariant
      border = null
    }
  }

  Surface(
    modifier = modifier,
    shape = FogShapes.Badge,
    color = containerColor,
    contentColor = contentColor,
    border = border,
  ) {
    Text(
      text = badge.label,
      style = MaterialTheme.typography.labelSmall.tabularNums().copy(
        fontWeight = if (badge.category == BadgeCategory.HDR) FontWeight.Bold else FontWeight.SemiBold,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = 2.dp),
    )
  }
}
