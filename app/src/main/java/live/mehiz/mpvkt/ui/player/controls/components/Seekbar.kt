package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.vivvvek.seeker.Seeker
import dev.vivvvek.seeker.SeekerDefaults
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import live.mehiz.mpvkt.ui.player.controls.LocalPlayerButtonsClickEvent
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularSemiBold

private val ACTIVE_TRACK_STROKE = 4.dp
private val INACTIVE_TRACK_STROKE = 4.dp
private val SEEKBAR_GAP = 8.dp
private val WAVE_LENGTH = 28.dp
private val WAVE_SPEED = 24.dp

@Composable
fun SeekbarWithTimers(
  position: Float,
  duration: Float,
  readAheadValue: Float,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  timersInverted: Pair<Boolean, Boolean>,
  positionTimerOnClick: () -> Unit,
  durationTimerOnCLick: () -> Unit,
  chapters: ImmutableList<Segment>,
  modifier: Modifier = Modifier,
  useWavyStyle: Boolean = true,
  isPlaying: Boolean = false,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val safeDuration = duration.coerceAtLeast(0f)
  var isDragging by remember { mutableStateOf(false) }
  var dragPosition by remember { mutableFloatStateOf(position.coerceIn(0f, safeDuration)) }
  val displayedPosition = if (isDragging) dragPosition.coerceIn(0f, safeDuration) else position.coerceIn(0f, safeDuration)

  Row(
    modifier = modifier.height(FogDimensions.SeekbarRowHeight),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
  ) {
    VideoTimer(
      value = displayedPosition,
      isInverted = timersInverted.first,
      onClick = {
        clickEvent()
        positionTimerOnClick()
      },
      modifier = Modifier.width(FogDimensions.SeekbarTimerWidth),
    )

    if (useWavyStyle) {
      ExpressiveWavySeekbar(
        position = displayedPosition,
        duration = safeDuration,
        readAheadValue = readAheadValue,
        chapters = chapters,
        isPlaying = isPlaying,
        onDragStateChange = { dragging ->
          isDragging = dragging
          clickEvent()
        },
        onValueChange = { next ->
          dragPosition = next
          onValueChange(next)
        },
        onValueChangeFinished = {
          isDragging = false
          clickEvent()
          onValueChangeFinished()
        },
        modifier = Modifier.weight(1f),
      )
    } else {
      val seekerMax = if (safeDuration > 0f) safeDuration else 1f
      Seeker(
        value = displayedPosition.coerceIn(0f, seekerMax),
        range = 0f..seekerMax,
        onValueChange = { next ->
          if (!isDragging) {
            isDragging = true
            clickEvent()
          }
          dragPosition = next
          onValueChange(next)
        },
        onValueChangeFinished = {
          isDragging = false
          clickEvent()
          onValueChangeFinished()
        },
        readAheadValue = (displayedPosition + readAheadValue.coerceAtLeast(0f)).coerceIn(0f, seekerMax),
        segments = chapters
          .filter { it.start in 0f..seekerMax }
          .let { if (it.isNotEmpty() && it[0].start != 0f) persistentListOf(Segment("", 0f)) + it else it },
        modifier = Modifier.weight(1f),
        colors = SeekerDefaults.seekerColors(
          progressColor = MaterialTheme.colorScheme.primary,
          thumbColor = MaterialTheme.colorScheme.primary,
          trackColor = FogColors.PlayerInactiveTrack,
          readAheadColor = MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.6f),
        ),
      )
    }

    VideoTimer(
      value = if (timersInverted.second) displayedPosition - safeDuration else safeDuration,
      isInverted = timersInverted.second,
      onClick = {
        clickEvent()
        durationTimerOnCLick()
      },
      modifier = Modifier.width(FogDimensions.SeekbarTimerWidth),
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveWavySeekbar(
  position: Float,
  duration: Float,
  readAheadValue: Float,
  chapters: ImmutableList<Segment>,
  isPlaying: Boolean,
  onDragStateChange: (Boolean) -> Unit,
  onValueChange: (Float) -> Unit,
  onValueChangeFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val motionScheme = MaterialTheme.motionScheme
  var isDragging by remember { mutableStateOf(false) }

  val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)
  val currentOnValueChange by rememberUpdatedState(onValueChange)
  val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

  val progress = if (duration > 0f) (position / duration).coerceIn(0f, 1f) else 0f
  val safeReadAhead = if (readAheadValue.isFinite()) readAheadValue.coerceAtLeast(0f) else 0f
  val readAheadProgress = if (duration > 0f) {
    ((position + safeReadAhead) / duration).coerceIn(progress, 1f)
  } else {
    progress
  }

  val targetAmplitude = if (isPlaying && !isDragging && progress > 0.01f && progress < 0.99f) 1f else 0f
  val amplitudeState = animateFloatAsState(
    targetValue = targetAmplitude,
    animationSpec = motionScheme.defaultEffectsSpec(),
    label = "wavy_seekbar_amplitude",
  )

  // Read strictly inside Canvas draw scope so thumb morphing triggers zero recompositions.
  val thumbDragState = animateFloatAsState(
    targetValue = if (isDragging) 1f else 0f,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "wavy_thumb_morph",
  )

  val activeColor = MaterialTheme.colorScheme.primary
  val readAheadColor = MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.56f)
  val inactiveTrackColor = FogColors.PlayerInactiveTrack
  val chapterTickColor = FogColors.PlayerChapterTick
  val activeStrokePx = with(density) { ACTIVE_TRACK_STROKE.toPx() }
  val inactiveStrokePx = with(density) { INACTIVE_TRACK_STROKE.toPx() }
  val gapPx = with(density) { SEEKBAR_GAP.toPx() }
  val baseThumbWidthPx = with(density) { 4.dp.toPx() }
  val dragThumbWidthDeltaPx = with(density) { 4.dp.toPx() }
  val baseThumbHeightPx = with(density) { 20.dp.toPx() }
  val dragThumbHeightDeltaPx = with(density) { 8.dp.toPx() }
  val glowPaddingPx = with(density) { 8.dp.toPx() }
  val tickStrokePx = with(density) { 2.dp.toPx() }

  val activeStroke = remember(activeStrokePx) { Stroke(width = activeStrokePx, cap = StrokeCap.Round) }
  val inactiveStroke = remember(inactiveStrokePx) { Stroke(width = inactiveStrokePx, cap = StrokeCap.Round) }

  Box(
    modifier = modifier
      .fillMaxHeight()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .pointerInput(duration) {
        if (duration <= 0f) return@pointerInput
        detectTapGestures { offset ->
          val newFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
          currentOnValueChange(newFraction * duration)
          currentOnValueChangeFinished()
        }
      }
      .pointerInput(duration) {
        if (duration <= 0f) return@pointerInput
        detectHorizontalDragGestures(
          onDragStart = { offset ->
            isDragging = true
            currentOnDragStateChange(true)
            val newFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
            currentOnValueChange(newFraction * duration)
          },
          onHorizontalDrag = { change, _ ->
            change.consume()
            val newFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
            currentOnValueChange(newFraction * duration)
          },
          onDragEnd = {
            isDragging = false
            currentOnDragStateChange(false)
            currentOnValueChangeFinished()
          },
          onDragCancel = {
            isDragging = false
            currentOnDragStateChange(false)
            currentOnValueChangeFinished()
          },
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    // Active Material 3 Expressive wavy progress track (flattens smoothly when paused or dragging)
    LinearWavyProgressIndicator(
      progress = { progress },
      modifier = Modifier
        .fillMaxWidth()
        .height(FogSpacing.Large),
      color = activeColor,
      trackColor = Color.Transparent,
      stroke = activeStroke,
      trackStroke = inactiveStroke,
      gapSize = SEEKBAR_GAP,
      stopSize = 0.dp,
      amplitude = { amplitudeState.value },
      wavelength = WAVE_LENGTH,
      waveSpeed = WAVE_SPEED,
    )

    // Inactive track, read-ahead buffer bar, chapter tick markers, and expressive vertical pill thumb
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogSpacing.XXLarge),
    ) {
      val morph = thumbDragState.value.coerceIn(0f, 1f)
      val thumbWidthPx = baseThumbWidthPx + dragThumbWidthDeltaPx * morph
      val thumbHeightPx = baseThumbHeightPx + dragThumbHeightDeltaPx * morph
      val centerY = size.height / 2f
      val thumbX = (progress * size.width).coerceIn(
        thumbWidthPx / 2f,
        (size.width - thumbWidthPx / 2f).coerceAtLeast(0f),
      )
      val inactiveStart = (thumbX + thumbWidthPx / 2f + gapPx).coerceAtMost(size.width)

      if (inactiveStart < size.width) {
        drawLine(
          color = inactiveTrackColor,
          start = Offset(inactiveStart, centerY),
          end = Offset(size.width, centerY),
          strokeWidth = inactiveStrokePx,
          cap = StrokeCap.Round,
        )
      }

      val readAheadX = (readAheadProgress * size.width).coerceIn(inactiveStart, size.width)
      if (readAheadX > inactiveStart + 1f) {
        drawLine(
          color = readAheadColor,
          start = Offset(inactiveStart, centerY),
          end = Offset(readAheadX, centerY),
          strokeWidth = inactiveStrokePx,
          cap = StrokeCap.Round,
        )
      }

      if (duration > 0f && chapters.isNotEmpty()) {
        val tickHalfHeight = inactiveStrokePx * 1.15f
        chapters.forEach { segment ->
          if (segment.start > 0f && segment.start < duration) {
            val tickX = (segment.start / duration) * size.width
            if (tickX !in (thumbX - thumbWidthPx)..(thumbX + thumbWidthPx)) {
              drawLine(
                color = chapterTickColor,
                start = Offset(tickX, centerY - tickHalfHeight),
                end = Offset(tickX, centerY + tickHalfHeight),
                strokeWidth = tickStrokePx,
                cap = StrokeCap.Round,
              )
            }
          }
        }
      }

      if (morph > 0.01f) {
        val glowW = thumbWidthPx + glowPaddingPx
        val glowH = thumbHeightPx + glowPaddingPx
        drawRoundRect(
          color = activeColor.copy(alpha = 0.28f * morph),
          topLeft = Offset(thumbX - glowW / 2f, centerY - glowH / 2f),
          size = Size(glowW, glowH),
          cornerRadius = CornerRadius(glowW / 2f),
        )
      }
      drawRoundRect(
        color = activeColor,
        topLeft = Offset(thumbX - thumbWidthPx / 2f, centerY - thumbHeightPx / 2f),
        size = Size(thumbWidthPx, thumbHeightPx),
        cornerRadius = CornerRadius(thumbWidthPx / 2f),
      )
    }
  }
}

@Composable
fun VideoTimer(value: Float, isInverted: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
  val interactionSource = remember { MutableInteractionSource() }
  Text(
    modifier = modifier
      .fillMaxHeight()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .wrapContentHeight(Alignment.CenterVertically),
    text = Utils.prettyTime(value.toInt(), isInverted),
    color = FogColors.PlayerContent,
    style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
    textAlign = TextAlign.Center,
    maxLines = 1,
  )
}

@Preview
@Composable
private fun PreviewSeekBar() {
  SeekbarWithTimers(
    position = 5f,
    duration = 20f,
    readAheadValue = 4f,
    onValueChange = {},
    onValueChangeFinished = {},
    timersInverted = Pair(false, true),
    positionTimerOnClick = {},
    durationTimerOnCLick = {},
    chapters = persistentListOf(),
    isPlaying = true,
  )
}
