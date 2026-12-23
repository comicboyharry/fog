package live.mehiz.mpvkt.ui.preferences

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.custombuttons.CustomButtonsScreen
import live.mehiz.mpvkt.ui.theme.DarkMode
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogGradients
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.fogAtmosphericWash
import live.mehiz.mpvkt.ui.utils.LocalBackStack

@Serializable
object PreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val appearancePreferences = App.graph.appearancePreferences
    val darkMode by appearancePreferences.darkMode.collectAsState()
    val amoledMode by appearancePreferences.amoledMode.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (darkMode) {
      DarkMode.Dark -> true
      DarkMode.Light -> false
      DarkMode.System -> systemDark
    }
    val isAmoled = isDark && amoledMode

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .fogAtmosphericWash(isAmoled = isAmoled),
    ) {
      Scaffold(
        containerColor = Color.Transparent,
        topBar = {
          TopAppBar(
            title = { Text(text = stringResource(R.string.pref_preferences)) },
            navigationIcon = {
              IconButton(onClick = backstack::removeLastOrNull) {
                Icon(
                  Icons.AutoMirrored.Outlined.ArrowBack,
                  contentDescription = stringResource(R.string.generic_back),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        },
      ) { padding ->
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding),
          contentPadding = PaddingValues(
            start = FogSpacing.Large,
            end = FogSpacing.Large,
            top = FogSpacing.Small,
            bottom = FogSpacing.XLarge,
          ),
          verticalArrangement = Arrangement.spacedBy(FogSpacing.Large),
        ) {
          item(key = "group_experience") {
            FogSettingsGroupCard {
              FogSettingsRow(
                title = stringResource(id = R.string.pref_appearance_title),
                summary = stringResource(id = R.string.pref_appearance_summary),
                icon = Icons.Outlined.Palette,
                onClick = { backstack.add(AppearancePreferencesScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(id = R.string.pref_player),
                summary = stringResource(id = R.string.pref_player_summary),
                icon = Icons.Outlined.PlayCircle,
                onClick = { backstack.add(PlayerPreferencesScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(id = R.string.pref_gesture),
                summary = stringResource(id = R.string.pref_gesture_summary),
                icon = Icons.Outlined.Gesture,
                onClick = { backstack.add(GesturePreferencesScreen) },
              )
            }
          }
          item(key = "group_engine") {
            FogSettingsGroupCard {
              FogSettingsRow(
                title = stringResource(id = R.string.pref_decoder),
                summary = stringResource(id = R.string.pref_decoder_summary),
                icon = Icons.Outlined.Memory,
                onClick = { backstack.add(DecoderPreferencesScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(id = R.string.pref_subtitles),
                summary = stringResource(id = R.string.pref_subtitles_summary),
                icon = Icons.Outlined.Subtitles,
                onClick = { backstack.add(SubtitlesPreferencesScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(id = R.string.pref_audio),
                summary = stringResource(id = R.string.pref_audio_summary),
                icon = Icons.Outlined.Audiotrack,
                onClick = { backstack.add(AudioPreferencesScreen) },
              )
            }
          }
          item(key = "group_system") {
            FogSettingsGroupCard {
              FogSettingsRow(
                title = stringResource(id = R.string.pref_custom_buttons_title),
                summary = stringResource(id = R.string.pref_custom_buttons_summary),
                icon = Icons.Outlined.Terminal,
                onClick = { backstack.add(CustomButtonsScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(R.string.pref_advanced),
                summary = stringResource(id = R.string.pref_advanced_summary),
                icon = Icons.Outlined.Code,
                onClick = { backstack.add(AdvancedPreferencesScreen) },
              )
              FogSettingsDivider()
              FogSettingsRow(
                title = stringResource(id = R.string.pref_about_title),
                summary = stringResource(id = R.string.pref_about_summary),
                icon = Icons.Outlined.Info,
                onClick = { backstack.add(AboutScreen) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun FogSettingsGroupCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val onSurface = MaterialTheme.colorScheme.onSurface
  val sheenBrush = remember(onSurface) { FogGradients.cardSurfaceSheen(onSurface) }
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = FogShapes.Card,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      width = FogDimensions.HairlineBorder,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(brush = sheenBrush),
      content = content,
    )
  }
}

@Composable
internal fun FogSettingsDivider() {
  HorizontalDivider(
    modifier = Modifier.padding(horizontal = FogSpacing.Large),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
  )
}

@Composable
internal fun FogSettingsRow(
  title: String,
  modifier: Modifier = Modifier,
  summary: String? = null,
  summaryStyle: TextStyle = MaterialTheme.typography.bodyMedium,
  icon: ImageVector? = null,
  showChevron: Boolean = true,
  onClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 64.dp)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = FogSpacing.Large, vertical = FogSpacing.Medium),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Surface(
        modifier = Modifier.size(40.dp),
        shape = FogShapes.Chip,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(FogDimensions.IconMedium),
          )
        }
      }
      Spacer(modifier = Modifier.width(FogSpacing.Medium))
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!summary.isNullOrBlank()) {
        Text(
          text = summary,
          style = summaryStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (showChevron && onClick != null) {
      Spacer(modifier = Modifier.width(FogSpacing.Small))
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
      )
    }
  }
}
