package live.mehiz.mpvkt.ui.player.controls.components.panels.components

import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogRadii
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.computeAdaptiveSideSheetWidth
import live.mehiz.mpvkt.ui.theme.tabularSemiBold

/**
 * Adaptive non-blocking multi-card panel (used by HDR Calibration, Video Settings, Subtitle
 * Settings):
 * - **Landscape**: right-edge side sheet occupying 34–38% width (`280–400.dp`) with compact
 *   single-line header (`48.dp`) and vertically scrollable card stack.
 * - **Portrait**: bottom-docked sheet capped at `38%` height with compact single-line header
 *   featuring `1 · 2 · 3` step pills above the scrollable active card so live video stays visible.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MultiCardPanel(
  onDismissRequest: () -> Unit,
  @StringRes titleRes: Int,
  cardCount: Int,
  modifier: Modifier = Modifier,
  cards: @Composable (Int, Modifier) -> Unit,
) {
  BackHandler(onBack = onDismissRequest)
  val config = LocalConfiguration.current
  val isPortrait = config.orientation == ORIENTATION_PORTRAIT
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
  val currentCards by rememberUpdatedState(cards)
  val scrimColor = if (isPortrait) {
    FogColors.PlayerSheetBackdropPortrait
  } else {
    FogColors.PlayerSheetBackdropLandscape
  }

  var activeCardIndex by rememberSaveable(cardCount) { mutableIntStateOf(0) }
  val safeCardIndex = activeCardIndex.coerceIn(0, (cardCount - 1).coerceAtLeast(0))
  val saveableStateHolder = rememberSaveableStateHolder()
  val cardMovables = remember(cardCount, saveableStateHolder) {
    List(cardCount) { index ->
      movableContentOf { cardModifier: Modifier ->
        saveableStateHolder.SaveableStateProvider(key = "panel_card_$index") {
          currentCards(index, cardModifier)
        }
      }
    }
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
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = FogDimensions.CurvedEdgeSafety),
        ) {
          // Slim drag handle indicator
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

          // Compact single-line header with step pills (1 · 2 · 3)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(FogDimensions.HudPillHeight)
              .padding(start = FogSpacing.Medium, end = FogSpacing.XSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
          ) {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (cardCount > 1) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                repeat(cardCount) { index ->
                  val selected = index == safeCardIndex
                  val stepInteraction = remember { MutableInteractionSource() }
                  val targetContainer = if (selected) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.secondaryContainer
                  }
                  val targetContent = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  }
                  val stepBg by animateColorAsState(
                    targetValue = targetContainer,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "panel_step_bg",
                  )
                  val stepFg by animateColorAsState(
                    targetValue = targetContent,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "panel_step_fg",
                  )
                  val stepWidth by animateDpAsState(
                    targetValue = if (selected) 40.dp else FogSpacing.XXLarge,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "panel_step_w",
                  )
                  val stepShape = if (selected) {
                    CircleShape
                  } else {
                    fogConnectedSegmentShape(index = index, count = cardCount, outerRadius = FogRadii.Pill)
                  }
                  Box(
                    modifier = Modifier
                      .size(width = stepWidth, height = FogDimensions.MinTouchTarget)
                      .fogExpressivePressScale(stepInteraction, pressedScale = 0.92f)
                      .clickable(
                        interactionSource = stepInteraction,
                        indication = null,
                        onClick = { activeCardIndex = index },
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier = Modifier
                        .size(width = stepWidth, height = FogSpacing.XXLarge)
                        .clip(stepShape)
                        .background(stepBg),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = (index + 1).toString(),
                        color = stepFg,
                        style = MaterialTheme.typography.labelMedium.tabularSemiBold(),
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
            ExpressiveTonalIconButton(
              icon = Icons.Default.Close,
              contentDescription = stringResource(R.string.generic_cancel),
              onClick = onDismissRequest,
              tone = ExpressiveTone.Neutral,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState())
              .padding(vertical = FogSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
          ) {
            if (cardCount > 0) {
              cardMovables[safeCardIndex](Modifier.fillMaxWidth())
            }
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
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(end = FogDimensions.CurvedEdgeSafety),
        ) {
          // Compact single-line landscape header (48.dp)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(FogDimensions.HudPillHeight)
              .padding(start = FogSpacing.Large, end = FogSpacing.XSmall),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            ExpressiveTonalIconButton(
              icon = Icons.Default.Close,
              contentDescription = stringResource(R.string.generic_cancel),
              onClick = onDismissRequest,
              tone = ExpressiveTone.Neutral,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
          ) {
            repeat(cardCount) { index ->
              cardMovables[index](Modifier.fillMaxWidth())
            }
          }
        }
      }
    }
  }
}
