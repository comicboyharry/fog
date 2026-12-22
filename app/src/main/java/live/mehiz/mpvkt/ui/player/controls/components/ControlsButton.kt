package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.ui.player.controls.LocalPlayerButtonsClickEvent
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogRadii
import live.mehiz.mpvkt.ui.theme.FogSpacing

/**
 * Spring-driven tactile press scale executed strictly inside [graphicsLayer] so 120Hz feedback
 * causes zero recompositions during press/release animations.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.expressivePressScale(
  interactionSource: InteractionSource,
  pressedScale: Float = 0.93f,
): Modifier {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scaleState = animateFloatAsState(
    targetValue = if (isPressed) pressedScale else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "expressive_press_scale",
  )
  return this.graphicsLayer {
    val scale = scaleState.value
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Material 3 1.5.0 Expressive connected ButtonGroup corner geometry:
 * outer edges are full pill (`24.dp`), inner seams tighten to `6.dp`, and pressing morphs toward
 * a full pill.
 */
fun segmentedPillShape(
  index: Int,
  count: Int,
  pressed: Boolean = false,
  outerRadius: Dp = FogRadii.Pill,
  innerRadius: Dp = FogRadii.SegmentInner,
): RoundedCornerShape {
  if (count <= 1 || pressed) return RoundedCornerShape(outerRadius)
  val startRadius = if (index == 0) outerRadius else innerRadius
  val endRadius = if (index == count - 1) outerRadius else innerRadius
  return RoundedCornerShape(
    topStart = startRadius,
    bottomStart = startRadius,
    topEnd = endRadius,
    bottomEnd = endRadius,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberAnimatedSegmentShape(
  index: Int,
  count: Int,
  pressed: Boolean,
  outerRadius: Dp = FogRadii.Pill,
  innerRadius: Dp = FogRadii.SegmentInner,
): RoundedCornerShape {
  val motionScheme = MaterialTheme.motionScheme
  val targetStart = if (count <= 1 || pressed || index == 0) outerRadius else innerRadius
  val targetEnd = if (count <= 1 || pressed || index == count - 1) outerRadius else innerRadius
  val startRadius by animateDpAsState(
    targetValue = targetStart,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "segment_start_radius",
  )
  val endRadius by animateDpAsState(
    targetValue = targetEnd,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "segment_end_radius",
  )
  return RoundedCornerShape(
    topStart = startRadius,
    bottomStart = startRadius,
    topEnd = endRadius,
    bottomEnd = endRadius,
  )
}

/**
 * Connected Material 3 1.5.0 Expressive ButtonGroup host with structural `2.dp` segment gaps.
 * Individual [ExpressiveSegmentButton] children own their tonal glass fill and sheen rim so the
 * bar never looks like a dead flat wireframe box.
 */
@Composable
fun ExpressiveSegmentContainer(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  Row(
    modifier = modifier.height(FogDimensions.HudPillHeight),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogDimensions.SegmentGap),
    content = content,
  )
}

/**
 * Connected tonal glass segment button designed for [ExpressiveSegmentContainer].
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSegmentButton(
  index: Int,
  count: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  label: String? = null,
  contentDescription: String? = label,
  selected: Boolean = false,
  onLongClick: () -> Unit = {},
  enabled: Boolean = true,
  iconSize: Dp = FogDimensions.IconMedium,
  containerColor: Color? = null,
  contentColor: Color? = null,
  borderColor: Color? = null,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme

  val shape = rememberAnimatedSegmentShape(
    index = index,
    count = count,
    pressed = isPressed,
  )
  val defaultContainer = if (selected) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = FogAlpha.FloatingToolbar)
  } else {
    FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
  }
  val defaultContent = if (selected) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    FogColors.PlayerContent
  }

  val resolvedContainer by animateColorAsState(
    targetValue = containerColor ?: defaultContainer,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "segment_btn_container",
  )
  val resolvedContent by animateColorAsState(
    targetValue = contentColor ?: defaultContent,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "segment_btn_content",
  )
  val resolvedBorder = borderColor ?: FogColors.PlayerSheenBorder
  val alphaFactor = if (enabled) 1f else FogAlpha.DisabledContent
  val horizontalPadding = when {
    label != null && icon != null -> FogSpacing.Medium
    label != null -> FogSpacing.Medium
    else -> FogSpacing.Small
  }

  Row(
    modifier = modifier
      .expressivePressScale(interactionSource, pressedScale = 0.93f)
      .height(FogDimensions.HudPillHeight)
      .defaultMinSize(
        minWidth = FogDimensions.MinTouchTarget,
        minHeight = FogDimensions.MinTouchTarget,
      )
      .clip(shape)
      .background(resolvedContainer)
      .border(BorderStroke(FogDimensions.HairlineBorder, resolvedBorder), shape)
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = {
          clickEvent()
          onClick()
        },
        onLongClick = {
          clickEvent()
          onLongClick()
        },
      )
      .padding(horizontal = horizontalPadding),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall, Alignment.CenterHorizontally),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = if (label == null) contentDescription else null,
        tint = resolvedContent.copy(alpha = alphaFactor),
        modifier = Modifier.size(iconSize),
      )
    }
    if (label != null) {
      Text(
        text = label,
        color = resolvedContent.copy(alpha = alphaFactor),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * High-contrast floating hero Play/Pause button for the open center transport.
 *
 * Always renders `primary` container + `onPrimary` icon whether paused or playing so it stays
 * unmistakably legible over any frame, and morphs smoothly between a circle (paused) and a
 * `20.dp` expressive squircle (playing).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveHeroPlayButton(
  paused: Boolean,
  onClick: () -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = FogDimensions.HeroPlaySizeLandscape,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val motionScheme = MaterialTheme.motionScheme

  val cornerRadius by animateDpAsState(
    targetValue = if (paused) size / 2 else FogRadii.PlayPlaying,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "hero_play_corner",
  )
  val shape = RoundedCornerShape(cornerRadius)
  val iconSize = if (size >= FogDimensions.HeroPlaySizeLandscape) {
    FogDimensions.IconLarge + FogSpacing.XSmall
  } else {
    FogDimensions.IconLarge
  }

  Box(
    modifier = modifier
      .expressivePressScale(interactionSource, pressedScale = 0.92f)
      .size(size)
      .shadow(elevation = FogDimensions.HeroPlayElevation, shape = shape, clip = false)
      .clip(shape)
      .background(MaterialTheme.colorScheme.primary)
      .combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = {
          clickEvent()
          onClick()
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
      contentDescription = contentDescription,
      tint = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.size(iconSize),
    )
  }
}

/**
 * Tonal glass circular action button for open floating transport controls (`-10s`, `+10s`,
 * frame back, frame step). Morphs gently toward a `16.dp` squircle on press with a `0.90f`
 * spring scale.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveRoundActionButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  size: Dp = FogDimensions.RoundActionSize,
  iconSize: Dp = FogDimensions.IconDefault,
  containerColor: Color? = null,
  contentColor: Color = FogColors.PlayerContent,
  borderColor: Color = FogColors.PlayerSheenBorder,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme

  val cornerRadius by animateDpAsState(
    targetValue = if (isPressed) FogRadii.ActionPressed else size / 2,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "round_action_corner",
  )
  val shape = RoundedCornerShape(cornerRadius)
  val resolvedContainer = containerColor ?: FogColors.playerTonalGlass(
    surfaceTone = MaterialTheme.colorScheme.surfaceContainerHighest,
    alpha = FogAlpha.RoundActionContainer,
  )

  Box(
    modifier = modifier
      .expressivePressScale(interactionSource, pressedScale = 0.90f)
      .size(size)
      .defaultMinSize(
        minWidth = FogDimensions.MinTouchTarget,
        minHeight = FogDimensions.MinTouchTarget,
      )
      .shadow(elevation = FogDimensions.ButtonElevation, shape = shape, clip = false)
      .clip(shape)
      .background(resolvedContainer)
      .border(BorderStroke(FogDimensions.HairlineBorder, borderColor), shape)
      .combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = {
          clickEvent()
          onClick()
        },
        onLongClick = {
          clickEvent()
          onLongClick()
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = contentColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Suppress("ModifierClickableOrder")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  title: String? = null,
  color: Color = FogColors.PlayerContent,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val clickEvent = LocalPlayerButtonsClickEvent.current

  Box(
    modifier = modifier
      .expressivePressScale(interactionSource)
      .defaultMinSize(
        minWidth = FogDimensions.MinTouchTarget,
        minHeight = FogDimensions.MinTouchTarget,
      )
      .clip(CircleShape)
      .combinedClickable(
        onClick = {
          clickEvent()
          onClick()
        },
        onLongClick = {
          clickEvent()
          onLongClick()
        },
        interactionSource = interactionSource,
        indication = ripple(),
      )
      .padding(FogSpacing.Medium),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      icon,
      title,
      tint = color,
      modifier = Modifier.size(FogDimensions.IconDefault),
    )
  }
}

@Suppress("ModifierClickableOrder")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  color: Color = FogColors.PlayerContent,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val clickEvent = LocalPlayerButtonsClickEvent.current

  Box(
    modifier = modifier
      .expressivePressScale(interactionSource)
      .defaultMinSize(
        minWidth = FogDimensions.MinTouchTarget,
        minHeight = FogDimensions.MinTouchTarget,
      )
      .clip(CircleShape)
      .combinedClickable(
        onClick = {
          clickEvent()
          onClick()
        },
        onLongClick = {
          clickEvent()
          onLongClick()
        },
        interactionSource = interactionSource,
        indication = ripple(),
      )
      .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Small),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text,
      color = color,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Material 3 Expressive shape-morphing toggle button.
 *
 * Smoothly animates corner radius from pill (`24.dp`) when unchecked to rounded-square (`10.dp`)
 * when checked using [MaterialTheme.motionScheme]'s fast spatial spring spec while guaranteeing
 * a minimum `48.dp` accessible touch target.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphToggleButton(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  label: String? = null,
  contentDescription: String? = label,
  onLongClick: () -> Unit = {},
  enabled: Boolean = true,
  iconSize: Dp = FogDimensions.IconDefault,
  checkedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  uncheckedContainerColor: Color = FogColors.PlayerButtonContainer,
  checkedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  uncheckedContentColor: Color = FogColors.PlayerContent,
  uncheckedCornerRadius: Dp = FogRadii.Pill,
  checkedCornerRadius: Dp = FogRadii.ChipSelected,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val motionScheme = MaterialTheme.motionScheme

  val cornerRadius by animateDpAsState(
    targetValue = if (checked) checkedCornerRadius else uncheckedCornerRadius,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "morph_toggle_corner",
  )
  val containerColor by animateColorAsState(
    targetValue = if (checked) checkedContainerColor else uncheckedContainerColor,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "morph_toggle_container",
  )
  val contentColor by animateColorAsState(
    targetValue = if (checked) checkedContentColor else uncheckedContentColor,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "morph_toggle_content",
  )

  val shape = RoundedCornerShape(cornerRadius)
  Row(
    modifier = modifier
      .expressivePressScale(interactionSource)
      .defaultMinSize(
        minWidth = FogDimensions.MinTouchTarget,
        minHeight = FogDimensions.MinTouchTarget,
      )
      .clip(shape)
      .background(containerColor)
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = {
          clickEvent()
          onCheckedChange(!checked)
        },
        onLongClick = {
          clickEvent()
          onLongClick()
        },
      )
      .padding(
        horizontal = if (label != null) FogSpacing.Medium else FogSpacing.Small,
        vertical = FogSpacing.Small,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall, Alignment.CenterHorizontally),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = contentColor.copy(alpha = if (enabled) 1f else FogAlpha.DisabledContent),
      modifier = Modifier.size(iconSize),
    )
    if (label != null) {
      Text(
        text = label,
        color = contentColor.copy(alpha = if (enabled) 1f else FogAlpha.DisabledContent),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Compact expressive pill chip that morphs from pill (`24.dp`) to rounded-square (`10.dp`) when
 * [selected], ideal for player status badges (HDR, A-B Loop, Unlock) and quick toggles.
 *
 * Interactive chips automatically expose a `48.dp` minimum touch height around the visual pill so
 * controls remain effortless to tap without bloating visual density.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveChip(
  label: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  selected: Boolean = false,
  onClick: (() -> Unit)? = null,
  onLongClick: () -> Unit = {},
  containerColor: Color? = null,
  contentColor: Color? = null,
  borderColor: Color? = FogColors.PlayerSheenBorder,
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val motionScheme = MaterialTheme.motionScheme

  val cornerRadius by animateDpAsState(
    targetValue = if (selected) FogRadii.ChipSelected else FogRadii.Pill,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "expressive_chip_corner",
  )
  val resolvedContainer by animateColorAsState(
    targetValue = containerColor ?: if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = FogAlpha.FloatingToolbar)
    } else {
      FogColors.playerTonalGlass(MaterialTheme.colorScheme.surfaceContainerHighest)
    },
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "expressive_chip_container",
  )
  val resolvedContent by animateColorAsState(
    targetValue = contentColor ?: if (selected) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      FogColors.PlayerContent
    },
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "expressive_chip_content",
  )

  val shape = RoundedCornerShape(cornerRadius)
  val visualPill: @Composable (Modifier) -> Unit = { pillModifier ->
    Row(
      modifier = pillModifier
        .clip(shape)
        .background(resolvedContainer)
        .then(
          if (borderColor != null) {
            Modifier.border(BorderStroke(FogDimensions.HairlineBorder, borderColor), shape)
          } else {
            Modifier
          },
        )
        .then(
          if (onClick != null) {
            Modifier.indication(interactionSource, ripple())
          } else {
            Modifier
          },
        )
        .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Small),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = resolvedContent,
          modifier = Modifier.size(FogDimensions.IconSmall),
        )
      }
      Text(
        text = label,
        color = resolvedContent,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  if (onClick != null) {
    Box(
      modifier = modifier
        .expressivePressScale(interactionSource)
        .defaultMinSize(
          minWidth = FogDimensions.MinTouchTarget,
          minHeight = FogDimensions.MinTouchTarget,
        )
        .combinedClickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = {
            clickEvent()
            onClick()
          },
          onLongClick = {
            clickEvent()
            onLongClick()
          },
        ),
      contentAlignment = Alignment.Center,
    ) {
      visualPill(Modifier)
    }
  } else {
    visualPill(modifier)
  }
}

@Preview
@Composable
private fun PreviewControlsButton() {
  ControlsButton(
    Icons.Default.CatchingPokemon,
    onClick = {},
  )
}
