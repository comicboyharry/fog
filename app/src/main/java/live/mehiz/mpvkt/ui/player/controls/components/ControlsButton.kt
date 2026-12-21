package live.mehiz.mpvkt.ui.player.controls.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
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
import androidx.compose.ui.graphics.Color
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
  borderColor: Color? = FogColors.PlayerBorder,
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
      FogColors.PlayerChipContainer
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
