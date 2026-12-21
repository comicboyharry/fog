package live.mehiz.mpvkt.ui.player.controls

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.preferences.preference.minusAssign
import live.mehiz.mpvkt.preferences.preference.plusAssign
import live.mehiz.mpvkt.ui.custombuttons.getButtons
import live.mehiz.mpvkt.ui.player.Decoder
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
import live.mehiz.mpvkt.ui.player.controls.components.sheets.toFixed
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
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
  val audioPreferences = App.graph.audioPreferences
  val appearancePreferences = App.graph.appearancePreferences
  val haptics = LocalHapticFeedback.current
  val motionScheme = MaterialTheme.motionScheme

  val playerManager = viewModel.playerManager
  val playback = playerManager.playback
  val interactionSource = remember { MutableInteractionSource() }
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekBarShown by viewModel.seekBarShown.collectAsState()
  val pausedForCache by playback.pausedForCache.collectAsState()
  val paused by playback.paused.collectAsState()
  val duration by playback.duration.collectAsState()
  val playbackSpeed by playback.speed.collectAsState()
  val gestureSeekAmount by viewModel.gestureSeekAmount.collectAsState()
  val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val showDoubleTapOvals by playerPreferences.showDoubleTapOvals.collectAsState()
  val showSeekIcon by playerPreferences.showSeekIcon.collectAsState()
  val showSeekTime by playerPreferences.showSeekTimeWhileSeeking.collectAsState()
  val expressiveBlur by appearancePreferences.expressiveBlur.collectAsState()
  val wavySeekbar by appearancePreferences.wavySeekbar.collectAsState()
  val reduceMotion by playerPreferences.reduceMotion.collectAsState()

  var isSeekbarDragging by remember { mutableStateOf(false) }
  val seekbarDragPositionState = remember { mutableStateOf<Float?>(null) }
  var zoomPillState by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
  var heldDynamicSpeed by remember { mutableStateOf<Float?>(null) }

  val gestureSeekPosition = gestureSeekAmount?.let { (it.first + it.second).toFloat() }
  val isActivelySeeking = isSeekbarDragging || gestureSeekPosition != null
  val thumbnailer = playerManager.thumbnailer
  val thumbnailAspect by thumbnailer.aspect.collectAsState()
  LaunchedEffect(zoomPillState) {
    if (zoomPillState != null) {
      delay(1200)
      zoomPillState = null
    }
  }

  var resetControls by remember { mutableStateOf(true) }
  val seekText by viewModel.seekText.collectAsState()
  val currentChapter by playback.chapter.collectAsState()
  val decoder by playerManager.video.decoder.collectAsState()
  val playerTimeToDisappear by playerPreferences.playerTimeToDisappear.collectAsState()
  val chapters by playback.chapters.collectAsState()
  val lockedBackHint = stringResource(R.string.player_controls_locked_back_hint)
  val lockedToast = stringResource(R.string.player_controls_locked_toast)
  val unlockedToast = stringResource(R.string.player_controls_unlocked_toast)

  // Block back navigation while locked and display an unlock hint instead
  BackHandler(enabled = areControlsLocked) {
    viewModel.showControls()
    viewModel.playerUpdate.update { PlayerUpdates.ShowText(lockedBackHint) }
  }

  val onOpenSheet: (Sheets) -> Unit = {
    viewModel.sheetShown.update { _ -> it }
    if (it == Sheets.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.panelShown.update { Panels.None }
    }
  }
  val onOpenPanel: (Panels) -> Unit = {
    viewModel.panelShown.update { _ -> it }
    if (it == Panels.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.sheetShown.update { Sheets.None }
    }
  }
  val onLockWithFeedback: () -> Unit = {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    viewModel.lockControls()
    viewModel.playerUpdate.update { PlayerUpdates.ShowText(lockedToast) }
  }
  val onUnlockWithFeedback: () -> Unit = {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    viewModel.unlockControls()
    viewModel.playerUpdate.update { PlayerUpdates.ShowText(unlockedToast) }
  }

  val customButton by viewModel.primaryButton.collectAsState()

  LaunchedEffect(
    controlsShown,
    paused,
    isActivelySeeking,
    resetControls,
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

  val activity = LocalActivity.current as? PlayerActivity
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

    GestureHandler(
      viewModel = viewModel,
      interactionSource = interactionSource,
      onZoomUpdate = { percent, isReset -> zoomPillState = percent to isReset },
      onHeldSpeedChange = { speed -> heldDynamicSpeed = speed },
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

    DoubleTapToSeekOvals(
      amount = doubleTapSeekAmount,
      text = seekText,
      showOvals = showDoubleTapOvals,
      showSeekIcon = showSeekIcon,
      showSeekTime = showSeekTime,
      interactionSource = interactionSource,
    )

    CompositionLocalProvider(
      LocalRippleConfiguration provides playerRippleConfiguration,
      LocalPlayerButtonsClickEvent provides { resetControls = !resetControls },
      LocalContentColor provides FogColors.PlayerContent,
    ) {
      CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
      ) {
        ConstraintLayout(
          modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(safeEdgeInsets)
            .padding(horizontal = spacing.medium),
        ) {
          val (topLeftControls, topRightControls) = createRefs()
          val (volumeSlider, brightnessSlider) = createRefs()
          val unlockControlsButton = createRef()
          val (bottomRightControls, bottomLeftControls) = createRefs()
          val bottomBarTopBarrier = createTopBarrier(bottomLeftControls, bottomRightControls)
          val floatingToolbar = createRef()
          val centerOverlay = createRef()
          val seekbar = createRef()
          val thumbnailPreview = createRef()
          val playerUpdates = createRef()

          val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
          val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
          val brightness by viewModel.currentBrightness.collectAsState()
          val volume by viewModel.currentVolume.collectAsState()
          val mpvVolume by playerManager.audio.mpvVolume.collectAsState()
          val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()

          LaunchedEffect(volume, mpvVolume, isVolumeSliderShown) {
            delay(2000)
            if (isVolumeSliderShown) viewModel.isVolumeSliderShown.update { false }
          }
          LaunchedEffect(brightness, isBrightnessSliderShown) {
            delay(2000)
            if (isBrightnessSliderShown) viewModel.isBrightnessSliderShown.update { false }
          }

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
            modifier = Modifier.constrainAs(brightnessSlider) {
              if (swapVolumeAndBrightness) {
                start.linkTo(parent.start, spacing.medium)
              } else {
                end.linkTo(parent.end, spacing.medium)
              }
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
            },
          ) { BrightnessSlider(brightness, 0f..1f) }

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
            modifier = Modifier.constrainAs(volumeSlider) {
              if (swapVolumeAndBrightness) {
                end.linkTo(parent.end, spacing.medium)
              } else {
                start.linkTo(parent.start, spacing.medium)
              }
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
            },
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

          val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()
          val currentPlayerUpdate by viewModel.playerUpdate.collectAsState()
          val aspectRatio by playerManager.video.aspect.collectAsState()
          LaunchedEffect(currentPlayerUpdate, aspectRatio) {
            if (currentPlayerUpdate is PlayerUpdates.MultipleSpeed || currentPlayerUpdate is PlayerUpdates.None) {
              return@LaunchedEffect
            }
            delay(2000)
            viewModel.playerUpdate.update { PlayerUpdates.None }
          }

          AnimatedVisibility(
            visible = zoomPillState != null || heldDynamicSpeed != null || currentPlayerUpdate !is PlayerUpdates.None,
            enter = fadeIn(fadeEnterSpec),
            exit = fadeOut(fadeExitSpec),
            modifier = Modifier.constrainAs(playerUpdates) {
              linkTo(parent.start, parent.end)
              linkTo(parent.top, parent.bottom, bias = 0.18f)
            },
          ) {
            val activeZoom = zoomPillState
            val activeSpeed = heldDynamicSpeed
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

          // Center overlay: precision seek delta pill or buffering spinner
          AnimatedVisibility(
            visible = gestureSeekAmount != null || pausedForCache,
            enter = fadeIn(fadeEnterSpec),
            exit = fadeOut(fadeExitSpec),
            modifier = Modifier.constrainAs(centerOverlay) {
              end.linkTo(parent.absoluteRight)
              start.linkTo(parent.absoluteLeft)
              top.linkTo(parent.top)
              bottom.linkTo(parent.bottom)
            },
          ) {
            val showLoadingCircle by playerPreferences.showLoadingCircle.collectAsState()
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

              pausedForCache && showLoadingCircle -> {
                CircularProgressIndicator(
                  modifier = Modifier.size(FogSpacing.Hero),
                  strokeWidth = FogSpacing.XSmall,
                )
              }
            }
          }

          // Expressive M3 1.5.0 floating pill transport toolbar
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
            modifier = Modifier
              .padding(bottom = spacing.small)
              .constrainAs(floatingToolbar) {
                bottom.linkTo(bottomBarTopBarrier)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                width = Dimension.fillToConstraints
              },
          ) {
            val preciseSeeking by playerPreferences.preciseSeeking.collectAsState()
            ExpressiveFloatingToolbar(
              paused = paused,
              expanded = true,
              isHdrPassthroughActive = isHdrPassthroughActive,
              onRewindClick = { playback.seekBy(-10, preciseSeeking) },
              onPlayPauseClick = viewModel::pauseUnpause,
              onForwardClick = { playback.seekBy(10, preciseSeeking) },
              onHdrCalibrationClick = onOpenHdrCalibration,
              onSubtitlesClick = { onOpenSheet(Sheets.SubtitleTracks) },
              onSubtitlesLongClick = { onOpenPanel(Panels.SubtitleSettings) },
              onAudioClick = { onOpenSheet(Sheets.AudioTracks) },
              onAudioLongClick = { onOpenPanel(Panels.AudioDelay) },
              onMediaInfoClick = onOpenMediaInfo,
              onLockClick = onLockWithFeedback,
              onMoreClick = { onOpenSheet(Sheets.More) },
              onMoreLongClick = { onOpenPanel(Panels.VideoFilters) },
              onFrameBackStepClick = onFrameBackStep,
              onFrameStepClick = onFrameStep,
            )
          }

          // Isolated seekbar host so 1Hz playback ticks & drag updates never recompose sibling HUD controls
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
            modifier = Modifier.constrainAs(seekbar) {
              bottom.linkTo(parent.bottom, spacing.medium)
              start.linkTo(parent.start)
              end.linkTo(parent.end)
              width = Dimension.fillToConstraints
            },
          ) {
            SeekbarHost(
              viewModel = viewModel,
              duration = duration,
              gestureSeekPosition = gestureSeekPosition,
              chapters = chapters,
              useWavyStyle = wavySeekbar,
              isPlaying = !paused && !pausedForCache,
              onDragStateChange = { isSeekbarDragging = it },
              onDragPositionChange = { seekbarDragPositionState.value = it },
            )
          }

          ThumbnailPreviewHost(
            viewModel = viewModel,
            thumbnailer = thumbnailer,
            visible = isActivelySeeking,
            aspect = thumbnailAspect,
            gestureSeekPosition = gestureSeekPosition,
            seekbarDragPositionState = seekbarDragPositionState,
            duration = duration.toFloat(),
            modifier = Modifier
              .zIndex(2f)
              .constrainAs(thumbnailPreview) {
                bottom.linkTo(seekbar.top, spacing.small)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
                width = Dimension.fillToConstraints
              },
          )

          val mediaTitle by playback.mediaTitle.collectAsState()
          AnimatedVisibility(
            visible = controlsShown && !areControlsLocked,
            enter = if (!reduceMotion) {
              slideInHorizontally(spatialEnterSpec) { -it } + fadeIn(fadeEnterSpec)
            } else {
              fadeIn(fadeEnterSpec)
            },
            exit = if (!reduceMotion) {
              slideOutHorizontally(spatialExitSpec) { -it } + fadeOut(fadeExitSpec)
            } else {
              fadeOut(fadeExitSpec)
            },
            modifier = Modifier.constrainAs(topLeftControls) {
              top.linkTo(parent.top, spacing.medium)
              start.linkTo(parent.start)
              width = Dimension.fillToConstraints
              end.linkTo(topRightControls.start)
            },
          ) {
            TopLeftPlayerControls(
              mediaTitle = mediaTitle,
              onBackClick = onBackPress,
              isHdrPassthroughActive = isHdrPassthroughActive,
              onHdrBadgeClick = onOpenHdrCalibration,
            )
          }

          // Top right controls (responsive so portrait titles never clip)
          AnimatedVisibility(
            visible = controlsShown && !areControlsLocked,
            enter = if (!reduceMotion) {
              slideInHorizontally(spatialEnterSpec) { it } + fadeIn(fadeEnterSpec)
            } else {
              fadeIn(fadeEnterSpec)
            },
            exit = if (!reduceMotion) {
              slideOutHorizontally(spatialExitSpec) { it } + fadeOut(fadeExitSpec)
            } else {
              fadeOut(fadeExitSpec)
            },
            modifier = Modifier.constrainAs(topRightControls) {
              top.linkTo(parent.top, spacing.medium)
              end.linkTo(parent.end)
            },
          ) {
            val showChaptersButton by playerPreferences.showChaptersButton.collectAsState()
            TopRightPlayerControls(
              decoder = decoder,
              onDecoderClick = playerManager.video::cycleDecoder,
              onDecoderLongClick = { onOpenSheet(Sheets.Decoders) },
              isChaptersVisible = showChaptersButton && chapters.isNotEmpty(),
              onChaptersClick = { onOpenSheet(Sheets.Chapters) },
              onSubtitlesClick = { onOpenSheet(Sheets.SubtitleTracks) },
              onSubtitlesLongClick = { onOpenPanel(Panels.SubtitleSettings) },
              onAudioClick = { onOpenSheet(Sheets.AudioTracks) },
              onAudioLongClick = { onOpenPanel(Panels.AudioDelay) },
              onMoreClick = { onOpenSheet(Sheets.More) },
              onMoreLongClick = { onOpenPanel(Panels.VideoFilters) },
              compact = isCompactWidth,
              onHdrCalibrationClick = onOpenHdrCalibration,
              onMediaInfoClick = onOpenMediaInfo,
              isHdrPassthroughActive = isHdrPassthroughActive,
            )
          }

          // Bottom right controls
          val customButtonTitle by viewModel.primaryButtonTitle.collectAsState()
          AnimatedVisibility(
            visible = controlsShown && !areControlsLocked,
            enter = if (!reduceMotion) {
              slideInHorizontally(spatialEnterSpec) { it } + fadeIn(fadeEnterSpec)
            } else {
              fadeIn(fadeEnterSpec)
            },
            exit = if (!reduceMotion) {
              slideOutHorizontally(spatialExitSpec) { it } + fadeOut(fadeExitSpec)
            } else {
              fadeOut(fadeExitSpec)
            },
            modifier = Modifier.constrainAs(bottomRightControls) {
              bottom.linkTo(seekbar.top)
              end.linkTo(seekbar.end)
            },
          ) {
            BottomRightPlayerControls(
              customButton = customButton,
              customButtonTitle = customButtonTitle,
              isPipAvailable = activity?.isPipSupported == true,
              onPipClick = handlePipClick,
              onCustomButtonClick = { customButton?.let(playerManager::runCustomButton) },
              onCustomButtonLongClick = { customButton?.let { playerManager.runCustomButton(it, longPress = true) } },
              onAspectClick = {
                viewModel.changeVideoAspect(
                  when (aspectRatio) {
                    VideoAspect.Fit -> VideoAspect.Stretch
                    VideoAspect.Stretch -> VideoAspect.Crop
                    VideoAspect.Crop -> VideoAspect.Fit
                  },
                )
              },
              showFrameStep = paused,
              onFrameBackStepClick = onFrameBackStep,
              onFrameStepClick = onFrameStep,
            )
          }

          // Bottom left controls
          AnimatedVisibility(
            visible = controlsShown && !areControlsLocked,
            enter = if (!reduceMotion) {
              slideInHorizontally(spatialEnterSpec) { -it } + fadeIn(fadeEnterSpec)
            } else {
              fadeIn(fadeEnterSpec)
            },
            exit = if (!reduceMotion) {
              slideOutHorizontally(spatialExitSpec) { -it } + fadeOut(fadeExitSpec)
            } else {
              fadeOut(fadeExitSpec)
            },
            modifier = Modifier.constrainAs(bottomLeftControls) {
              bottom.linkTo(seekbar.top)
              start.linkTo(seekbar.start)
              width = Dimension.fillToConstraints
              end.linkTo(bottomRightControls.start)
            },
          ) {
            val showChapterIndicator by playerPreferences.currentChaptersIndicator.collectAsState()
            BottomLeftPlayerControls(
              playbackSpeed = playbackSpeed,
              showChapterIndicator = showChapterIndicator,
              currentChapter = chapters.getOrNull(currentChapter),
              onLockControls = onLockWithFeedback,
              onCycleRotation = viewModel::cycleScreenRotations,
              onPlaybackSpeedChange = {
                playback.setSpeed(it)
                playback.setDefaultSpeed(it)
              },
              onOpenSheet = onOpenSheet,
              abLoopLabel = abLoopLabel,
              onToggleAbLoop = onToggleAbLoop,
            )
          }
        }
      }
      PlayerSheetsHost(
        viewModel = viewModel,
        chapters = chapters,
        currentChapter = currentChapter,
        decoder = decoder,
        playbackSpeed = playbackSpeed,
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
  val invertDuration by playerPreferences.invertDuration.collectAsState()
  val preciseSeeking by playerPreferences.preciseSeeking.collectAsState()
  var latestDragPosition by remember { mutableStateOf<Float?>(null) }
  var dragging by remember { mutableStateOf(false) }

  SeekbarWithTimers(
    position = gestureSeekPosition ?: position.toFloat(),
    duration = duration.toFloat(),
    readAheadValue = readAhead,
    onValueChange = { next ->
      if (!dragging) {
        dragging = true
        onDragStateChange(true)
      }
      latestDragPosition = next
      onDragPositionChange(next)
      // Coalesced off-main seek via MpvAsyncPropertyWriter
      viewModel.seekTo(next.roundToInt(), preciseSeeking)
    },
    onValueChangeFinished = {
      dragging = false
      onDragStateChange(false)
      latestDragPosition?.let { viewModel.seekTo(it.roundToInt(), preciseSeeking) }
      latestDragPosition = null
      onDragPositionChange(null)
    },
    timersInverted = Pair(false, invertDuration),
    durationTimerOnCLick = { playerPreferences.invertDuration.set(!invertDuration) },
    positionTimerOnClick = {},
    chapters = chapters,
    useWavyStyle = useWavyStyle,
    isPlaying = isPlaying,
  )
}

@Composable
private fun ThumbnailPreviewHost(
  viewModel: PlayerViewModel,
  thumbnailer: live.mehiz.mpvkt.ui.player.manager.Thumbnailer,
  visible: Boolean,
  aspect: Float?,
  gestureSeekPosition: Float?,
  seekbarDragPositionState: androidx.compose.runtime.State<Float?>,
  duration: Float,
  modifier: Modifier = Modifier,
) {
  val position by viewModel.playerManager.playback.position.collectAsState()
  val previewPos = seekbarDragPositionState.value ?: gestureSeekPosition
  LaunchedEffect(previewPos) { thumbnailer.request(previewPos?.roundToInt()) }
  ThumbnailPreview(
    thumbnailer = thumbnailer,
    visible = visible,
    aspect = aspect,
    position = previewPos ?: position.toFloat(),
    duration = duration,
    modifier = modifier,
  )
}

@Composable
@Suppress("ViewModelForwarding")
private fun PlayerSheetsHost(
  viewModel: PlayerViewModel,
  chapters: ImmutableList<Segment>,
  currentChapter: Int,
  decoder: Decoder,
  playbackSpeed: Float,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  onOpenMediaInfo: () -> Unit,
  onEnterPip: () -> Unit,
) {
  val sheetShown by viewModel.sheetShown.collectAsState()
  if (sheetShown == Sheets.None) return

  val playerPreferences = App.graph.playerPreferences
  val playerManager = viewModel.playerManager
  val subtitles by playerManager.tracks.subtitles.collectAsState()
  val primarySubId by playerManager.tracks.primarySubId.collectAsState()
  val secondarySubId by playerManager.tracks.secondarySubId.collectAsState()
  val audioTracks by playerManager.tracks.audio.collectAsState()
  val sleepTimerTimeRemaining by playerManager.playback.sleepTimerRemaining.collectAsState()
  val sleepTimerEndOfVideo by playerManager.playback.sleepTimerEndOfVideo.collectAsState()
  val abLoopLabel by playerManager.playback.abLoopLabel.collectAsState()
  val speedPresets by playerPreferences.speedPresets.collectAsState()
  val backgroundPlayback by playerPreferences.automaticBackgroundPlayback.collectAsState()
  val statisticsPage by playerManager.video.statisticsPage.collectAsState()
  val audioChannels by playerManager.audio.channels.collectAsState()
  val pitchCorrection by playerManager.audio.pitchCorrection.collectAsState()
  val customButtons by viewModel.customButtons.collectAsState()

  PlayerSheets(
    sheetShown = sheetShown,
    subtitles = subtitles,
    onAddSubtitle = playerManager.tracks::addSubtitle,
    onSelectSubtitle = playerManager.tracks::selectSubtitle,
    audioTracks = audioTracks,
    onAddAudio = playerManager.tracks::addAudio,
    onSelectAudio = { playerManager.tracks.toggleAudio(it.id) },
    chapter = chapters.getOrNull(currentChapter),
    chapters = chapters,
    onSeekToChapter = playerManager.playback::seekToChapter,
    decoder = decoder,
    onUpdateDecoder = playerManager.video::setDecoder,
    speed = playbackSpeed,
    onSpeedChange = { playerManager.playback.setSpeed(it.toFixed(2)) },
    onMakeDefaultSpeed = { playerManager.playback.setDefaultSpeed(it.toFixed(2)) },
    onAddSpeedPreset = { playerPreferences.speedPresets += it.toFixed(2).toString() },
    onRemoveSpeedPreset = { playerPreferences.speedPresets -= it.toFixed(2).toString() },
    onResetSpeedPresets = playerPreferences.speedPresets::delete,
    speedPresets = speedPresets.map { it.toFloat() }.sorted(),
    onResetDefaultSpeed = playerManager.playback::resetSpeed,
    backgroundPlayback = backgroundPlayback,
    statisticsPage = statisticsPage,
    audioChannels = audioChannels,
    sleepTimerTimeRemaining = sleepTimerTimeRemaining,
    onStartSleepTimer = playerManager.playback::startSleepTimer,
    onBackgroundPlaybackChange = playerPreferences.automaticBackgroundPlayback::set,
    onStatisticsPageChange = playerManager.video::setStatisticsPage,
    onAudioChannelsChange = playerManager.audio::setChannels,
    onCustomButtonClick = playerManager::runCustomButton,
    onCustomButtonLongClick = { playerManager.runCustomButton(it, longPress = true) },
    buttons = customButtons.getButtons().toImmutableList(),
    onOpenPanel = onOpenPanel,
    onPitchCorrectionChange = playerManager.audio::setPitchCorrection,
    pitchCorrection = pitchCorrection,
    onDismissRequest = { onOpenSheet(Sheets.None) },
    primarySubId = primarySubId,
    secondarySubId = secondarySubId,
    onSelectPrimarySubtitle = playerManager.tracks::selectPrimarySubtitle,
    onSelectSecondarySubtitle = playerManager.tracks::selectSecondarySubtitle,
    onClearSubtitles = playerManager.tracks::clearSubtitles,
    onFrameBackStep = playerManager.playback::frameBackStep,
    onFrameStep = playerManager.playback::frameStep,
    abLoopLabel = abLoopLabel,
    onCycleAbLoop = playerManager.playback::cycleAbLoop,
    onClearAbLoop = playerManager.playback::clearAbLoop,
    sleepTimerEndOfVideo = sleepTimerEndOfVideo,
    onStartSleepTimerEndOfVideo = playerManager.playback::startSleepTimerEndOfVideo,
    onOpenHdrCalibration = { onOpenPanel(Panels.HdrCalibration) },
    onOpenMediaInfo = {
      onOpenSheet(Sheets.None)
      onOpenMediaInfo()
    },
    onEnterPip = {
      onOpenSheet(Sheets.None)
      onEnterPip()
    },
  )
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
