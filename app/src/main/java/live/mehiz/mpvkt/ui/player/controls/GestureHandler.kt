package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.presentation.components.LeftSideOvalShape
import live.mehiz.mpvkt.presentation.components.RightSideOvalShape
import live.mehiz.mpvkt.ui.player.Panels
import live.mehiz.mpvkt.ui.player.PlayerUpdates
import live.mehiz.mpvkt.ui.player.PlayerViewModel
import live.mehiz.mpvkt.ui.player.controls.components.DoubleTapSeekTriangles
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.playerRippleConfiguration
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private const val LN_2 = 0.6931471805599453
private const val MIN_VIDEO_ZOOM = -0.5
private const val MAX_VIDEO_ZOOM = 3.0
private const val MIN_VIDEO_PAN = -1.0
private const val MAX_VIDEO_PAN = 1.0
private const val ZOOM_SNAP_THRESHOLD = 0.03
private const val SPEED_TIER_SLOW = 1.5f
private const val SPEED_TIER_FAST = 3.0f

private enum class DragMode {
  Undecided,
  HorizontalSeek,
  VerticalBrightness,
  VerticalVolume,
  PinchZoomPan,
}

private class GestureSessionState {
  var isPinching = false
  var isDragging = false
  var isLongPressSpeed = false
  var longPressOriginX = 0f
  var longPressTierSpeed = 2f
}

@Suppress("CyclomaticComplexMethod", "MultipleEmitters")
@Composable
fun GestureHandler(
  viewModel: PlayerViewModel,
  interactionSource: MutableInteractionSource,
  modifier: Modifier = Modifier,
  onZoomUpdate: (percent: Int, isReset: Boolean) -> Unit = { _, _ -> },
  onHeldSpeedChange: (speed: Float?) -> Unit = {},
) {
  val playerPreferences = App.graph.playerPreferences
  val audioPreferences = App.graph.audioPreferences
  val panelShown by viewModel.panelShown.collectAsState()
  val allowGesturesInPanels by playerPreferences.allowGesturesInPanels.collectAsState()
  val playback = viewModel.playerManager.playback
  val duration by playback.duration.collectAsState()
  val position by playback.position.collectAsState()
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val isSeekingForwards by viewModel.isSeekingForwards.collectAsState()
  var isDoubleTapSeeking by remember { mutableStateOf(false) }
  LaunchedEffect(seekAmount) {
    delay(800)
    isDoubleTapSeeking = false
    viewModel.updateSeekAmount(0)
    viewModel.updateSeekText(null)
    delay(100)
    viewModel.hideSeekBar()
  }

  val multipleSpeedGesture by playerPreferences.holdForMultipleSpeed.collectAsState()
  val brightnessGesture by playerPreferences.brightnessGesture.collectAsState()
  val volumeGesture by playerPreferences.volumeGesture.collectAsState()
  val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()
  val seekGesture by playerPreferences.horizontalSeekGesture.collectAsState()
  val preciseSeeking by playerPreferences.preciseSeeking.collectAsState()
  val showSeekbarWhenSeeking by playerPreferences.showSeekBarWhenSeeking.collectAsState()
  val currentVolume by viewModel.currentVolume.collectAsState()
  val currentMPVVolume by viewModel.playerManager.audio.mpvVolume.collectAsState()
  val currentBrightness by viewModel.currentBrightness.collectAsState()
  val volumeBoostingCap by audioPreferences.volumeBoostCap.collectAsState()
  val haptics = LocalHapticFeedback.current
  val unlockedToastText = stringResource(R.string.player_controls_unlocked_toast)

  // Always read latest state inside long-lived pointerInput coroutines
  val latestPosition by rememberUpdatedState(position)
  val latestDuration by rememberUpdatedState(duration)
  val latestVolume by rememberUpdatedState(currentVolume)
  val latestMpvVolume by rememberUpdatedState(currentMPVVolume)
  val latestBrightness by rememberUpdatedState(currentBrightness)
  val latestBoostCap by rememberUpdatedState(volumeBoostingCap)
  val latestLocked by rememberUpdatedState(areControlsLocked)
  val latestControlsShown by rememberUpdatedState(controlsShown)
  val latestPanelShown by rememberUpdatedState(panelShown)
  val latestAllowGesturesInPanels by rememberUpdatedState(allowGesturesInPanels)
  val latestSeekGesture by rememberUpdatedState(seekGesture)
  val latestBrightnessGesture by rememberUpdatedState(brightnessGesture)
  val latestVolumeGesture by rememberUpdatedState(volumeGesture)
  val latestSwapVolBright by rememberUpdatedState(swapVolumeAndBrightness)
  val latestPreciseSeeking by rememberUpdatedState(preciseSeeking)
  val latestShowSeekbar by rememberUpdatedState(showSeekbarWhenSeeking)
  val latestMultipleSpeed by rememberUpdatedState(multipleSpeedGesture)
  val latestSeekAmount by rememberUpdatedState(seekAmount)
  val latestSeekingForwards by rememberUpdatedState(isSeekingForwards)
  val latestOnZoomUpdate by rememberUpdatedState(onZoomUpdate)
  val latestOnHeldSpeedChange by rememberUpdatedState(onHeldSpeedChange)

  val session = remember { GestureSessionState() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeGestures)
      .pointerInput(Unit) {
        detectTapGestures(
          onTap = {
            if (session.isPinching || session.isDragging) return@detectTapGestures
            if (latestControlsShown) viewModel.hideControls() else viewModel.showControls()
          },
          onDoubleTap = { offset ->
            if (session.isPinching) return@detectTapGestures
            if (latestLocked) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.unlockControls()
              viewModel.showControls()
              viewModel.playerUpdate.update { PlayerUpdates.ShowText(unlockedToastText) }
              return@detectTapGestures
            }
            if (isDoubleTapSeeking) return@detectTapGestures
            if (offset.x > size.width * 3 / 5) {
              if (!latestSeekingForwards) viewModel.updateSeekAmount(0)
              viewModel.handleRightDoubleTap()
              isDoubleTapSeeking = true
            } else if (offset.x < size.width * 2 / 5) {
              if (latestSeekingForwards) viewModel.updateSeekAmount(0)
              viewModel.handleLeftDoubleTap()
              isDoubleTapSeeking = true
            } else {
              viewModel.handleCenterDoubleTap()
            }
          },
          onPress = { offset ->
            if (latestPanelShown != Panels.None && !latestAllowGesturesInPanels) {
              viewModel.panelShown.update { Panels.None }
            }
            if (!latestLocked && isDoubleTapSeeking && latestSeekAmount != 0) {
              if (offset.x > size.width * 3 / 5) {
                if (!latestSeekingForwards) viewModel.updateSeekAmount(0)
                viewModel.handleRightDoubleTap()
              } else if (offset.x < size.width * 2 / 5) {
                if (latestSeekingForwards) viewModel.updateSeekAmount(0)
                viewModel.handleLeftDoubleTap()
              } else {
                viewModel.handleCenterDoubleTap()
              }
            } else {
              isDoubleTapSeeking = false
            }
            session.longPressOriginX = offset.x
            val press = PressInteraction.Press(
              offset.copy(x = if (offset.x > size.width * 3 / 5) offset.x - size.width * 0.6f else offset.x),
            )
            interactionSource.emit(press)
            tryAwaitRelease()
            // Held speed release is owned by awaitEachGesture's finally block so consuming
            // horizontal tier-slide drags does not prematurely cancel 1.5x/2x/3x speed.
            interactionSource.emit(PressInteraction.Release(press))
          },
          onLongPress = { offset ->
            val configuredSpeed = latestMultipleSpeed
            if (configuredSpeed <= 0f || latestLocked || session.isPinching || session.isDragging) {
              return@detectTapGestures
            }
            if (!session.isLongPressSpeed && !playback.paused.value) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              session.isLongPressSpeed = true
              session.longPressOriginX = offset.x
              session.longPressTierSpeed = configuredSpeed
              playback.holdSpeed(configuredSpeed)
              latestOnHeldSpeedChange(configuredSpeed)
              viewModel.playerUpdate.update { PlayerUpdates.MultipleSpeed }
            }
          },
        )
      }
      .pointerInput(Unit) {
        val tierStepPx = 68.dp.toPx()
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          if (latestLocked) {
            // Drain all events while locked so taps/double-taps still work without dragging/pinching
            do {
              val event = awaitPointerEvent()
            } while (event.changes.any { it.pressed })
            return@awaitEachGesture
          }

          val touchSlop = viewConfiguration.touchSlop
          val startX = down.position.x
          val startY = down.position.y
          val startPosition = latestPosition
          val startDuration = latestDuration
          val startBrightness = latestBrightness
          val startVolume = latestVolume
          val startMpvVolume = latestMpvVolume
          val maxVol = viewModel.maxVolume.coerceAtLeast(1)
          val boostCap = latestBoostCap.coerceAtLeast(0)
          val startCombinedVolume = (startVolume.toFloat() / maxVol) +
            if (startVolume >= maxVol && boostCap > 0) (startMpvVolume - 100).coerceAtLeast(0) / 100f else 0f

          var dragMode = DragMode.Undecided
          var wasPausedBeforeSeek = false
          var totalDx = 0f
          var totalDy = 0f
          var videoZoom = 0.0
          var videoPanX = 0.0
          var videoPanY = 0.0
          var lastSentVolume = startVolume
          var lastSentMpvVolume = startMpvVolume

          try {
            while (true) {
              val event = awaitPointerEvent()
              val pressed = event.changes.filter { it.pressed }
              if (pressed.isEmpty()) break

              // Multi-touch always upgrades immediately to pinch-to-zoom / pan
              if (pressed.size >= 2) {
                if (dragMode != DragMode.PinchZoomPan) {
                  if (dragMode == DragMode.HorizontalSeek) {
                    viewModel.gestureSeekAmount.update { null }
                    viewModel.hideSeekBar()
                    if (!wasPausedBeforeSeek) viewModel.unpause()
                  }
                  if (session.isLongPressSpeed) {
                    session.isLongPressSpeed = false
                    playback.releaseHeldSpeed()
                    latestOnHeldSpeedChange(null)
                    viewModel.playerUpdate.update { PlayerUpdates.None }
                  }
                  dragMode = DragMode.PinchZoomPan
                  session.isPinching = true
                  session.isDragging = true
                  val transform = viewModel.playerManager.getVideoTransform()
                  videoZoom = transform.first
                  videoPanX = transform.second
                  videoPanY = transform.third
                }

                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (zoomChange != 1f || panChange != Offset.Zero) {
                  val rawZoom = (videoZoom + ln(zoomChange.toDouble().coerceAtLeast(0.01)) / LN_2)
                    .coerceIn(MIN_VIDEO_ZOOM, MAX_VIDEO_ZOOM)
                  val isResetSnap = abs(rawZoom) < ZOOM_SNAP_THRESHOLD && zoomChange in 0.94f..1.06f
                  videoZoom = if (isResetSnap) 0.0 else rawZoom
                  val scale = 2.0.pow(videoZoom)
                  if (videoZoom <= 0.0) {
                    videoPanX = 0.0
                    videoPanY = 0.0
                  } else {
                    val widthPx = size.width.coerceAtLeast(1).toDouble()
                    val heightPx = size.height.coerceAtLeast(1).toDouble()
                    videoPanX = (videoPanX + panChange.x / (widthPx * scale)).coerceIn(MIN_VIDEO_PAN, MAX_VIDEO_PAN)
                    videoPanY = (videoPanY + panChange.y / (heightPx * scale)).coerceIn(MIN_VIDEO_PAN, MAX_VIDEO_PAN)
                  }
                  viewModel.playerManager.setVideoZoomAndPan(videoZoom, videoPanX, videoPanY)
                  val percent = (2.0.pow(videoZoom) * 100.0).roundToInt()
                  latestOnZoomUpdate(percent, videoZoom == 0.0)
                  event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
                continue
              }

              // If user lifted one finger after pinching, wait until all fingers lift before resuming 1-finger gestures
              if (session.isPinching) {
                event.changes.forEach { if (it.positionChanged()) it.consume() }
                continue
              }

              val change = pressed.first()
              val deltaX = change.position.x - startX
              val deltaY = change.position.y - startY

              // Long-press dynamic speed scrubbing: horizontal slide switches between 1.5x / 2.0x / 3.0x
              if (session.isLongPressSpeed) {
                val holdDeltaX = change.position.x - session.longPressOriginX
                val defaultHoldSpeed = latestMultipleSpeed.takeIf { it > 0f } ?: 2.0f
                val targetTier = when {
                  holdDeltaX < -tierStepPx -> SPEED_TIER_SLOW
                  holdDeltaX > tierStepPx -> SPEED_TIER_FAST
                  else -> defaultHoldSpeed
                }
                if (targetTier != session.longPressTierSpeed) {
                  session.longPressTierSpeed = targetTier
                  playback.setSpeed(targetTier)
                  latestOnHeldSpeedChange(targetTier)
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                change.consume()
                continue
              }

              if (dragMode == DragMode.Undecided) {
                totalDx = deltaX
                totalDy = deltaY
                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                  if (abs(totalDx) > abs(totalDy) && latestSeekGesture) {
                    dragMode = DragMode.HorizontalSeek
                    session.isDragging = true
                    wasPausedBeforeSeek = playback.paused.value
                    viewModel.pause()
                  } else if (abs(totalDy) >= abs(totalDx) && (latestBrightnessGesture || latestVolumeGesture)) {
                    val isLeftSide = startX < size.width / 2f
                    val useBrightness = when {
                      latestBrightnessGesture && latestVolumeGesture ->
                        if (latestSwapVolBright) !isLeftSide else isLeftSide
                      latestBrightnessGesture -> true
                      else -> false
                    }
                    dragMode = if (useBrightness) DragMode.VerticalBrightness else DragMode.VerticalVolume
                    session.isDragging = true
                  }
                }
              }

              when (dragMode) {
                DragMode.HorizontalSeek -> {
                  val targetPos = calculateNewHorizontalGestureValue(
                    originalValue = startPosition,
                    startingX = startX,
                    newX = change.position.x,
                    sensitivity = 0.15f,
                  ).coerceIn(0, startDuration.coerceAtLeast(0))
                  val seekDelta = targetPos - startPosition
                  viewModel.gestureSeekAmount.update { Pair(startPosition, seekDelta) }
                  viewModel.seekTo(targetPos, latestPreciseSeeking)
                  if (latestShowSeekbar) viewModel.showSeekBar()
                  change.consume()
                }

                DragMode.VerticalBrightness -> {
                  val dragSpanPx = (size.height * 0.65f).coerceAtLeast(1f)
                  val newBrightness = (startBrightness + (startY - change.position.y) / dragSpanPx).coerceIn(0f, 1f)
                  viewModel.changeBrightnessTo(newBrightness)
                  viewModel.displayBrightnessSlider()
                  change.consume()
                }

                DragMode.VerticalVolume -> {
                  val dragSpanPx = (size.height * 0.65f).coerceAtLeast(1f)
                  val maxCombined = 1f + boostCap / 100f
                  val newCombined = (startCombinedVolume + (startY - change.position.y) / dragSpanPx)
                    .coerceIn(0f, maxCombined)
                  if (newCombined <= 1f) {
                    if (lastSentMpvVolume != 100) {
                      viewModel.changeMPVVolumeTo(100)
                      lastSentMpvVolume = 100
                    }
                    val targetVolume = (newCombined * maxVol).roundToInt().coerceIn(0, maxVol)
                    if (targetVolume != lastSentVolume) {
                      viewModel.changeVolumeTo(targetVolume)
                      lastSentVolume = targetVolume
                    }
                  } else {
                    if (lastSentVolume != maxVol) {
                      viewModel.changeVolumeTo(maxVol)
                      lastSentVolume = maxVol
                    }
                    val boosted = (100 + ((newCombined - 1f) * 100f).roundToInt()).coerceIn(100, 100 + boostCap)
                    if (boosted != lastSentMpvVolume) {
                      viewModel.changeMPVVolumeTo(boosted)
                      lastSentMpvVolume = boosted
                    }
                  }
                  viewModel.displayVolumeSlider()
                  change.consume()
                }

                DragMode.PinchZoomPan, DragMode.Undecided -> Unit
              }
            }
          } finally {
            if (dragMode == DragMode.HorizontalSeek) {
              viewModel.gestureSeekAmount.update { null }
              viewModel.hideSeekBar()
              if (!wasPausedBeforeSeek) viewModel.unpause()
            }
            if (session.isLongPressSpeed) {
              session.isLongPressSpeed = false
              playback.releaseHeldSpeed()
              latestOnHeldSpeedChange(null)
              viewModel.playerUpdate.update { PlayerUpdates.None }
            }
            session.isPinching = false
            session.isDragging = false
          }
        }
      },
  )
}

@Composable
fun DoubleTapToSeekOvals(
  amount: Int,
  text: String?,
  showOvals: Boolean,
  showSeekIcon: Boolean,
  showSeekTime: Boolean,
  interactionSource: MutableInteractionSource,
  modifier: Modifier = Modifier,
) {
  val alpha by animateFloatAsState(if (amount == 0) 0f else 0.22f, label = "double_tap_animation_alpha")
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = if (amount > 0) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    CompositionLocalProvider(
      LocalRippleConfiguration provides playerRippleConfiguration,
    ) {
      if (amount != 0) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.4f),
          contentAlignment = Alignment.Center,
        ) {
          if (showOvals) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(if (amount > 0) RightSideOvalShape else LeftSideOvalShape)
                .background(FogColors.PlayerContent.copy(alpha))
                .indication(interactionSource, ripple()),
            )
          }
          if (showSeekIcon || showSeekTime) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              if (showSeekIcon) {
                DoubleTapSeekTriangles(isForward = amount > 0)
              }
              if (showSeekTime) {
                Text(
                  text = text ?: pluralStringResource(R.plurals.seconds, abs(amount), abs(amount)),
                  style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold,
                  ),
                  textAlign = TextAlign.Center,
                  color = FogColors.PlayerContent,
                )
              }
            }
          }
        }
      }
    }
  }
}

fun calculateNewVerticalGestureValue(originalValue: Int, startingY: Float, newY: Float, sensitivity: Float): Int =
  originalValue + ((startingY - newY) * sensitivity).toInt()

fun calculateNewVerticalGestureValue(originalValue: Float, startingY: Float, newY: Float, sensitivity: Float): Float =
  originalValue + ((startingY - newY) * sensitivity)

fun calculateNewHorizontalGestureValue(originalValue: Int, startingX: Float, newX: Float, sensitivity: Float): Int =
  originalValue + ((newX - startingX) * sensitivity).toInt()

fun calculateNewHorizontalGestureValue(originalValue: Float, startingX: Float, newX: Float, sensitivity: Float): Float =
  originalValue + ((newX - startingX) * sensitivity)
