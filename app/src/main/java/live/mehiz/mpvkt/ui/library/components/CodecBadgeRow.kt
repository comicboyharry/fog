package live.mehiz.mpvkt.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import live.mehiz.mpvkt.utils.media.BadgeCategory
import live.mehiz.mpvkt.utils.media.CodecBadge

private val HdrDarkContainer = Color(0xFF3A2A08)
private val HdrDarkContent = Color(0xFFFFD56B)
private val HdrDarkBorder = Color(0xFF7A5A12)

private val HdrLightContainer = Color(0xFFFFF0C2)
private val HdrLightContent = Color(0xFF6B4700)
private val HdrLightBorder = Color(0xFFE0B44C)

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
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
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
        containerColor = HdrDarkContainer
        contentColor = HdrDarkContent
        border = BorderStroke(0.75.dp, HdrDarkBorder)
      } else {
        containerColor = HdrLightContainer
        contentColor = HdrLightContent
        border = BorderStroke(0.75.dp, HdrLightBorder)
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
      border = BorderStroke(0.75.dp, colorScheme.outlineVariant)
    }

    BadgeCategory.CONTAINER -> {
      containerColor = colorScheme.surfaceContainerHighest
      contentColor = colorScheme.onSurfaceVariant
      border = null
    }
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(6.dp),
    color = containerColor,
    contentColor = contentColor,
    border = border,
  ) {
    Text(
      text = badge.label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.5.sp,
        fontWeight = if (badge.category == BadgeCategory.HDR) FontWeight.Bold else FontWeight.SemiBold,
        letterSpacing = 0.3.sp,
      ),
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}
