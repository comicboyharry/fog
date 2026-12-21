package live.mehiz.mpvkt.ui.player.controls

import android.annotation.SuppressLint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import live.mehiz.mpvkt.ui.theme.FogDimensions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.ui.player.controls.components.ControlsButton
import live.mehiz.mpvkt.ui.theme.spacing

@OptIn(ExperimentalFoundationApi::class)
@SuppressLint("NewApi")
@Composable
fun BottomRightPlayerControls(
  customButton: CustomButtonEntity?,
  customButtonTitle: String,
  isPipAvailable: Boolean,
  onCustomButtonClick: () -> Unit,
  onCustomButtonLongClick: () -> Unit,
  onAspectClick: () -> Unit,
  onPipClick: () -> Unit,
  modifier: Modifier = Modifier,
  showFrameStep: Boolean = false,
  onFrameBackStepClick: () -> Unit = {},
  onFrameStepClick: () -> Unit = {},
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
  ) {
    if (customButton != null) {
      Box(modifier = Modifier.padding(end = MaterialTheme.spacing.extraSmall)) {
        Button(
          onClick = {},
          modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
        ) {
          Text(text = customButtonTitle)
        }
        Box(
          modifier = Modifier
            .matchParentSize()
            .combinedClickable(
              onClick = onCustomButtonClick,
              onLongClick = onCustomButtonLongClick,
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ),
        )
      }
    }

    if (showFrameStep) {
      ControlsButton(
        icon = Icons.Rounded.ChevronLeft,
        title = stringResource(R.string.player_controls_frame_back),
        onClick = onFrameBackStepClick,
      )
      ControlsButton(
        icon = Icons.Rounded.ChevronRight,
        title = stringResource(R.string.player_controls_frame_step),
        onClick = onFrameStepClick,
      )
    }

    if (isPipAvailable) {
      ControlsButton(
        icon = Icons.Default.PictureInPictureAlt,
        onClick = onPipClick,
      )
    }

    ControlsButton(
      icon = Icons.Default.AspectRatio,
      onClick = onAspectClick,
    )
  }
}
