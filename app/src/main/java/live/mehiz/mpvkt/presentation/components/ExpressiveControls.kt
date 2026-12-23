package live.mehiz.mpvkt.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogRadii
import live.mehiz.mpvkt.ui.theme.FogSpacing

/**
 * Shared tonal palette roles for FOG's Material 3 Expressive sheets, panels, and library screens.
 *
 * `TertiaryHdr` is reserved strictly for HDR/tone-mapping controls so non-HDR surfaces stay calm
 * and unambiguous.
 */
enum class ExpressiveTone {
  Primary,
  Secondary,
  TertiaryHdr,
  Neutral,
  Destructive,
}

internal val EXPRESSIVE_CONNECTED_GAP: Dp = 2.dp
internal val EXPRESSIVE_SEGMENT_INNER_RADIUS: Dp = 8.dp
internal val EXPRESSIVE_TILE_HEIGHT: Dp = 64.dp

/**
 * Tactile press-scale modifier using [MaterialTheme.motionScheme]'s fast spatial spring.
 * Reads animation state strictly inside [graphicsLayer] so pressing causes zero recompositions.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.fogExpressivePressScale(
  interactionSource: InteractionSource,
  pressedScale: Float = 0.94f,
): Modifier = composed {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scaleState = animateFloatAsState(
    targetValue = if (isPressed) pressedScale else 1f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "fog_expressive_press_scale",
  )
  graphicsLayer {
    val s = scaleState.value
    scaleX = s
    scaleY = s
  }
}

/**
 * Computes outer/inner corner geometry for connected expressive button groups.
 */
fun fogConnectedSegmentShape(
  index: Int,
  count: Int,
  outerRadius: Dp = FogRadii.Pill,
  innerRadius: Dp = EXPRESSIVE_SEGMENT_INNER_RADIUS,
): RoundedCornerShape = when {
  count <= 1 -> RoundedCornerShape(outerRadius)
  index == 0 -> RoundedCornerShape(
    topStart = outerRadius,
    bottomStart = outerRadius,
    topEnd = innerRadius,
    bottomEnd = innerRadius,
  )
  index == count - 1 -> RoundedCornerShape(
    topStart = innerRadius,
    bottomStart = innerRadius,
    topEnd = outerRadius,
    bottomEnd = outerRadius,
  )
  else -> RoundedCornerShape(innerRadius)
}

@Composable
private fun expressiveColors(
  tone: ExpressiveTone,
  selected: Boolean,
  enabled: Boolean,
): Pair<Color, Color> {
  val scheme = MaterialTheme.colorScheme
  val (container, content) = when (tone) {
    ExpressiveTone.Primary -> {
      if (selected) scheme.primary to scheme.onPrimary
      else scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    ExpressiveTone.Secondary -> {
      if (selected) scheme.primaryContainer to scheme.onPrimaryContainer
      else scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    ExpressiveTone.TertiaryHdr -> {
      if (selected) scheme.tertiaryContainer to scheme.onTertiaryContainer
      else scheme.surfaceContainerHigh to scheme.onSurface
    }
    ExpressiveTone.Neutral -> {
      if (selected) scheme.primaryContainer to scheme.onPrimaryContainer
      else scheme.surfaceContainerHigh to scheme.onSurfaceVariant
    }
    ExpressiveTone.Destructive -> {
      scheme.errorContainer to scheme.onErrorContainer
    }
  }
  return if (enabled) {
    container to content
  } else {
    container.copy(alpha = FogAlpha.DisabledContent) to content.copy(alpha = FogAlpha.DisabledContent)
  }
}

/**
 * Borderless tonal Material 3 Expressive chip that morphs corner radius from pill (`24dp`) to
 * rounded-square (`8dp`) when selected, while keeping a `48dp` interactive touch target and tactile
 * spring press scale.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  leadingIcon: ImageVector? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  tone: ExpressiveTone = ExpressiveTone.Secondary,
  enabled: Boolean = true,
  visualHeight: Dp = FogDimensions.CompactSliderHeight,
  useTabularNumbers: Boolean = false,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme
  val (targetContainer, targetContent) = expressiveColors(tone = tone, selected = selected, enabled = enabled)

  val cornerRadius by animateDpAsState(
    targetValue = when {
      isPressed -> FogRadii.Chip
      selected -> FogRadii.ChipSelected
      else -> FogRadii.Pill
    },
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "morph_chip_corner",
  )
  val containerColor by animateColorAsState(
    targetValue = targetContainer,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "morph_chip_container",
  )
  val contentColor by animateColorAsState(
    targetValue = targetContent,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "morph_chip_content",
  )

  val shape = RoundedCornerShape(cornerRadius)
  val baseStyle = MaterialTheme.typography.labelMedium
  val textStyle = if (useTabularNumbers) {
    baseStyle.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold)
  } else {
    baseStyle.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
  }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.94f)
      .semantics {
        role = Role.Button
        this.selected = selected
      }
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
        onLongClick = onLongClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier
        .height(visualHeight)
        .clip(shape)
        .background(containerColor)
        .padding(horizontal = FogSpacing.Medium),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall, Alignment.CenterHorizontally),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(FogDimensions.IconSmall),
        )
      }
      Text(
        text = label,
        color = contentColor,
        style = textStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (trailingIcon != null) {
        trailingIcon()
      }
    }
  }
}

/**
 * Compact expressive tonal quick-action tile (icon over concise label) with corner morph and
 * tactile spring press scale for sheets such as [MoreSheet].
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveActionTile(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  selected: Boolean = false,
  tone: ExpressiveTone = ExpressiveTone.Secondary,
  enabled: Boolean = true,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme
  val (targetContainer, targetContent) = expressiveColors(tone = tone, selected = selected, enabled = enabled)

  val cornerRadius by animateDpAsState(
    targetValue = when {
      isPressed -> FogRadii.Chip
      selected -> FogRadii.CardCompact
      else -> FogRadii.PanelCard
    },
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "action_tile_corner",
  )
  val containerColor by animateColorAsState(
    targetValue = targetContainer,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "action_tile_container",
  )
  val contentColor by animateColorAsState(
    targetValue = targetContent,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "action_tile_content",
  )
  val shape = RoundedCornerShape(cornerRadius)

  Column(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minWidth = FogSpacing.Hero, minHeight = EXPRESSIVE_TILE_HEIGHT)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.93f)
      .clip(shape)
      .background(containerColor)
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Small),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall, Alignment.CenterVertically),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = contentColor,
      modifier = Modifier.size(FogDimensions.IconMedium),
    )
    Text(
      text = label,
      color = contentColor,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Borderless tonal pill action button replacing wireframe `OutlinedButton` and flat `TextButton`
 * actions across FOG's sheets, panels, home screen, and network streams.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTonalPillButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  tone: ExpressiveTone = ExpressiveTone.Primary,
  selected: Boolean = tone == ExpressiveTone.Primary,
  enabled: Boolean = true,
  shape: RoundedCornerShape? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme
  val (targetContainer, targetContent) = expressiveColors(tone = tone, selected = selected, enabled = enabled)

  val animatedCorner by animateDpAsState(
    targetValue = if (isPressed) FogRadii.Chip else FogRadii.Pill,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "pill_button_corner",
  )
  val containerColor by animateColorAsState(
    targetValue = targetContainer,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "pill_button_container",
  )
  val contentColor by animateColorAsState(
    targetValue = targetContent,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "pill_button_content",
  )
  val resolvedShape = shape ?: RoundedCornerShape(animatedCorner)

  Row(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.94f)
      .clip(resolvedShape)
      .background(containerColor)
      .combinedClickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = FogSpacing.Large, vertical = FogSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small, Alignment.CenterHorizontally),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(FogDimensions.IconMedium),
      )
    }
    Text(
      text = label,
      color = contentColor,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Connected morphing circular/pill icon button for expressive headers and close/reset actions.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTonalIconButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  tone: ExpressiveTone = ExpressiveTone.Neutral,
  enabled: Boolean = true,
  iconSize: Dp = FogDimensions.IconMedium,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val motionScheme = MaterialTheme.motionScheme
  val (targetContainer, targetContent) = expressiveColors(tone = tone, selected = selected, enabled = enabled)

  val cornerRadius by animateDpAsState(
    targetValue = when {
      isPressed -> FogRadii.Chip
      selected -> FogRadii.ChipSelected
      else -> FogRadii.Pill
    },
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "tonal_icon_corner",
  )
  val containerColor by animateColorAsState(
    targetValue = targetContainer,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "tonal_icon_container",
  )
  val contentColor by animateColorAsState(
    targetValue = targetContent,
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "tonal_icon_content",
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(FogDimensions.MinTouchTarget)
      .fogExpressivePressScale(interactionSource, pressedScale = 0.90f)
      .combinedClickable(
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = FogDimensions.MinTouchTarget / 2),
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .padding(FogSpacing.XSmall)
        .clip(RoundedCornerShape(cornerRadius))
        .background(containerColor)
        .size(FogDimensions.MinTouchTarget - FogSpacing.Small),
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
}

/**
 * Material 3 Expressive morphing loading indicator wrapper containing the experimental opt-in
 * in a single shared component.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FogLoadingIndicator(
  modifier: Modifier = Modifier,
  contained: Boolean = true,
) {
  if (contained) {
    ContainedLoadingIndicator(modifier = modifier)
  } else {
    LoadingIndicator(modifier = modifier)
  }
}
