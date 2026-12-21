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
import live.mehiz.mpvkt.ui.theme.spacing

private val UNCHECKED_CORNER_RADIUS = 24.dp
private val CHECKED_CORNER_RADIUS = 10.dp

@Suppress("ModifierClickableOrder")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  title: String? = null,
  color: Color = Color.White,
) {
  val interactionSource = remember { MutableInteractionSource() }

  val clickEvent = LocalPlayerButtonsClickEvent.current
  Box(
    modifier = modifier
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
      .padding(MaterialTheme.spacing.small),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      icon,
      title,
      tint = color,
      modifier = Modifier.size(22.dp),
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
  color: Color = Color.White,
) {
  val interactionSource = remember { MutableInteractionSource() }

  val clickEvent = LocalPlayerButtonsClickEvent.current
  Box(
    modifier = modifier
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
      .padding(horizontal = MaterialTheme.spacing.small, vertical = MaterialTheme.spacing.smaller),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text,
      color = color,
      style = MaterialTheme.typography.bodyMedium,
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
 * when checked using [MaterialTheme.motionScheme]'s fast spatial spring spec.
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
  iconSize: Dp = 22.dp,
  checkedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  uncheckedContainerColor: Color = Color.White.copy(alpha = 0.14f),
  checkedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  uncheckedContentColor: Color = Color.White,
  uncheckedCornerRadius: Dp = UNCHECKED_CORNER_RADIUS,
  checkedCornerRadius: Dp = CHECKED_CORNER_RADIUS,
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
      .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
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
        horizontal = if (label != null) MaterialTheme.spacing.small else 10.dp,
        vertical = MaterialTheme.spacing.smaller,
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall, Alignment.CenterHorizontally),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = contentColor.copy(alpha = if (enabled) 1f else 0.45f),
      modifier = Modifier.size(iconSize),
    )
    if (label != null) {
      Text(
        text = label,
        color = contentColor.copy(alpha = if (enabled) 1f else 0.45f),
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
  borderColor: Color? = Color.White.copy(alpha = 0.16f),
) {
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val interactionSource = remember { MutableInteractionSource() }
  val motionScheme = MaterialTheme.motionScheme

  val cornerRadius by animateDpAsState(
    targetValue = if (selected) CHECKED_CORNER_RADIUS else UNCHECKED_CORNER_RADIUS,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "expressive_chip_corner",
  )
  val resolvedContainer by animateColorAsState(
    targetValue = containerColor ?: if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
    } else {
      Color.Black.copy(alpha = 0.48f)
    },
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "expressive_chip_container",
  )
  val resolvedContent by animateColorAsState(
    targetValue = contentColor ?: if (selected) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      Color.White
    },
    animationSpec = motionScheme.fastEffectsSpec(),
    label = "expressive_chip_content",
  )

  val shape = RoundedCornerShape(cornerRadius)
  val baseModifier = modifier
    .clip(shape)
    .background(resolvedContainer)
    .then(
      if (borderColor != null) {
        Modifier.border(BorderStroke(1.dp, borderColor), shape)
      } else {
        Modifier
      },
    )
    .then(
      if (onClick != null) {
        Modifier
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
          )
          .indication(interactionSource, ripple())
      } else {
        Modifier
      },
    )
    .padding(horizontal = MaterialTheme.spacing.small, vertical = 6.dp)

  Row(
    modifier = baseModifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = resolvedContent,
        modifier = Modifier.size(16.dp),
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

@Preview
@Composable
private fun PreviewControlsButton() {
  ControlsButton(
    Icons.Default.CatchingPokemon,
    onClick = {},
  )
}
