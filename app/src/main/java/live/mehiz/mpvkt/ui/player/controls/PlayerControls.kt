package live.mehiz.mpvkt.ui.player.controls

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.preferences.preference.minusAssign
import live.mehiz.mpvkt.preferences.preference.plusAssign
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.ui.custombuttons.getButtons
import live.mehiz.mpvkt.ui.player.Panels
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.player.PlayerUpdates
import live.mehiz.mpvkt.ui.player.PlayerViewModel
import live.mehiz.mpvkt.ui.player.Sheets
import live.mehiz.mpvkt.ui.player.VideoAspect
import live.mehiz.mpvkt.ui.player.controls.components.BrightnessSlider
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveChip
import live.mehiz.mpvkt.ui.player.controls.components.ExpressiveFloatingToolbar
import live.mehiz.mpvkt.ui.player.controls.components.MultipleSpeedPlayerUpdate
import live.mehiz.mpvkt.ui.player.controls.components.PlayerUpdate
import live.mehiz.mpvkt.ui.player.controls.components.SeekbarWithTimers
import live.mehiz.mpvkt.ui.player.controls.components.TextPlayerUpdate
import live.mehiz.mpvkt.ui.player.controls.components.ThumbnailPreview
import live.mehiz.mpvkt.ui.player.controls.components.VolumeSlider
import live.mehiz.mpvkt.ui.player.controls.components.ZoomPlayerUpdate
import live.mehiz.mpvkt.ui.player.controls.components.panels.SubColorType
import live.mehiz.mpvkt.ui.player.controls.components.sheets.AudioTracksSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.ChaptersSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.DecodersSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.MoreSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.PlaybackSpeedSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.SubtitlesSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.toFixed
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.expressiveCenterVignette
import live.mehiz.mpvkt.ui.theme.expressiveProgressiveScrim
import live.mehiz.mpvkt.ui.theme.playerRippleConfiguration
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Suppress("CompositionLocalAllowlist")
val LocalPlayerButtonsClickEvent = staticCompositionLocalOf { {} }

object PlayerControlsDefaults {
  /** Sentinel default so callers omitting `onEnterPip` use built-in PiP entry automatically. */
  val EnterPipFallback: () -> Unit = {}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("CyclomaticComplexMethod", "ViewModelForwarding")
fun PlayerControls(
  viewModel: PlayerViewModel,
  onBackPress: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenHdrCalibration: () -> Unit = {},
  onOpenMediaInfo: () -> Unit = {},
  onFrameStep: () -> Unit = {},
  onFrameBackStep: () -> Unit = {},
  onToggleAbLoop: () -> Unit = {},
  isHdrPassthroughActive: Boolean = false,
  abLoopLabel: String? = null,
  onEnterPip: () -> Unit = PlayerControlsDefaults.EnterPipFallback,
) {
  val spacing = MaterialTheme.spacing
  val playerPreferences = App.graph.playerPreferences
  val appearancePreferences = App.graph.appearancePreferences
  val haptics = LocalHapticFeedback.current
  val motionScheme = MaterialTheme.motionScheme

  val playerManager = viewModel.playerManager
  val playback = playerManager.playback
  val interactionSource = remember { MutableInteractionSource() }
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekBarShown by viewModel.seekBarShown.collectAsState()
  val paused by playback.paused.collectAsState()
  val expressiveBlur by appearancePreferences.expressiveBlur.collectAsState()
  val reduceMotion by playerPreferences.reduceMotion.collectAsState()
  val playerTimeToDisappear by playerPreferences.playerTimeToDisappear.collectAsState()

  var isSeekbarDragging by remember { mutableStateOf(false) }
  var isGestureSeeking by remember { mutableStateOf(false) }
  var isCenterOverlayActive by remember { mutableStateOf(false) }
  val seekbarDragPositionState = remember { mutableStateOf<Float?>(null) }
  val zoomPillState = remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
  val heldDynamicSpeedState = remember { mutableStateOf<Float?>(null) }
  var resetControls by remember { mutableStateOf(true) }

  val isActivelySeeking = isSeekbarDragging || isGestureSeeking
  val showCenterTransport = controlsShown && !areControlsLocked && !isActivelySeeking && !isCenterOverlayActive
  val lockedBackHint = stringResource(R.string.player_controls_locked_back_hint)
  val lockedToast = stringResource(R.string.player_controls_locked_toast)
  val unlockedToast = stringResource(R.string.player_controls_unlocked_toast)

  // Block back navigation while locked and display an unlock hint instead
  BackHandler(enabled = areControlsLocked) {
    viewModel.showControls()
    viewModel.playerUpdate.update { PlayerUpdates.ShowText(lockedBackHint) }
  }

  val onOpenSheet: (Sheets) -> Unit = remember(viewModel) {
    { sheet ->
      viewModel.sheetShown.update { sheet }
      if (sheet == Sheets.None) {
        viewModel.showControls()
      } else {
        viewModel.hideControls()
        viewModel.panelShown.update { Panels.None }
      }
    }
  }
  val onOpenPanel: (Panels) -> Unit = remember(viewModel) {
    { panel ->
      viewModel.panelShown.update { panel }
      if (panel == Panels.None) {
        viewModel.showControls()
      } else {
        viewModel.hideControls()
        viewModel.sheetShown.update { Sheets.None }
      }
    }
  }
  val onLockWithFeedback: () -> Unit = remember(viewModel, haptics, lockedToast) {
    {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      viewModel.lockControls()
      viewModel.playerUpdate.update { PlayerUpdates.ShowText(lockedToast) }
    }
  }
  val onUnlockWithFeedback: () -> Unit = remember(viewModel, haptics, unlockedToast) {
    {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      viewModel.unlockControls()
      viewModel.playerUpdate.update { PlayerUpdates.ShowText(unlockedToast) }
    }
  }

  LaunchedEffect(
    controlsShown,
    paused,
    isActivelySeeking,
    resetControls,
    playerTimeToDisappear,
  ) {
    if (controlsShown && !paused && !isActivelySeeking) {
      delay(playerTimeToDisappear.toLong().milliseconds)
      viewModel.hideControls()
    }
  }

  val spatialEnterSpec = if (!reduceMotion) {
    motionScheme.defaultSpatialSpec<IntOffset>()
  } else {
    playerControlsEnterAnimationSpec()
  }
  val spatialExitSpec = if (!reduceMotion) {
    motionScheme.fastSpatialSpec<IntOffset>()
  } else {
    playerControlsExitAnimationSpec()
  }
  val fadeEnterSpec = if (!reduceMotion) {
    motionScheme.defaultEffectsSpec<Float>()
  } else {
    playerControlsEnterAnimationSpec()
  }
  val fadeExitSpec = if (!reduceMotion) {
    motionScheme.fastEffectsSpec<Float>()
  } else {
    playerControlsExitAnimationSpec()
  }

  val scrimAlphaState = animateFloatAsState(
    targetValue = if (controlsShown && !areControlsLocked) 1f else 0f,
    animationSpec = if (controlsShown && !areControlsLocked) fadeEnterSpec else fadeExitSpec,
    label = "controls_progressive_scrim_alpha",
  )
  val centerVignetteAlphaState = animateFloatAsState(
    targetValue = if (showCenterTransport) 1f else 0f,
    animationSpec = if (showCenterTransport) fadeEnterSpec else fadeExitSpec,
    label = "controls_center_vignette_alpha",
  )

  val activity = LocalActivity.current as? PlayerActivity
  val isPipSupported = activity?.isPipSupported == true
  val handlePipClick: () -> Unit = {
    if (onEnterPip !== PlayerControlsDefaults.EnterPipFallback) {
      onEnterPip()
    } else if (activity != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        activity.enterPictureInPictureMode(activity.createPipParams())
      } else {
        @Suppress("DEPRECATION")
        activity.enterPictureInPictureMode()
      }
    }
  }

  val safeEdgeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompactWidth = maxWidth < 560.dp
    val showChapterPill = maxWidth >= 760.dp

    GestureHandler(
      viewModel = viewModel,
      interactionSource = interactionSource,
      onZoomUpdate = { percent, isReset -> zoomPillState.value = percent to isReset },
      onHeldSpeedChange = { speed -> heldDynamicSpeedState.value = speed },
    )

    // Dedicated scrim layers (never wrapping crisp text or icons; disables live blur during active drag)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogDimensions.PlayerTopScrimHeight)
        .align(Alignment.TopCenter)
        .graphicsLayer { alpha = scrimAlphaState.value }
        .expressiveProgressiveScrim(
          enabled = expressiveBlur,
          isHdrPassthrough = isHdrPassthroughActive,
          fromTop = true,
          tintColor = FogColors.PlayerScrimBase,
          isActivelyDragging = isActivelySeeking,
        ),
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogDimensions.PlayerBottomScrimHeight)
        .align(Alignment.BottomCenter)
        .graphicsLayer { alpha = scrimAlphaState.value }
        .expressiveProgressiveScrim(
          enabled = expressiveBlur,
          isHdrPassthrough = isHdrPassthroughActive,
          fromTop = false,
          tintColor = FogColors.PlayerScrimBase,
          isActivelyDragging = isActivelySeeking,
        ),
    )
    // Gentle center radial vignette only when floating center transport is shown
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { alpha = centerVignetteAlphaState.value }
        .expressiveCenterVignette(),
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      DoubleTapOvalsHost(
        viewModel = viewModel,
        interactionSource = interactionSource,
      )
    }

    CompositionLocalProvider(
      LocalRippleConfiguration provides playerRippleConfiguration,
      LocalPlayerButtonsClickEvent provides { resetControls = !resetControls },
      LocalContentColor provides FogColors.PlayerContent,
    ) {
      ConstraintLayout(
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(safeEdgeInsets)
          .padding(horizontal = spacing.medium + FogDimensions.CurvedEdgeSafety),
      ) {
        val topBar = createRef()
        val (volumeSlider, brightnessSlider) = createRefs()
        val unlockControlsButton = createRef()
        val centerTransport = createRef()
        val bottomControls = createRef()
        val centerOverlay = createRef()
        val thumbnailPreview = createRef()
        val seekbar = createRef()
        val playerUpdates = createRef()

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          BrightnessSliderHost(
            viewModel = viewModel,
            reduceMotion = reduceMotion,
            spatialEnterSpec = spatialEnterSpec,
            spatialExitSpec = spatialExitSpec,
            fadeEnterSpec = fadeEnterSpec,
            fadeExitSpec = fadeExitSpec,
            modifier = Modifier.constrainAs(brightnessSlider) {
              start.linkTo(parent.start)
              end.linkTo(parent.end)
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
              width = Dimension.fillToConstraints
            },
          )

          VolumeSliderHost(
            viewModel = viewModel,
            reduceMotion = reduceMotion,
            spatialEnterSpec = spatialEnterSpec,
            spatialExitSpec = spatialExitSpec,
            fadeEnterSpec = fadeEnterSpec,
            fadeExitSpec = fadeExitSpec,
            modifier = Modifier.constrainAs(volumeSlider) {
              start.linkTo(parent.start)
              end.linkTo(parent.end)
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
              width = Dimension.fillToConstraints
            },
          )
        }

        PlayerUpdatePillHost(
          viewModel = viewModel,
          zoomPillState = zoomPillState,
          onClearZoomPill = { zoomPillState.value = null },
          heldDynamicSpeedState = heldDynamicSpeedState,
          fadeEnterSpec = fadeEnterSpec,
          fadeExitSpec = fadeExitSpec,
          modifier = Modifier.constrainAs(playerUpdates) {
            linkTo(parent.start, parent.end)
            linkTo(parent.top, parent.bottom, bias = 0.18f)
          },
        )

        // Floating unlock pill chip shown when controls are locked
        AnimatedVisibility(
          visible = controlsShown && areControlsLocked,
          enter = if (!reduceMotion) {
            slideInVertically(spatialEnterSpec) { -it } + fadeIn(fadeEnterSpec)
          } else {
            fadeIn(fadeEnterSpec)
          },
          exit = if (!reduceMotion) {
            slideOutVertically(spatialExitSpec) { -it } + fadeOut(fadeExitSpec)
          } else {
            fadeOut(fadeExitSpec)
          },
          modifier = Modifier.constrainAs(unlockControlsButton) {
            top.linkTo(parent.top, spacing.medium)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
          },
        ) {
          ExpressiveChip(
            label = stringResource(R.string.player_controls_unlock),
            icon = Icons.Rounded.Lock,
            selected = true,
            onClick = onUnlockWithFeedback,
          )
        }

        CenterOverlayHost(
          viewModel = viewModel,
          fadeEnterSpec = fadeEnterSpec,
          fadeExitSpec = fadeExitSpec,
          onGestureSeekActiveChange = { isGestureSeeking = it },
          onOverlayActiveChange = { isCenterOverlayActive = it },
          modifier = Modifier
            .zIndex(4f)
            .constrainAs(centerOverlay) {
              end.linkTo(parent.absoluteRight)
              start.linkTo(parent.absoluteLeft)
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
            },
        )

        // Zone 2: Open floating center transport (separate from bottom utility dock; spatial LTR)
        AnimatedVisibility(
          visible = showCenterTransport,
          enter = if (!reduceMotion) {
            fadeIn(fadeEnterSpec) + scaleIn(
              initialScale = 0.92f,
              animationSpec = motionScheme.fastSpatialSpec(),
            )
          } else {
            fadeIn(fadeEnterSpec)
          },
          exit = if (!reduceMotion) {
            fadeOut(fadeExitSpec) + scaleOut(
              targetScale = 0.92f,
              animationSpec = motionScheme.fastSpatialSpec(),
            )
          } else {
            fadeOut(fadeExitSpec)
          },
          modifier = Modifier.constrainAs(centerTransport) {
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            top.linkTo(parent.top)
            bottom.linkTo(parent.bottom)
          },
        ) {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            CenterTransportHost(
              viewModel = viewModel,
              paused = paused,
              compact = isCompactWidth,
              onFrameBackStepClick = onFrameBackStep,
              onFrameStepClick = onFrameStep,
            )
          }
        }

        // Top bar (zero duplication: Back/Title/HDR micro-badge | Decoder/Chapters?/PiP?/More)
        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked,
          enter = if (!reduceMotion) {
            slideInVertically(spatialEnterSpec) { -it } + fadeIn(fadeEnterSpec)
          } else {
            fadeIn(fadeEnterSpec)
          },
          exit = if (!reduceMotion) {
            slideOutVertically(spatialExitSpec) { -it } + fadeOut(fadeExitSpec)
          } else {
            fadeOut(fadeExitSpec)
          },
          modifier = Modifier.constrainAs(topBar) {
            top.linkTo(parent.top, spacing.medium)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            width = Dimension.fillToConstraints
          },
        ) {
          TopBarHost(
            viewModel = viewModel,
            compact = isCompactWidth,
            isHdrPassthroughActive = isHdrPassthroughActive,
            isPipAvailable = isPipSupported,
            onBackClick = onBackPress,
            onHdrBadgeClick = onOpenHdrCalibration,
            onPipClick = handlePipClick,
            onOpenSheet = onOpenSheet,
          )
        }

        // Zone 3: Slim bottom utility dock anchored strictly 8dp above seekbar (full usable width)
        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isActivelySeeking,
          enter = if (!reduceMotion) {
            slideInVertically(spatialEnterSpec) { it / 2 } + fadeIn(fadeEnterSpec)
          } else {
            fadeIn(fadeEnterSpec)
          },
          exit = if (!reduceMotion) {
            slideOutVertically(spatialExitSpec) { it / 2 } + fadeOut(fadeExitSpec)
          } else {
            fadeOut(fadeExitSpec)
          },
          modifier = Modifier.constrainAs(bottomControls) {
            bottom.linkTo(seekbar.top, spacing.smaller)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            width = Dimension.fillToConstraints
          },
        ) {
          BottomControlsHost(
            viewModel = viewModel,
            compact = isCompactWidth,
            showChapterPill = showChapterPill,
            isHdrPassthroughActive = isHdrPassthroughActive,
            abLoopLabel = abLoopLabel,
            onToggleAbLoop = onToggleAbLoop,
            onOpenHdrCalibration = onOpenHdrCalibration,
            onOpenMediaInfo = onOpenMediaInfo,
            onLockControls = onLockWithFeedback,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
          )
        }

        // Floating thumbnail preview + scrub chip overlay (ZERO layout space reserved when idle; spatial LTR)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          ThumbnailPreviewHost(
            viewModel = viewModel,
            visible = isActivelySeeking,
            seekbarDragPositionState = seekbarDragPositionState,
            fadeEnterSpec = fadeEnterSpec,
            fadeExitSpec = fadeExitSpec,
            modifier = Modifier
              .zIndex(3f)
              .constrainAs(thumbnailPreview) {
                bottom.linkTo(seekbar.top, FogSpacing.Small)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                width = Dimension.fillToConstraints
              },
          )
        }

        // Zone 4: Strictly 48dp seekbar row pinned to the bottom edge (spatial LTR)
        AnimatedVisibility(
          visible = (controlsShown || seekBarShown) && !areControlsLocked,
          enter = if (!reduceMotion) {
            slideInVertically(spatialEnterSpec) { it } + fadeIn(fadeEnterSpec)
          } else {
            fadeIn(fadeEnterSpec)
          },
          exit = if (!reduceMotion) {
            slideOutVertically(spatialExitSpec) { it } + fadeOut(fadeExitSpec)
          } else {
            fadeOut(fadeExitSpec)
          },
          modifier = Modifier
            .zIndex(2f)
            .constrainAs(seekbar) {
              bottom.linkTo(parent.bottom, spacing.smaller)
              start.linkTo(parent.start)
              end.linkTo(parent.end)
              width = Dimension.fillToConstraints
            },
        ) {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            SeekbarOverlayHost(
              viewModel = viewModel,
              isPlaying = !paused,
              onDragStateChange = { isSeekbarDragging = it },
              onDragPositionChange = { seekbarDragPositionState.value = it },
            )
          }
        }
      }
      PlayerSheetsHost(
        viewModel = viewModel,
        onOpenSheet = onOpenSheet,
        onOpenPanel = onOpenPanel,
        onOpenMediaInfo = onOpenMediaInfo,
        onEnterPip = handlePipClick,
      )
      PlayerPanelsHost(viewModel, onOpenPanel)
    }
  }
}

@Composable
private fun DoubleTapOvalsHost(
  viewModel: PlayerViewModel,
  interactionSource: MutableInteractionSource,
) {
  val playerPreferences = App.graph.playerPreferences
  val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val seekText by viewModel.seekText.collectAsState()
  val showDoubleTapOvals by playerPreferences.showDoubleTapOvals.collectAsState()
  val showSeekIcon by playerPreferences.showSeekIcon.collectAsState()
  val showSeekTime by playerPreferences.showSeekTimeWhileSeeking.collectAsState()

  DoubleTapToSeekOvals(
    amount = doubleTapSeekAmount,
    text = seekText,
    showOvals = showDoubleTapOvals,
    showSeekIcon = showSeekIcon,
    showSeekTime = showSeekTime,
    interactionSource = interactionSource,
  )
}

@Composable
private fun BrightnessSliderHost(
  viewModel: PlayerViewModel,
  reduceMotion: Boolean,
  spatialEnterSpec: FiniteAnimationSpec<IntOffset>,
  spatialExitSpec: FiniteAnimationSpec<IntOffset>,
  fadeEnterSpec: FiniteAnimationSpec<Float>,
  fadeExitSpec: FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
  val brightness by viewModel.currentBrightness.collectAsState()
  val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()

  LaunchedEffect(brightness, isBrightnessSliderShown) {
    if (!isBrightnessSliderShown) return@LaunchedEffect
    delay(2000)
    viewModel.isBrightnessSliderShown.update { false }
  }

  Box(
    modifier = modifier,
    contentAlignment = if (swapVolumeAndBrightness) Alignment.CenterStart else Alignment.CenterEnd,
  ) {
    AnimatedVisibility(
      visible = isBrightnessSliderShown,
      enter = if (!reduceMotion) {
        slideInHorizontally(spatialEnterSpec) {
          if (swapVolumeAndBrightness) -it else it
        } + fadeIn(fadeEnterSpec)
      } else {
        fadeIn(fadeEnterSpec)
      },
      exit = if (!reduceMotion) {
        slideOutHorizontally(spatialExitSpec) {
          if (swapVolumeAndBrightness) -it else it
        } + fadeOut(fadeExitSpec)
      } else {
        fadeOut(fadeExitSpec)
      },
      modifier = Modifier.padding(horizontal = FogSpacing.Small),
    ) {
      BrightnessSlider(brightness, 0f..1f)
    }
  }
}

@Composable
private fun VolumeSliderHost(
  viewModel: PlayerViewModel,
  reduceMotion: Boolean,
  spatialEnterSpec: FiniteAnimationSpec<IntOffset>,
  spatialExitSpec: FiniteAnimationSpec<IntOffset>,
  fadeEnterSpec: FiniteAnimationSpec<Float>,
  fadeExitSpec: FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val audioPreferences = App.graph.audioPreferences
  val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
  val volume by viewModel.currentVolume.collectAsState()
  val mpvVolume by viewModel.playerManager.audio.mpvVolume.collectAsState()
  val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()

  LaunchedEffect(volume, mpvVolume, isVolumeSliderShown) {
    if (!isVolumeSliderShown) return@LaunchedEffect
    delay(2000)
    viewModel.isVolumeSliderShown.update { false }
  }

  Box(
    modifier = modifier,
    contentAlignment = if (swapVolumeAndBrightness) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    AnimatedVisibility(
      visible = isVolumeSliderShown,
      enter = if (!reduceMotion) {
        slideInHorizontally(spatialEnterSpec) {
          if (swapVolumeAndBrightness) it else -it
        } + fadeIn(fadeEnterSpec)
      } else {
        fadeIn(fadeEnterSpec)
      },
      exit = if (!reduceMotion) {
        slideOutHorizontally(spatialExitSpec) {
          if (swapVolumeAndBrightness) it else -it
        } + fadeOut(fadeExitSpec)
      } else {
        fadeOut(fadeExitSpec)
      },
      modifier = Modifier.padding(horizontal = FogSpacing.Small),
    ) {
      val boostCap by audioPreferences.volumeBoostCap.collectAsState()
      val displayVolumeAsPercentage by playerPreferences.displayVolumeAsPercentage.collectAsState()
      VolumeSlider(
        volume = volume,
        mpvVolume = mpvVolume,
        range = 0..viewModel.maxVolume,
        boostRange = if (boostCap > 0) 0..boostCap else null,
        displayAsPercentage = displayVolumeAsPercentage,
      )
    }
  }
}

@Composable
private fun PlayerUpdatePillHost(
  viewModel: PlayerViewModel,
  zoomPillState: State<Pair<Int, Boolean>?>,
  onClearZoomPill: () -> Unit,
  heldDynamicSpeedState: State<Float?>,
  fadeEnterSpec: FiniteAnimationSpec<Float>,
  fadeExitSpec: FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()
  val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
  val aspectRatio by viewModel.playerManager.video.aspect.collectAsState()
  val activeZoom = zoomPillState.value
  val activeSpeed = heldDynamicSpeedState.value

  LaunchedEffect(activeZoom) {
    if (activeZoom != null) {
      delay(1200)
      onClearZoomPill()
    }
  }

  LaunchedEffect(currentPlayerUpdate, aspectRatio) {
    if (currentPlayerUpdate is PlayerUpdates.MultipleSpeed || currentPlayerUpdate is PlayerUpdates.None) {
      return@LaunchedEffect
    }
    delay(2000)
    viewModel.playerUpdate.update { PlayerUpdates.None }
  }

  AnimatedVisibility(
    visible = activeZoom != null || activeSpeed != null || currentPlayerUpdate !is PlayerUpdates.None,
    enter = fadeIn(fadeEnterSpec),
    exit = fadeOut(fadeExitSpec),
    modifier = modifier,
  ) {
    when {
      activeZoom != null -> ZoomPlayerUpdate(
        zoomPercent = activeZoom.first,
        isReset = activeZoom.second,
      )
      activeSpeed != null -> MultipleSpeedPlayerUpdate(
        currentSpeed = activeSpeed,
        showHint = true,
      )
      currentPlayerUpdate is PlayerUpdates.MultipleSpeed -> MultipleSpeedPlayerUpdate(
        currentSpeed = holdForMultipleSpeed,
        showHint = true,
      )
      currentPlayerUpdate is PlayerUpdates.AspectRatio -> TextPlayerUpdate(
        stringResource(aspectRatio.titleRes),
      )
      currentPlayerUpdate is PlayerUpdates.ShowText -> TextPlayerUpdate(
        (currentPlayerUpdate as PlayerUpdates.ShowText).value,
      )
      else -> {}
    }
  }
}

@Composable
private fun CenterOverlayHost(
  viewModel: PlayerViewModel,
  fadeEnterSpec: FiniteAnimationSpec<Float>,
  fadeExitSpec: FiniteAnimationSpec<Float>,
  onGestureSeekActiveChange: (Boolean) -> Unit,
  onOverlayActiveChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
  val pausedForCache by viewModel.playerManager.playback.pausedForCache.collectAsState()
  val duration by viewModel.playerManager.playback.duration.collectAsState()
  val showLoadingCircle by playerPreferences.showLoadingCircle.collectAsState()
  val isBuffering = pausedForCache && showLoadingCircle
  var showDebouncedBuffering by remember { mutableStateOf(false) }

  LaunchedEffect(isBuffering) {
    if (isBuffering) {
      delay(350L)
      showDebouncedBuffering = true
    } else {
      showDebouncedBuffering = false
    }
  }

  val isOverlayActive = gestureSeekAmount != null || showDebouncedBuffering

  LaunchedEffect(gestureSeekAmount != null) {
    onGestureSeekActiveChange(gestureSeekAmount != null)
  }

  LaunchedEffect(isOverlayActive) {
    onOverlayActiveChange(isOverlayActive)
  }

  AnimatedVisibility(
    visible = isOverlayActive,
    enter = fadeIn(fadeEnterSpec),
    exit = fadeOut(fadeExitSpec),
    modifier = modifier,
  ) {
    val activeSeek = gestureSeekAmount
    when {
      activeSeek != null -> {
        val (startPos, delta) = activeSeek
        PlayerUpdate {
          Text(
            text = stringResource(
              R.string.player_gesture_seek_delta,
              if (delta >= 0) '+' else '-',
              Utils.prettyTime(abs(delta)),
              Utils.prettyTime((startPos + delta).coerceIn(0, duration.coerceAtLeast(0))),
            ),
            style = MaterialTheme.typography.headlineSmall.tabularNums(),
            color = FogColors.PlayerContent,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
      }

      showDebouncedBuffering -> {
        FogLoadingIndicator(
          modifier = Modifier.size(FogSpacing.Hero),
          contained = true,
        )
      }
    }
  }
}

@Composable
private fun TopBarHost(
  viewModel: PlayerViewModel,
  compact: Boolean,
  isHdrPassthroughActive: Boolean,
  isPipAvailable: Boolean,
  onBackClick: () -> Unit,
  onHdrBadgeClick: () -> Unit,
  onPipClick: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val playerManager = viewModel.playerManager
  val mediaTitle by playerManager.playback.mediaTitle.collectAsState()
  val decoder by playerManager.video.decoder.collectAsState()
  val showChaptersButton by playerPreferences.showChaptersButton.collectAsState()
  val chapters by playerManager.playback.chapters.collectAsState()

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      TopLeftPlayerControls(
        mediaTitle = mediaTitle,
        onBackClick = onBackClick,
        isHdrPassthroughActive = isHdrPassthroughActive,
        onHdrBadgeClick = onHdrBadgeClick,
      )
    }
    TopRightPlayerControls(
      decoder = decoder,
      onDecoderClick = playerManager.video::cycleDecoder,
      onDecoderLongClick = { onOpenSheet(Sheets.Decoders) },
      isChaptersVisible = showChaptersButton && chapters.isNotEmpty(),
      onChaptersClick = { onOpenSheet(Sheets.Chapters) },
      isPipAvailable = isPipAvailable,
      onPipClick = onPipClick,
      onMoreClick = { onOpenSheet(Sheets.More) },
      onMoreLongClick = { viewModel.panelShown.update { Panels.VideoFilters } },
      compact = compact,
    )
  }
}

@Composable
private fun CenterTransportHost(
  viewModel: PlayerViewModel,
  paused: Boolean,
  compact: Boolean,
  onFrameBackStepClick: () -> Unit,
  onFrameStepClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val playback = viewModel.playerManager.playback
  val preciseSeeking by App.graph.playerPreferences.preciseSeeking.collectAsState()

  ExpressiveFloatingToolbar(
    paused = paused,
    expanded = true,
    compact = compact,
    showFrameStep = !compact && paused,
    showSideActions = false,
    useFloatingButtons = true,
    onRewindClick = { playback.seekBy(-10, preciseSeeking) },
    onPlayPauseClick = viewModel::pauseUnpause,
    onForwardClick = { playback.seekBy(10, preciseSeeking) },
    onFrameBackStepClick = onFrameBackStepClick,
    onFrameStepClick = onFrameStepClick,
    modifier = modifier,
  )
}

@Composable
private fun BottomControlsHost(
  viewModel: PlayerViewModel,
  compact: Boolean,
  showChapterPill: Boolean,
  isHdrPassthroughActive: Boolean,
  abLoopLabel: String?,
  onToggleAbLoop: () -> Unit,
  onOpenHdrCalibration: () -> Unit,
  onOpenMediaInfo: () -> Unit,
  onLockControls: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = App.graph.playerPreferences
  val playerManager = viewModel.playerManager
  val playback = playerManager.playback
  val playbackSpeed by playback.speed.collectAsState()
  val chapters by playback.chapters.collectAsState()
  val currentChapter by playback.chapter.collectAsState()
  val showChapterIndicator by playerPreferences.currentChaptersIndicator.collectAsState()
  val aspectRatio by playerManager.video.aspect.collectAsState()
  val customButton by viewModel.primaryButton.collectAsState()
  val customButtonTitle by viewModel.primaryButtonTitle.collectAsState()

  val onCycleAspect: () -> Unit = {
    viewModel.changeVideoAspect(
      when (aspectRatio) {
        VideoAspect.Fit -> VideoAspect.Stretch
        VideoAspect.Stretch -> VideoAspect.Crop
        VideoAspect.Crop -> VideoAspect.Fit
      },
    )
  }

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    BottomLeftPlayerControls(
      playbackSpeed = playbackSpeed,
      showChapterIndicator = showChapterPill && showChapterIndicator && abLoopLabel == null && customButton == null,
      currentChapter = chapters.getOrNull(currentChapter),
      onLockControls = onLockControls,
      onCycleRotation = viewModel::cycleScreenRotations,
      onPlaybackSpeedChange = {
        playback.setSpeed(it)
      },
      onOpenSheet = onOpenSheet,
      abLoopLabel = abLoopLabel,
      onToggleAbLoop = onToggleAbLoop,
      onAspectClick = onCycleAspect,
      compact = compact,
      modifier = if (compact) Modifier else Modifier.weight(1f, fill = false),
    )

    BottomRightPlayerControls(
      customButton = customButton,
      customButtonTitle = customButtonTitle,
      isPipAvailable = false,
      onPipClick = {},
      onCustomButtonClick = { customButton?.let(playerManager::runCustomButton) },
      onCustomButtonLongClick = { customButton?.let { playerManager.runCustomButton(it, longPress = true) } },
      onAspectClick = onCycleAspect,
      isHdrPassthroughActive = isHdrPassthroughActive,
      onHdrCalibrationClick = onOpenHdrCalibration,
      onAudioClick = { onOpenSheet(Sheets.AudioTracks) },
      onAudioLongClick = { onOpenPanel(Panels.AudioDelay) },
      onSubtitlesClick = { onOpenSheet(Sheets.SubtitleTracks) },
      onSubtitlesLongClick = { onOpenPanel(Panels.SubtitleSettings) },
      onMediaInfoClick = onOpenMediaInfo,
      onLockClick = onLockControls,
      compact = compact,
      showCustomButton = showChapterPill,
    )
  }
}

@Composable
private fun SeekbarOverlayHost(
  viewModel: PlayerViewModel,
  isPlaying: Boolean,
  onDragStateChange: (Boolean) -> Unit,
  onDragPositionChange: (Float?) -> Unit,
) {
  val playback = viewModel.playerManager.playback
  val duration by playback.duration.collectAsState()
  val chapters by playback.chapters.collectAsState()
  val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
  val wavySeekbar by App.graph.appearancePreferences.wavySeekbar.collectAsState()
  val gestureSeekPosition = gestureSeekAmount?.let { (it.first + it.second).toFloat() }

  SeekbarHost(
    viewModel = viewModel,
    duration = duration,
    gestureSeekPosition = gestureSeekPosition,
    chapters = chapters,
    useWavyStyle = wavySeekbar,
    isPlaying = isPlaying,
    onDragStateChange = onDragStateChange,
    onDragPositionChange = onDragPositionChange,
  )
}

@Composable
private fun SeekbarHost(
  viewModel: PlayerViewModel,
  duration: Int,
  gestureSeekPosition: Float?,
  chapters: ImmutableList<Segment>,
  useWavyStyle: Boolean,
  isPlaying: Boolean,
  onDragStateChange: (Boolean) -> Unit,
  onDragPositionChange: (Float?) -> Unit,
) {
  val playerPreferences = App.graph.playerPreferences
  val playback = viewModel.playerManager.playback
  val position by playback.position.collectAsState()
  val readAhead by playback.readAhead.collectAsState()
  val pausedForCache by playback.pausedForCache.collectAsState()
  val invertDuration by playerPreferences.invertDuration.collectAsState()
  val preciseSeeking by playerPreferences.preciseSeeking.collectAsState()
  val seekEpoch by viewModel.playerManager.asyncWriter.seekEpoch.collectAsState()
  val ioScope = rememberCoroutineScope()
  var latestDragPosition by remember { mutableStateOf<Float?>(null) }
  var pendingSettleTarget by remember { mutableStateOf<Float?>(null) }
  var lastLiveSeekPos by remember { mutableFloatStateOf(-1f) }
  var dragging by remember { mutableStateOf(false) }

  // Drop any stale settle hold when a chapter/file seek, gesture seek, or timeline change occurs.
  LaunchedEffect(seekEpoch, duration, chapters, gestureSeekPosition != null) {
    pendingSettleTarget = null
  }

  // Hold the thumb on the committed target until libmpv catches up (~120ms settle, 1.5s cap)
  // so the thumb never snaps backward before a keyframe seek finishes.
  LaunchedEffect(pendingSettleTarget) {
    val target = pendingSettleTarget ?: return@LaunchedEffect
    withTimeoutOrNull(1_500L) {
      snapshotFlow { position.toFloat() }.first { abs(it - target) <= 1.5f }
      delay(120L)
    }
    if (pendingSettleTarget == target) {
      pendingSettleTarget = null
    }
  }

  SeekbarWithTimers(
    position = gestureSeekPosition ?: latestDragPosition ?: pendingSettleTarget ?: position.toFloat(),
    duration = duration.toFloat(),
    readAheadValue = readAhead,
    onValueChange = { next ->
      if (!dragging) {
        dragging = true
        pendingSettleTarget = null
        lastLiveSeekPos = -1f
        onDragStateChange(true)
      }
      latestDragPosition = next
      onDragPositionChange(next)
      // Coarse 0.5s scrub step dedupe (always allow start/end) to avoid re-decoding the same frame.
      val atEdge = next <= 0.05f || (duration > 0 && next >= duration - 0.05f)
      if (atEdge || lastLiveSeekPos < 0f || abs(next - lastLiveSeekPos) >= 0.5f) {
        lastLiveSeekPos = next
        viewModel.seekTo(next.roundToInt(), preciseSeeking)
      }
    },
    onValueChangeFinished = {
      dragging = false
      onDragStateChange(false)
      val finalTarget = latestDragPosition
      if (finalTarget != null) {
        val atEnd = duration > 0 && finalTarget >= duration - 1f
        val needFinalSeek = atEnd || lastLiveSeekPos < 0f || abs(finalTarget - lastLiveSeekPos) >= 0.5f
        if (needFinalSeek) {
          viewModel.seekTo(finalTarget.roundToInt(), preciseSeeking || atEnd)
        }
        pendingSettleTarget = finalTarget
      }
      lastLiveSeekPos = -1f
      latestDragPosition = null
      onDragPositionChange(null)
    },
    timersInverted = Pair(false, invertDuration),
    durationTimerOnCLick = {
      val nextValue = !invertDuration
      ioScope.launch(Dispatchers.IO) {
        playerPreferences.invertDuration.set(nextValue)
      }
    },
    positionTimerOnClick = {},
    chapters = chapters,
    useWavyStyle = useWavyStyle,
    isPlaying = isPlaying && !pausedForCache,
  )
}

@Composable
private fun ThumbnailPreviewHost(
  viewModel: PlayerViewModel,
  visible: Boolean,
  seekbarDragPositionState: State<Float?>,
  fadeEnterSpec: FiniteAnimationSpec<Float>,
  fadeExitSpec: FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  val playerManager = viewModel.playerManager
  val thumbnailer = playerManager.thumbnailer
  val position by playerManager.playback.position.collectAsState()
  val duration by playerManager.playback.duration.collectAsState()
  val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
  val thumbnailAspect by thumbnailer.aspect.collectAsState()
  val gestureSeekPosition = gestureSeekAmount?.let { (it.first + it.second).toFloat() }
  val previewPos = if (visible) seekbarDragPositionState.value ?: gestureSeekPosition else null

  LaunchedEffect(previewPos) { thumbnailer.request(previewPos?.roundToInt()) }

  // Only mount TextureView while actively seeking: ZERO reserved space & ZERO idle GPU layer.
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(fadeEnterSpec),
    exit = fadeOut(fadeExitSpec),
    modifier = modifier,
  ) {
    ThumbnailPreview(
      thumbnailer = thumbnailer,
      visible = true,
      aspect = thumbnailAspect,
      position = previewPos ?: position.toFloat(),
      duration = duration.toFloat(),
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

/**
 * Recomposition-isolated sheet host: each `when (sheetShown)` branch collects ONLY the `StateFlow`s
 * required by that specific sheet (e.g., `Decoders` never collects subtitles/audio/sleepTimer).
 */
@Composable
@Suppress("ViewModelForwarding")
private fun PlayerSheetsHost(
  viewModel: PlayerViewModel,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  onOpenMediaInfo: () -> Unit,
  onEnterPip: () -> Unit,
) {
  val sheetShown by viewModel.sheetShown.collectAsState()
  if (sheetShown == Sheets.None) return

  val playerManager = viewModel.playerManager
  val onDismiss: () -> Unit = { onOpenSheet(Sheets.None) }

  when (sheetShown) {
    Sheets.None -> Unit

    Sheets.SubtitleTracks -> {
      val subtitles by playerManager.tracks.subtitles.collectAsState()
      val primarySubId by playerManager.tracks.primarySubId.collectAsState()
      val secondarySubId by playerManager.tracks.secondarySubId.collectAsState()
      val subtitlesPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
      ) {
        if (it == null) return@rememberLauncherForActivityResult
        playerManager.tracks.addSubtitle(it)
      }
      SubtitlesSheet(
        tracks = subtitles.toImmutableList(),
        onSelect = playerManager.tracks::selectSubtitle,
        onAddSubtitle = { subtitlesPicker.launch(arrayOf("*/*")) },
        onOpenSubtitleSettings = { onOpenPanel(Panels.SubtitleSettings) },
        onOpenSubtitleDelay = { onOpenPanel(Panels.SubtitleDelay) },
        onDismissRequest = onDismiss,
        primarySubId = primarySubId,
        secondarySubId = secondarySubId,
        onSelectPrimary = playerManager.tracks::selectPrimarySubtitle,
        onSelectSecondary = playerManager.tracks::selectSecondarySubtitle,
        onClearSubtitles = playerManager.tracks::clearSubtitles,
      )
    }

    Sheets.AudioTracks -> {
      val audioTracks by playerManager.tracks.audio.collectAsState()
      val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
      ) {
        if (it == null) return@rememberLauncherForActivityResult
        playerManager.tracks.addAudio(it)
      }
      AudioTracksSheet(
        tracks = audioTracks,
        onSelect = { playerManager.tracks.toggleAudio(it.id) },
        onAddAudioTrack = { audioPicker.launch(arrayOf("*/*")) },
        onOpenDelayPanel = { onOpenPanel(Panels.AudioDelay) },
        onDismissRequest = onDismiss,
      )
    }

    Sheets.Chapters -> {
      val chapters by playerManager.playback.chapters.collectAsState()
      val currentChapterIndex by playerManager.playback.chapter.collectAsState()
      val chapter = chapters.getOrNull(currentChapterIndex) ?: chapters.firstOrNull()
      if (chapter == null) {
        LaunchedEffect(Unit) { onDismiss() }
      } else {
        ChaptersSheet(
          chapters = chapters,
          currentChapter = chapter,
          onClick = { selected ->
            val index = chapters.indexOf(selected)
            if (index >= 0) playerManager.playback.seekToChapter(index)
          },
          onDismissRequest = onDismiss,
        )
      }
    }

    Sheets.Decoders -> {
      val decoder by playerManager.video.decoder.collectAsState()
      DecodersSheet(
        selectedDecoder = decoder,
        onSelect = playerManager.video::setDecoder,
        onDismissRequest = onDismiss,
      )
    }

    Sheets.PlaybackSpeed -> {
      val playerPreferences = App.graph.playerPreferences
      val playbackSpeed by playerManager.playback.speed.collectAsState()
      val pitchCorrection by playerManager.audio.pitchCorrection.collectAsState()
      val speedPresets by playerPreferences.speedPresets.collectAsState()
      val sortedSpeedPresets = remember(speedPresets) {
        speedPresets.mapNotNull { it.toFloatOrNull() }.sorted().toImmutableList()
      }
      PlaybackSpeedSheet(
        speed = playbackSpeed,
        pitchCorrection = pitchCorrection,
        onPitchCorrectionChange = playerManager.audio::setPitchCorrection,
        onSpeedChange = { playerManager.playback.setSpeed(it.toFixed(2)) },
        speedPresets = sortedSpeedPresets,
        onAddSpeedPreset = { playerPreferences.speedPresets += it.toFixed(2).toString() },
        onRemoveSpeedPreset = { playerPreferences.speedPresets -= it.toFixed(2).toString() },
        onResetPresets = playerPreferences.speedPresets::delete,
        onMakeDefault = { playerManager.playback.setDefaultSpeed(it.toFixed(2)) },
        onResetDefault = playerManager.playback::resetSpeed,
        onDismissRequest = onDismiss,
      )
    }

    Sheets.More -> {
      val playerPreferences = App.graph.playerPreferences
      val backgroundPlayback by playerPreferences.automaticBackgroundPlayback.collectAsState()
      val statisticsPage by playerManager.video.statisticsPage.collectAsState()
      val audioChannels by playerManager.audio.channels.collectAsState()
      val sleepTimerTimeRemaining by playerManager.playback.sleepTimerRemaining.collectAsState()
      val sleepTimerEndOfVideo by playerManager.playback.sleepTimerEndOfVideo.collectAsState()
      val abLoopLabel by playerManager.playback.abLoopLabel.collectAsState()
      val isHdrContent by playerManager.video.isHdrContent.collectAsState()
      val customButtons by viewModel.customButtons.collectAsState()
      val immutableButtons = remember(customButtons) {
        customButtons.getButtons().toImmutableList()
      }
      MoreSheet(
        backgroundPlayback = backgroundPlayback,
        statisticsPage = statisticsPage,
        audioChannels = audioChannels,
        remainingTime = sleepTimerTimeRemaining,
        onStartTimer = playerManager.playback::startSleepTimer,
        onBackgroundPlaybackChange = playerPreferences.automaticBackgroundPlayback::set,
        onStatisticsPageChange = playerManager.video::setStatisticsPage,
        onCustomButtonClick = playerManager::runCustomButton,
        onCustomButtonLongClick = { playerManager.runCustomButton(it, longPress = true) },
        onAudioChannelsChange = playerManager.audio::setChannels,
        onDismissRequest = onDismiss,
        onEnterFiltersPanel = { onOpenPanel(Panels.VideoFilters) },
        customButtons = immutableButtons,
        onFrameBackStep = playerManager.playback::frameBackStep,
        onFrameStep = playerManager.playback::frameStep,
        abLoopLabel = abLoopLabel,
        onCycleAbLoop = playerManager.playback::cycleAbLoop,
        onClearAbLoop = playerManager.playback::clearAbLoop,
        sleepTimerEndOfVideo = sleepTimerEndOfVideo,
        onStartSleepTimerEndOfVideo = playerManager.playback::startSleepTimerEndOfVideo,
        onOpenHdrCalibration = { onOpenPanel(Panels.HdrCalibration) },
        onOpenMediaInfo = {
          onDismiss()
          onOpenMediaInfo()
        },
        onEnterPip = {
          onDismiss()
          onEnterPip()
        },
        isHdrActive = isHdrContent,
      )
    }
  }
}

@Composable
@Suppress("ViewModelForwarding")
private fun PlayerPanelsHost(viewModel: PlayerViewModel, onOpenPanel: (Panels) -> Unit) {
  val panel by viewModel.panelShown.collectAsState()
  if (panel == Panels.None) return

  val subtitles = viewModel.playerManager.subtitles
  val audio = viewModel.playerManager.audio
  val video = viewModel.playerManager.video

  // Only collect flows belonging to the currently active panel to eliminate background recompositions.
  when (panel) {
    Panels.None -> Unit

    Panels.HdrCalibration -> {
      live.mehiz.mpvkt.ui.player.controls.components.panels.HdrCalibrationPanel(
        videoSettings = video,
        onDismissRequest = { onOpenPanel(Panels.None) },
      )
    }

    Panels.SubtitleSettings -> {
      var subtitleColorType by remember { mutableStateOf(SubColorType.Text) }
      val currentSubtitleColor by subtitles.colors.getValue(subtitleColorType).collectAsState()
      live.mehiz.mpvkt.ui.player.controls.components.panels.SubtitleSettingsPanel(
        onDismissRequest = { onOpenPanel(Panels.None) },
        isBold = subtitles.bold.collectAsState().value,
        isItalic = subtitles.italic.collectAsState().value,
        justify = subtitles.justification.collectAsState().value,
        font = subtitles.font.collectAsState().value,
        fontSize = subtitles.fontSize.collectAsState().value,
        borderStyle = subtitles.borderStyle.collectAsState().value,
        borderSize = subtitles.borderSize.collectAsState().value,
        shadowOffset = subtitles.shadowOffset.collectAsState().value,
        onIsBoldChange = subtitles::setBold,
        onIsItalicChange = subtitles::setItalic,
        onJustificationChange = subtitles::setJustification,
        onFontChange = subtitles::setFont,
        onFontSizeChange = subtitles::setFontSize,
        onBorderStyleChange = subtitles::setBorderStyle,
        onBorderSizeChange = subtitles::setBorderSize,
        onShadowOffsetChange = subtitles::setShadowOffset,
        onTypographyReset = subtitles::resetTypography,
        currentColorType = subtitleColorType,
        currentSubtitleColor = currentSubtitleColor,
        onColorChange = { subtitles.setColor(subtitleColorType, it) },
        onColorReset = { subtitles.resetColor(subtitleColorType) },
        onColorTypeChange = { subtitleColorType = it },
        overrideAssSubs = subtitles.overrideAss.collectAsState().value,
        subScale = subtitles.scale.collectAsState().value,
        subPos = subtitles.position.collectAsState().value,
        onOverrideAssSubsChange = subtitles::setOverrideAss,
        onSubScaleChange = subtitles::setScale,
        onSubPosChange = subtitles::setPosition,
        onMiscReset = subtitles::resetMisc,
      )
    }

    Panels.SubtitleDelay -> {
      live.mehiz.mpvkt.ui.player.controls.components.panels.SubtitleDelayPanel(
        delayMs = subtitles.delayMs.collectAsState().value,
        secondaryDelayMs = subtitles.secondaryDelayMs.collectAsState().value,
        speed = subtitles.speed.collectAsState().value,
        onSpeedChange = subtitles::setSpeed,
        onDelayChange = subtitles::setDelay,
        onSecondaryDelayChange = subtitles::setSecondaryDelay,
        onApply = subtitles::saveDelaysAsDefault,
        onReset = subtitles::resetTiming,
        onDismissRequest = { onOpenPanel(Panels.None) },
      )
    }

    Panels.AudioDelay -> {
      live.mehiz.mpvkt.ui.player.controls.components.panels.AudioDelayPanel(
        delayMs = audio.delayMs.collectAsState().value,
        onDelayChange = audio::setDelay,
        onApply = audio::saveDelayAsDefault,
        onReset = audio::resetDelay,
        onDismissRequest = { onOpenPanel(Panels.None) },
      )
    }

    Panels.VideoFilters -> {
      val debandSettings = video.debandSettings.mapValues { it.value.collectAsState().value }
      val filterValues = video.filters.mapValues { it.value.collectAsState().value }
      live.mehiz.mpvkt.ui.player.controls.components.panels.VideoSettingsPanel(
        onDismissRequest = { onOpenPanel(Panels.None) },
        onVideoFilterChange = video::setFilter,
        deband = video.debanding.collectAsState().value,
        onDebandChange = video::setDebanding,
        debandSettings = { debandSettings[it] ?: 0 },
        onDebandSettingsChange = video::setDebandSetting,
        onDebandReset = video::resetDebanding,
        isGpuNextEnabled = video.isGpuNext.collectAsState().value,
        filterValue = { filterValues[it] ?: 0 },
        onFilterReset = video::resetFilters,
      )
    }
  }
}

fun <T> playerControlsExitAnimationSpec(): FiniteAnimationSpec<T> = tween(
  durationMillis = 300,
  easing = FastOutSlowInEasing,
)

fun <T> playerControlsEnterAnimationSpec(): FiniteAnimationSpec<T> = tween(
  durationMillis = 100,
  easing = LinearOutSlowInEasing,
)
