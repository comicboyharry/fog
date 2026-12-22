package live.mehiz.mpvkt.presentation.components

import android.annotation.SuppressLint
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.spacing

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("UnrememberedMutableState")
@Composable
fun ExpandableCard(
  isExpanded: Boolean,
  title: @Composable (Boolean) -> Unit,
  onExpand: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  colors: CardColors = CardDefaults.cardColors(),
  shape: Shape = FogShapes.Card,
  border: BorderStroke? = null,
  elevation: CardElevation = CardDefaults.cardElevation(),
  expandContentDescription: String? = null,
  collapseContentDescription: String? = null,
  content: @Composable () -> Unit,
) {
  val motionScheme = MaterialTheme.motionScheme
  val rotationState by animateFloatAsState(
    targetValue = if (isExpanded) 0f else 180f,
    animationSpec = motionScheme.fastSpatialSpec(),
    label = "card_rotation",
  )
  Card(
    modifier = modifier.animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
    colors = colors,
    shape = shape,
    border = border,
    elevation = elevation,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = FogDimensions.MinTouchTarget)
        .clickable(onClick = { onExpand(!isExpanded) })
        .padding(start = MaterialTheme.spacing.medium, end = MaterialTheme.spacing.extraSmall),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      title(isExpanded)
      Spacer(Modifier.weight(1f))
      IconButton(
        modifier = Modifier.graphicsLayer { rotationZ = rotationState },
        onClick = { onExpand(!isExpanded) },
      ) {
        Icon(
          Icons.Default.ArrowDropDown,
          contentDescription = if (isExpanded) {
            collapseContentDescription ?: stringResource(R.string.generic_collapse)
          } else {
            expandContentDescription ?: stringResource(R.string.generic_expand)
          },
        )
      }
    }
    Box(Modifier.animateContentSize(animationSpec = motionScheme.defaultSpatialSpec())) {
      if (isExpanded) content()
    }
  }
}

@Composable
@Preview
private fun PreviewExpandableCard() {
  var isExpanded by remember { mutableStateOf(true) }

  ExpandableCard(
    isExpanded,
    title = { Text("Hello World") },
    content = { Text("Sample content") },
    onExpand = { isExpanded = it },
  )
}
