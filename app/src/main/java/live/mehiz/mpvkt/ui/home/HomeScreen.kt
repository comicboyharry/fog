package live.mehiz.mpvkt.ui.home

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.library.MediaLibraryContent
import live.mehiz.mpvkt.ui.network.NetworkStreamsScreen
import live.mehiz.mpvkt.ui.network.isStreamUrlValid
import live.mehiz.mpvkt.ui.network.playNetworkStream
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.preferences.PreferencesScreen
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.fogAtmosphericWash
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.utils.LocalBackStack

private enum class HomeTab {
  Library,
  Browse,
  Stream,
}

@Serializable
object HomeScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val fileManager = remember { App.graph.fileManager }
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Library) }

    val documentPicker = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      playFile(uri.toString(), context)
    }

    val directoryPicker = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      // Persist read access (mpv-android MIT audit) so the tree stays readable after reboot.
      coroutineScope.launch {
        val fullPath = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.takePersistableUriPermission(
              uri,
              Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
          }
          runCatching { fileManager.fromUri(uri)?.getFullPath() }.getOrNull()
        }
        if (fullPath == null) {
          Toast.makeText(context, R.string.file_picker_resolve_error, Toast.LENGTH_SHORT).show()
          return@launch
        }
        backstack.add(FilePickerScreen(fullPath))
      }
    }

    fun launchDocumentPicker() {
      val failed = runCatching { documentPicker.launch(arrayOf("*/*")) }.isFailure
      if (failed) {
        Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
      }
    }

    fun launchDirectoryPicker() {
      val failed = runCatching { directoryPicker.launch(null) }.isFailure
      if (failed) {
        Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
      }
    }

    val isAmoled = MaterialTheme.colorScheme.background == FogColors.AmoledBackground

    Scaffold(
      topBar = {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .fogAtmosphericWash(isAmoled = isAmoled),
        ) {
          TopAppBar(
            title = {
              Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              )
            },
            navigationIcon = {
              Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(FogDimensions.MinTouchTarget),
              )
            },
            actions = {
              IconButton(onClick = { backstack.add(PreferencesScreen) }) {
                Icon(
                  imageVector = Icons.Default.Settings,
                  contentDescription = stringResource(R.string.pref_preferences),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        }
      },
      bottomBar = {
        NavigationBar {
          HomeTab.entries.forEach { tab ->
            NavigationBarItem(
              selected = selectedTab == tab,
              onClick = { selectedTab = tab },
              icon = {
                Icon(
                  imageVector = when (tab) {
                    HomeTab.Library -> Icons.Rounded.VideoLibrary
                    HomeTab.Browse -> Icons.Rounded.FolderOpen
                    HomeTab.Stream -> Icons.Rounded.Link
                  },
                  contentDescription = null,
                )
              },
              label = {
                Text(
                  text = stringResource(
                    when (tab) {
                      HomeTab.Library -> R.string.home_tab_library
                      HomeTab.Browse -> R.string.home_tab_browse
                      HomeTab.Stream -> R.string.home_tab_stream
                    },
                  ),
                )
              },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.secondary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
              ),
            )
          }
        }
      },
    ) { padding ->
      when (selectedTab) {
        HomeTab.Library -> {
          MediaLibraryContent(
            onPickFileClick = { launchDocumentPicker() },
            onOpenFolderPickerClick = { launchDirectoryPicker() },
            onStreamUrlClick = { selectedTab = HomeTab.Stream },
            modifier = Modifier
              .fillMaxSize()
              .padding(padding),
          )
        }

        HomeTab.Browse -> {
          BrowseTabContent(
            onPickFile = { launchDocumentPicker() },
            onOpenFolder = { launchDirectoryPicker() },
            modifier = Modifier
              .fillMaxSize()
              .padding(padding),
          )
        }

        HomeTab.Stream -> {
          StreamTabContent(
            onPlayUrl = { url -> playNetworkStream(context, url) },
            onOpenNetworkStreams = { backstack.add(NetworkStreamsScreen) },
            modifier = Modifier
              .fillMaxSize()
              .padding(padding),
          )
        }
      }
    }
  }

  fun playFile(filepath: String, context: Context) {
    val i = Intent(Intent.ACTION_VIEW, filepath.toUri())
    i.setClass(context, PlayerActivity::class.java)
    if (runCatching { context.startActivity(i) }.isFailure) {
      Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
    }
  }
}

@Composable
private fun BrowseTabContent(
  onPickFile: () -> Unit,
  onOpenFolder: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(MaterialTheme.spacing.medium),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = FogSpacing.XSmall, vertical = FogSpacing.XSmall),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      Text(
        text = stringResource(R.string.home_browse_title),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.home_browse_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.height(FogSpacing.XSmall))

    BrowseActionCard(
      icon = Icons.Rounded.FileOpen,
      title = stringResource(R.string.home_pick_file),
      subtitle = stringResource(R.string.home_browse_pick_file_summary),
      onClick = onPickFile,
    )

    BrowseActionCard(
      icon = Icons.Rounded.FolderOpen,
      title = stringResource(R.string.home_open_file_picker),
      subtitle = stringResource(R.string.home_browse_pick_folder_summary),
      onClick = onOpenFolder,
    )
  }
}

@Composable
private fun BrowseActionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    shape = FogShapes.Card,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .fogExpressivePressScale(interactionSource, pressedScale = 0.97f)
      .clip(FogShapes.Card)
      .clickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
      ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(MaterialTheme.spacing.medium),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = FogShapes.CardCompact,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(FogDimensions.MinTouchTarget),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(FogDimensions.IconDefault),
          )
        }
      }
      Spacer(modifier = Modifier.width(MaterialTheme.spacing.medium))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun StreamTabContent(
  onPlayUrl: (String) -> Unit,
  onOpenNetworkStreams: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val uriState = rememberTextFieldState()
  var isUrlValid by remember { mutableStateOf(true) }

  LaunchedEffect(uriState.text) {
    val value = uriState.text.toString().trim()
    isUrlValid = value.isEmpty() || isStreamUrlValid(value)
  }

  Column(
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(MaterialTheme.spacing.medium),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = FogSpacing.XSmall, vertical = FogSpacing.XSmall),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      Text(
        text = stringResource(R.string.home_stream_title),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.home_stream_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Surface(
      shape = FogShapes.Card,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(MaterialTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        OutlinedTextField(
          state = uriState,
          label = { Text(stringResource(R.string.home_url_input_label)) },
          supportingText = {
            Text(
              text = if (isUrlValid) {
                stringResource(R.string.home_stream_protocols_hint)
              } else {
                stringResource(R.string.home_invalid_protocol)
              },
            )
          },
          trailingIcon = {
            when {
              !isUrlValid -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )

              uriState.text.isNotEmpty() -> IconButton(onClick = { uriState.clearText() }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.generic_clear),
                )
              }
            }
          },
          isError = !isUrlValid,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
        ) {
          ExpressiveTonalPillButton(
            label = stringResource(android.R.string.paste),
            icon = Icons.Rounded.ContentPaste,
            onClick = {
              val clipText = runCatching {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = clipboard?.primaryClip
                clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
              }.getOrNull()
              if (!clipText.isNullOrEmpty()) {
                uriState.setTextAndPlaceCursorAtEnd(clipText)
              } else {
                Toast.makeText(
                  context,
                  context.getString(R.string.stream_clipboard_empty),
                  Toast.LENGTH_SHORT,
                ).show()
              }
            },
            tone = ExpressiveTone.Secondary,
            selected = false,
            shape = fogConnectedSegmentShape(index = 0, count = 2),
            modifier = Modifier.weight(1f),
          )

          ExpressiveTonalPillButton(
            label = stringResource(R.string.home_open_url),
            icon = Icons.Rounded.PlayArrow,
            onClick = { onPlayUrl(uriState.text.toString().trim()) },
            tone = ExpressiveTone.Primary,
            selected = true,
            enabled = uriState.text.isNotBlank() && isUrlValid,
            shape = fogConnectedSegmentShape(index = 1, count = 2),
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    BrowseActionCard(
      icon = Icons.Rounded.Link,
      title = stringResource(R.string.network_streams_title),
      subtitle = stringResource(R.string.home_stream_protocols_hint),
      onClick = onOpenNetworkStreams,
    )
  }
}
