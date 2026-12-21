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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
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
import kotlinx.coroutines.launch
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import kotlin.math.roundToInt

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
  val maxWidth = if (config.orientation == ORIENTATION_LANDSCAPE) {
    FogDimensions.SheetMaxWidthLandscape
  } else {
    FogDimensions.SheetMaxWidthPortrait
  }
  val maxHeight = config.screenHeightDp.dp * 0.92f

  var backgroundAlpha by remember { mutableFloatStateOf(0f) }
  val alpha by animateFloatAsState(
    targetValue = backgroundAlpha,
    animationSpec = backdropSpec,
    label = "sheet_backdrop_alpha",
  )

  val decayAnimationSpec = rememberSplineBasedDecay<Float>()
  val anchoredDraggableState = remember(snapSpring) {
    AnchoredDraggableState(
      initialValue = 1,
      snapAnimationSpec = snapSpring,
      decayAnimationSpec = decayAnimationSpec,
      positionalThreshold = { with(density) { 56.dp.toPx() } },
      velocityThreshold = { with(density) { 125.dp.toPx() } },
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

  Box(
    modifier = Modifier
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = internalOnDismissRequest,
      )
      .fillMaxSize()
      .background(FogColors.PlayerScrimBase.copy(alpha = alpha))
      .onSizeChanged {
        val anchors = DraggableAnchors {
          0 at 0f
          1 at it.height.toFloat()
        }
        anchoredDraggableState.updateAnchors(anchors)
      },
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      modifier = Modifier
        .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .sizeIn(maxWidth = maxWidth, maxHeight = maxHeight)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .nestedScroll(
          remember(anchoredDraggableState) {
            anchoredDraggableState.preUpPostDownNestedScrollConnection()
          },
        )
        .then(modifier)
        .offset {
          IntOffset(
            0,
            anchoredDraggableState.offset
              .takeIf { it.isFinite() }
              ?.roundToInt()
              ?: 0,
          )
        }
        .anchoredDraggable(
          state = anchoredDraggableState,
          orientation = Orientation.Vertical,
        ),
      shape = FogShapes.SheetTop,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      tonalElevation = tonalElevation,
      content = {
        Box(modifier = Modifier.navigationBarsPadding()) {
          BackHandler(
            enabled = anchoredDraggableState.targetValue == 0,
            onBack = internalOnDismissRequest,
          )
          content()
        }
      },
    )

    LaunchedEffect(true) {
      backgroundAlpha = FogAlpha.SheetBackdrop
    }

    LaunchedEffect(anchoredDraggableState) {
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
