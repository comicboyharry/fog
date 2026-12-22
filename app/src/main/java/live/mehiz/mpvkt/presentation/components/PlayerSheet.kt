package live.mehiz.mpvkt.presentation.components

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.computeAdaptiveSideSheetWidth
import kotlin.math.roundToInt

/**
 * Adaptive non-blocking player sheet:
 * - **Landscape**: right-edge side sheet occupying 34–38% width (`280–400.dp`) with subtle
 *   `0.08f` scrim so live video/HDR preview stays completely unobstructed.
 * - **Portrait**: bottom-docked sheet strictly capped at `38%` screen height with a `4.dp` drag
 *   handle and `0.24f` scrim.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("ModifierNotUsedAtRoot")
fun PlayerSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  tonalElevation: Dp = 2.dp,
  content: @Composable () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current
  val motionScheme = MaterialTheme.motionScheme
  val snapSpring = remember(motionScheme) { motionScheme.defaultSpatialSpec<Float>() }
  val backdropSpec = remember(motionScheme) { motionScheme.defaultEffectsSpec<Float>() }
  val latestOnDismissRequest by rememberUpdatedState(onDismissRequest)
  val config = LocalConfiguration.current
  val isLandscape = config.orientation == ORIENTATION_LANDSCAPE

  val targetScrimAlpha = if (isLandscape) {
    FogAlpha.SheetScrimLandscape
  } else {
    FogAlpha.SheetScrimPortrait
  }
  val containerAlpha = if (isLandscape) 0.88f else 0.94f
  val sideSheetWidth = computeAdaptiveSideSheetWidth(config.screenWidthDp.dp)
  val portraitMaxHeight = config.screenHeightDp.dp * FogDimensions.BottomSheetMaxHeightFraction
  val dragOrientation = if (isLandscape) Orientation.Horizontal else Orientation.Vertical

  var backgroundAlpha by remember { mutableFloatStateOf(0f) }
  val alpha by animateFloatAsState(
    targetValue = backgroundAlpha,
    animationSpec = backdropSpec,
    label = "sheet_backdrop_alpha",
  )

  val decayAnimationSpec = rememberSplineBasedDecay<Float>()
  val anchoredDraggableState = remember(isLandscape, snapSpring) {
    AnchoredDraggableState(
      initialValue = 1,
      snapAnimationSpec = snapSpring,
      decayAnimationSpec = decayAnimationSpec,
      positionalThreshold = { with(density) { 56.dp.toPx() } },
      velocityThreshold = { with(density) { 128.dp.toPx() } },
    )
  }
  val internalOnDismissRequest = {
    if (anchoredDraggableState.currentValue == 0) {
      scope.launch {
        backgroundAlpha = 0f
        anchoredDraggableState.animateTo(1)
      }
    }
  }
  val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

  val sheetModifier = if (isLandscape) {
    Modifier
      .fillMaxHeight()
      .width(sideSheetWidth)
  } else {
    Modifier
      .fillMaxWidth()
      .heightIn(max = portraitMaxHeight)
  }

  val nestedScrollConnection = remember(anchoredDraggableState, isLandscape) {
    if (isLandscape) {
      null
    } else {
      anchoredDraggableState.preUpPostDownNestedScrollConnection()
    }
  }

  Box(
    modifier = Modifier
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = internalOnDismissRequest,
      )
      .fillMaxSize()
      .background(FogColors.PlayerScrimBase.copy(alpha = alpha)),
    contentAlignment = if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter,
  ) {
    Surface(
      modifier = sheetModifier
        .onSizeChanged { size ->
          val dismissExtent = if (isLandscape) {
            size.width.toFloat()
          } else {
            size.height.toFloat()
          }
          if (dismissExtent > 0f) {
            val anchors = DraggableAnchors {
              0 at 0f
              1 at dismissExtent
            }
            anchoredDraggableState.updateAnchors(anchors)
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .then(
          if (nestedScrollConnection != null) {
            Modifier.nestedScroll(nestedScrollConnection)
          } else {
            Modifier
          },
        )
        .then(modifier)
        .offset {
          val raw = anchoredDraggableState.offset
            .takeIf { it.isFinite() }
            ?.roundToInt()
            ?: if (isLandscape) {
              with(density) { sideSheetWidth.roundToPx() }
            } else {
              with(density) { portraitMaxHeight.roundToPx() }
            }
          if (isLandscape) IntOffset(raw, 0) else IntOffset(0, raw)
        }
        .anchoredDraggable(
          state = anchoredDraggableState,
          orientation = dragOrientation,
        ),
      shape = if (isLandscape) FogShapes.SideSheetStart else FogShapes.SheetTop,
      color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = containerAlpha),
      tonalElevation = tonalElevation,
    ) {
      val contentInsetsModifier = if (isLandscape) {
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
          .padding(end = FogDimensions.CurvedEdgeSafety)
      } else {
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
      }

      Box(modifier = contentInsetsModifier) {
        BackHandler(
          enabled = anchoredDraggableState.targetValue == 0,
          onBack = internalOnDismissRequest,
        )
        if (isLandscape) {
          content()
        } else {
          Column(modifier = Modifier.fillMaxWidth()) {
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
      }
    }

    LaunchedEffect(isLandscape, targetScrimAlpha) {
      backgroundAlpha = targetScrimAlpha
    }

    LaunchedEffect(anchoredDraggableState) {
      snapshotFlow { anchoredDraggableState.anchors.size > 0 }
        .filter { it }
        .first()
      scope.launch { anchoredDraggableState.animateTo(0) }
      snapshotFlow { anchoredDraggableState.currentValue }
        .drop(1)
        .filter { it == 1 }
        .collectLatest { latestOnDismissRequest() }
    }
  }
}

private fun <T> AnchoredDraggableState<T>.preUpPostDownNestedScrollConnection() = object : NestedScrollConnection {
  override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
    val delta = available.toFloat()
    return if (delta < 0 && source == NestedScrollSource.UserInput) {
      dispatchRawDelta(delta).toOffset()
    } else {
      Offset.Zero
    }
  }

  override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
    if (source == NestedScrollSource.UserInput) {
      dispatchRawDelta(available.toFloat()).toOffset()
    } else {
      Offset.Zero
    }

  override suspend fun onPreFling(available: Velocity): Velocity {
    val toFling = available.toFloat()
    return if (toFling < 0 && offset > anchors.minPosition()) {
      settle(toFling)
      available
    } else {
      Velocity.Zero
    }
  }

  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
    val toFling = available.toFloat()
    return if (toFling > 0) {
      settle(toFling)
      available
    } else {
      Velocity.Zero
    }
  }

  private fun Float.toOffset(): Offset = Offset(0f, this)

  @JvmName("velocityToFloat")
  private fun Velocity.toFloat() = y

  private fun Offset.toFloat(): Float = y
}
