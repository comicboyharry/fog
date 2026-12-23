package live.mehiz.mpvkt.ui.preferences

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import compose.icons.SimpleIcons
import compose.icons.simpleicons.Github
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.BuildConfig
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.presentation.crash.CrashActivity.Companion.collectDeviceInfo
import live.mehiz.mpvkt.ui.theme.DarkMode
import live.mehiz.mpvkt.ui.theme.FogDecorativeShapes
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogGradients
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.fogAtmosphericWash
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import live.mehiz.mpvkt.ui.utils.LocalBackStack

private val AboutEmblemContainerColor = Color(0xFFFAF0FC)

@Serializable
object AboutScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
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
    val heroBrush = remember(isDark) { FogGradients.brandHeroBrush(isDark) }
    val emblemShape = FogDecorativeShapes.cookie9Sided()
    val formattedVersion = stringResource(
      id = R.string.pref_about_app_version_formatted,
      BuildConfig.BUILD_TYPE.replaceFirstChar { it.uppercaseChar() },
      BuildConfig.VERSION_NAME,
    )
    val copyDeviceInfo = {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      if (clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("FOG device info", collectDeviceInfo()))
        Toast.makeText(context, R.string.about_version_copied, Toast.LENGTH_SHORT).show()
      }
    }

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
            title = { Text(text = stringResource(id = R.string.pref_about_title)) },
            navigationIcon = {
              IconButton(onClick = backstack::removeLastOrNull) {
                Icon(
                  imageVector = Icons.AutoMirrored.Default.ArrowBack,
                  contentDescription = stringResource(R.string.generic_back),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        },
      ) { paddingValues ->
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(
              start = FogSpacing.Large,
              end = FogSpacing.Large,
              top = FogSpacing.Small,
              bottom = FogSpacing.XLarge,
            ),
          verticalArrangement = Arrangement.spacedBy(FogSpacing.Large),
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = FogShapes.HeroContainer,
            color = Color.Transparent,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(brush = heroBrush)
                .padding(vertical = FogSpacing.XLarge, horizontal = FogSpacing.Large),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(FogSpacing.Medium),
              ) {
                Surface(
                  modifier = Modifier.size(96.dp),
                  shape = emblemShape,
                  color = AboutEmblemContainerColor,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Image(
                      painter = painterResource(id = R.drawable.ic_launcher_foreground),
                      contentDescription = null,
                      modifier = Modifier.size(84.dp),
                    )
                  }
                }
                Text(
                  text = stringResource(id = R.string.app_name),
                  style = MaterialTheme.typography.headlineMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Surface(
                  onClick = copyDeviceInfo,
                  shape = FogShapes.PillFull,
                  color = Color.White.copy(alpha = 0.18f),
                ) {
                  Text(
                    text = formattedVersion,
                    style = MaterialTheme.typography.labelLarge.tabularSemiBold(),
                    color = Color.White,
                    modifier = Modifier.padding(
                      horizontal = FogSpacing.Large,
                      vertical = FogSpacing.XSmall,
                    ),
                  )
                }
              }
            }
          }

          FogSettingsGroupCard {
            FogSettingsRow(
              title = stringResource(id = R.string.pref_about_app_version),
              summary = formattedVersion,
              summaryStyle = MaterialTheme.typography.bodyMedium.tabularSemiBold(),
              icon = Icons.Outlined.Info,
              showChevron = false,
              onClick = copyDeviceInfo,
            )
            FogSettingsDivider()
            FogSettingsRow(
              title = stringResource(id = R.string.pref_about_oss_libraries),
              icon = Icons.Outlined.Description,
              onClick = { backstack.add(LibrariesScreen) },
            )
            FogSettingsDivider()
            FogSettingsRow(
              title = stringResource(id = R.string.pref_about_privacy_policy),
              summary = stringResource(id = R.string.about_privacy_summary),
              icon = Icons.Outlined.Shield,
              showChevron = false,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledTonalButton(
              onClick = {
                context.openUrlSafely(context.getString(R.string.github_repo_url))
              },
              shape = FogShapes.PillFull,
            ) {
              Icon(
                imageVector = SimpleIcons.Github,
                contentDescription = null,
                modifier = Modifier.size(FogDimensions.IconMedium),
              )
              Spacer(modifier = Modifier.width(FogSpacing.Small))
              Text(text = stringResource(id = R.string.about_github))
            }
          }
        }
      }
    }
  }
}

private fun Context.openUrlSafely(url: String) {
  runCatching {
    startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
  }.onFailure {
    Toast.makeText(this, R.string.toast_open_link_failed, Toast.LENGTH_SHORT).show()
  }
}

@Serializable
object LibrariesScreen : Screen {
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(text = stringResource(R.string.pref_about_oss_libraries)) },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                imageVector = Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.generic_back),
              )
            }
          },
        )
      },
    ) { paddingValues ->
      val libraries by produceLibraries(R.raw.aboutlibraries)
      LibrariesContainer(
        libraries = libraries,
        modifier = Modifier.padding(paddingValues),
      )
    }
  }
}
