package live.mehiz.mpvkt.presentation.custombuttons.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.spacing

@Composable
fun CustomButtonListItem(
  customButton: CustomButtonEntity,
  isPrimary: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onMoveUp: (CustomButtonEntity) -> Unit,
  onMoveDown: (CustomButtonEntity) -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onTogglePrimary: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ElevatedCard(
    shape = FogShapes.Card,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { onRename() }
        .padding(
          start = MaterialTheme.spacing.medium,
          top = MaterialTheme.spacing.medium,
          end = MaterialTheme.spacing.medium,
        ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(imageVector = Icons.Outlined.Code, contentDescription = null)
      Text(
        text = customButton.title,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .weight(1f)
          .padding(start = MaterialTheme.spacing.medium),
      )
    }
    Text(
      text = customButton.content,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
      maxLines = 3,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .padding(
          top = MaterialTheme.spacing.smaller,
          start = MaterialTheme.spacing.medium,
        ),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = { onMoveUp(customButton) },
        enabled = canMoveUp,
      ) {
        Icon(imageVector = Icons.Outlined.ArrowDropUp, contentDescription = stringResource(R.string.generic_move_up))
      }
      IconButton(
        onClick = { onMoveDown(customButton) },
        enabled = canMoveDown,
      ) {
        Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = stringResource(R.string.generic_move_down))
      }
      Spacer(modifier = Modifier.weight(1f))

      val starColor = FogColors.FavoriteAccent
      val starImage = if (isPrimary) Icons.Outlined.Star else Icons.Outlined.StarOutline
      IconButton(onClick = onTogglePrimary) {
        Icon(
          imageVector = starImage,
          tint = starColor,
          contentDescription = stringResource(R.string.player_sheets_sub_delay_subtitle_type_primary),
        )
      }
      IconButton(onClick = onRename) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = stringResource(id = R.string.pref_custom_button_edit_button),
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = stringResource(id = R.string.pref_custom_button_delete_button),
        )
      }
    }
  }
}
