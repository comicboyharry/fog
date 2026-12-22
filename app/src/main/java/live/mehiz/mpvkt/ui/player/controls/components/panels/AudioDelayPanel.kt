package live.mehiz.mpvkt.ui.player.controls.components.panels

import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.computeAdaptiveSideSheetWidth

@Composable
fun AudioDelayPanel(
  delayMs: Int,
  onDelayChange: (Int) -> Unit,
  onApply: () -> Unit,
  onReset: () -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onDismissRequest)
  AdaptiveDelayPanelContainer(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
  ) {
    DelayCard(
      delayMs = delayMs,
      onDelayChange = onDelayChange,
      onApply = onApply,
      onReset = onReset,
      title = { AudioDelayCardTitle(onClose = onDismissRequest) },
      delayType = DelayType.Audio,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
internal fun AdaptiveDelayPanelContainer(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val config = LocalConfiguration.current
  val isPortrait = config.orientation == ORIENTATION_PORTRAIT
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val scrimColor = if (isPortrait) {
    FogColors.PlayerSheetBackdropPortrait
  } else {
    FogColors.PlayerSheetBackdropLandscape
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(scrimColor)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismissRequest,
      ),
    contentAlignment = if (isPortrait) Alignment.BottomCenter else Alignment.CenterEnd,
  ) {
    if (isPortrait) {
      val maxHeight = config.screenHeightDp.dp * FogDimensions.BottomSheetMaxHeightFraction
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = maxHeight)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = FogShapes.SheetTop,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = FogDimensions.CurvedEdgeSafety),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = FogSpacing.Small, bottom = FogSpacing.XSmall),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .width(FogDimensions.DragHandleWidth)
                .height(FogDimensions.DragHandleHeight)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)),
            )
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false),
          ) {
            content()
          }
        }
      }
    } else {
      val sideWidth = computeAdaptiveSideSheetWidth(config.screenWidthDp.dp)
      Surface(
        modifier = Modifier
          .fillMaxHeight()
          .width(sideWidth)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = FogShapes.SideSheetStart,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        tonalElevation = 2.dp,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(end = FogDimensions.CurvedEdgeSafety),
          contentAlignment = Alignment.TopCenter,
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun AudioDelayCardTitle(onClose: () -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(FogDimensions.HudPillHeight),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(R.string.player_sheets_audio_delay_card_title),
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    IconButton(
      onClick = onClose,
      modifier = Modifier.size(FogDimensions.MinTouchTarget),
    ) {
      Icon(
        Icons.Default.Close,
        contentDescription = stringResource(R.string.generic_cancel),
        modifier = Modifier.size(FogDimensions.IconMedium),
      )
    }
  }
}
