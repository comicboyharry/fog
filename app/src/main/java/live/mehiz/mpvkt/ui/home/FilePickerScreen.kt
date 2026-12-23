package live.mehiz.mpvkt.ui.home

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.github.k1rakishou.fsaf.file.AbstractFile
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.player.audioExtensions
import live.mehiz.mpvkt.ui.player.imageExtensions
import live.mehiz.mpvkt.ui.player.videoExtensions
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import live.mehiz.mpvkt.utils.media.MediaFormatUtils
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
data class FilePickerScreen(val uri: String) : Screen {

  private sealed interface NavigationResult {
    data class Play(val path: String) : NavigationResult
    data class PlayWithSubs(val path: String, val subtitlePaths: List<String>) : NavigationResult
    data class OpenDir(val path: String) : NavigationResult
  }

  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val fileManager = App.graph.fileManager
    val context = LocalContext.current
    val subtitlesPreferences = App.graph.subtitlesPreferences
    val coroutineScope = rememberCoroutineScope()
    var isNavigating by remember { mutableStateOf(false) }
    var directoryResolved by remember(uri) { mutableStateOf(false) }
    var directory by remember(uri) { mutableStateOf<AbstractFile?>(null) }
    var directoryName by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
      val resolvedPair = withContext(Dispatchers.IO) {
        try {
          val resolved = fileManager.fromUri(uri.toUri()) ?: return@withContext null
          val name = runCatching { fileManager.getName(resolved) }.getOrNull()?.takeIf { it.isNotBlank() }
          resolved to name
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }
      }
      directory = resolvedPair?.first
      directoryName = resolvedPair?.second
      directoryResolved = true
      if (resolvedPair == null) {
        Toast.makeText(context, R.string.file_picker_resolve_error, Toast.LENGTH_SHORT).show()
        backstack.removeLastOrNull()
      }
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = directoryName ?: stringResource(id = R.string.home_pick_file),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = {
                backstack.removeLastOrNull()
              },
            ) {
              Icon(
                Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.generic_back),
              )
            }
          },
        )
      },
    ) { paddingValues ->
      val currentDirectory = directory
      if (!directoryResolved) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
          contentAlignment = Alignment.Center,
        ) {
          FogLoadingIndicator(contained = true)
        }
        return@Scaffold
      }
      if (currentDirectory == null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        )
        return@Scaffold
      }
      FilePicker(
        directoryKey = uri,
        directory = currentDirectory,
        onNavigate = { newFile ->
          if (isNavigating) return@FilePicker
          isNavigating = true
          coroutineScope.launch {
            val result = try {
              withContext(Dispatchers.IO) {
                if (fileManager.isFile(newFile)) {
                  if (subtitlesPreferences.autoLoadExternal.get()) {
                    val videoNameWithoutExt = fileManager.getName(newFile).substringBeforeLast(".")
                    val subtitleExtensions = setOf("srt", "ass", "ssa", "vtt", "sub")
                    val subtitlePaths = runCatching {
                      fileManager.listFiles(currentDirectory).filter { potentialSubFile ->
                        if (fileManager.isDirectory(potentialSubFile)) {
                          false
                        } else {
                          val subFileName = fileManager.getName(potentialSubFile)
                          val subFileNameWithoutExt = subFileName.substringBeforeLast('.')
                          val subFileExt = subFileName.substringAfterLast('.', "").lowercase(Locale.US)
                          // Matching rule: File names have the same prefix and the extension is a subtitle format
                          videoNameWithoutExt.isNotEmpty() &&
                            subFileNameWithoutExt.startsWith(videoNameWithoutExt, ignoreCase = true) &&
                            subFileExt in subtitleExtensions
                        }
                      }.map { it.getFullPath() }
                    }.getOrDefault(emptyList())
                    NavigationResult.PlayWithSubs(newFile.getFullPath(), subtitlePaths)
                  } else {
                    NavigationResult.Play(newFile.getFullPath())
                  }
                } else {
                  NavigationResult.OpenDir(newFile.getFullPath())
                }
              }
            } catch (e: CancellationException) {
              throw e
            } catch (_: Exception) {
              null
            } finally {
              isNavigating = false
            }
            when (result) {
              is NavigationResult.PlayWithSubs -> playFileWithSubtitles(result.path, result.subtitlePaths, context)
              is NavigationResult.Play -> HomeScreen.playFile(result.path, context)
              is NavigationResult.OpenDir -> backstack.add(FilePickerScreen(result.path))
              null -> Toast.makeText(context, R.string.file_picker_resolve_error, Toast.LENGTH_SHORT).show()
            }
          }
        },
        modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues),
      )
    }
  }

  private data class FileEntry(
    val file: AbstractFile,
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    // Date/size labels are formatted once on Dispatchers.IO while building the entry,
    // so rows never run their own LaunchedEffect formatting work.
    val formattedTime: String?,
    val formattedSize: String?,
  )

  @Composable
  fun FilePicker(
    directoryKey: String,
    directory: AbstractFile,
    onNavigate: (AbstractFile) -> Unit,
    modifier: Modifier = Modifier,
  ) {
    val navigator = LocalBackStack.current
    val fileManager = App.graph.fileManager
    var entries by remember(directoryKey) { mutableStateOf<List<FileEntry>>(emptyList()) }
    var isLoading by remember(directoryKey) { mutableStateOf(true) }
    var hasError by remember(directoryKey) { mutableStateOf(false) }
    var reloadTrigger by remember(directoryKey) { mutableIntStateOf(0) }

    LaunchedEffect(directoryKey, directory, reloadTrigger) {
      isLoading = true
      hasError = false
      try {
        entries = withContext(Dispatchers.IO) {
          // SAF child counts require a full listFiles() per directory; skip them entirely
          // instead of paying O(dirs) provider round-trips just to render the listing.
          val dateFormatter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm:ss")
          } else {
            null
          }
          fileManager.listFiles(directory)
            .mapNotNull { file ->
              val name = fileManager.getName(file)
              val isDir = fileManager.isDirectory(file)
              val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
              if (name.startsWith('.') || (!isDir && ext !in Utils.MEDIA_EXTENSIONS)) {
                null
              } else {
                file to Triple(name, isDir, file.getFullPath())
              }
            }
            .sortedWith(
              compareBy<Pair<AbstractFile, Triple<String, Boolean, String>>> { !it.second.second }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.first },
            )
            .distinctBy { it.second.third }
            .mapIndexed { index, (file, meta) ->
              val (name, isDir, fullPath) = meta
              val lastModified = fileManager.lastModified(file)
              val length = if (isDir) null else fileManager.getLength(file).takeIf { it >= 0L }
              FileEntry(
                file = file,
                name = name,
                path = fullPath.ifBlank { "${index}_$name" },
                isDirectory = isDir,
                formattedTime = if (
                  lastModified > 0L &&
                  dateFormatter != null &&
                  Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ) {
                  runCatching {
                    Instant.ofEpochMilli(lastModified)
                      .atZone(ZoneId.systemDefault())
                      .format(dateFormatter)
                  }.getOrNull()
                } else {
                  null
                },
                formattedSize = length?.let(MediaFormatUtils::formatFileSize)?.takeIf { it.isNotEmpty() },
              )
            }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        entries = emptyList()
        hasError = true
      } finally {
        isLoading = false
      }
    }

    LazyColumn(
      modifier = modifier,
      contentPadding = PaddingValues(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.smaller,
      ),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      item(key = "parent_dir", contentType = "parent_dir") {
        FileListing(
          name = "..",
          isDirectory = true,
          formattedTime = null,
          formattedSize = null,
          isParentRow = true,
          onClick = { navigator.removeLastOrNull() },
        )
      }
      when {
        isLoading -> {
          item(key = "loading", contentType = "loading") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = FogSpacing.Hero),
              contentAlignment = Alignment.Center,
            ) {
              FogLoadingIndicator(contained = true)
            }
          }
        }

        hasError -> {
          item(key = "error", contentType = "error") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MaterialTheme.spacing.large, vertical = FogSpacing.XXLarge),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(FogDimensions.IconHero),
              )
              Text(
                text = stringResource(R.string.file_picker_load_error),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              ExpressiveTonalPillButton(
                label = stringResource(R.string.generic_retry),
                onClick = { reloadTrigger++ },
                tone = ExpressiveTone.Primary,
                selected = true,
              )
            }
          }
        }

        entries.isEmpty() -> {
          item(key = "empty", contentType = "empty") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MaterialTheme.spacing.large, vertical = FogSpacing.XXLarge),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
            ) {
              Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(FogDimensions.IconHero),
              )
              Text(
                text = stringResource(R.string.file_picker_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        else -> {
          items(
            items = entries,
            key = { entry -> entry.path },
            contentType = { entry -> if (entry.isDirectory) "dir" else "file" },
          ) { entry ->
            FileListing(
              name = entry.name,
              isDirectory = entry.isDirectory,
              formattedTime = entry.formattedTime,
              formattedSize = entry.formattedSize,
              onClick = { onNavigate(entry.file) },
            )
          }
        }
      }
    }
  }

  @Composable
  fun FileListing(
    name: String,
    isDirectory: Boolean,
    formattedTime: String?,
    formattedSize: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isParentRow: Boolean = false,
  ) {
    Surface(
      shape = FogShapes.CardCompact,
      color = if (isParentRow) {
        MaterialTheme.colorScheme.surfaceContainerHigh
      } else {
        MaterialTheme.colorScheme.surfaceContainerLow
      },
      modifier = modifier
        .fillMaxWidth()
        .clip(FogShapes.CardCompact)
        .clickable(onClick = onClick),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 64.dp)
          .padding(vertical = MaterialTheme.spacing.smaller, horizontal = MaterialTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = fileIcon(isDirectory = isDirectory, fileExtension = name.substringAfterLast('.')),
          contentDescription = null,
          tint = if (isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = name,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (isDirectory && formattedTime == null) return@Column
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = formattedTime ?: "",
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              style = MaterialTheme.typography.bodySmall.tabularNums(),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (formattedSize != null) {
              Text(
                text = formattedSize,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }

  @Composable
  fun fileIcon(isDirectory: Boolean, fileExtension: String): ImageVector {
    if (isDirectory) return Icons.Filled.Folder
    return when (fileExtension.lowercase(Locale.US)) {
      in videoExtensions -> Icons.Filled.Movie
      in audioExtensions -> Icons.Filled.Audiotrack
      in imageExtensions -> Icons.Filled.Image
      else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }
  }

  fun playFileWithSubtitles(filepath: String, subtitlePaths: List<String>, context: Context) {
    val i = Intent(Intent.ACTION_VIEW, filepath.toUri())
    i.setClass(context, PlayerActivity::class.java)
    if (subtitlePaths.isNotEmpty()) {
      val subtitleUris = subtitlePaths.map { it.toUri() }.toTypedArray()
      i.putExtra("subs", subtitleUris)
      i.putExtra("subs.enable", arrayOf(subtitleUris.first()))
    }
    if (runCatching { context.startActivity(i) }.isFailure) {
      Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
    }
  }
}
