package live.mehiz.mpvkt.ui.home

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.github.k1rakishou.fsaf.file.AbstractFile
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.player.audioExtensions
import live.mehiz.mpvkt.ui.player.imageExtensions
import live.mehiz.mpvkt.ui.player.videoExtensions
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.utils.FilesComparator
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import java.lang.Long.signum
import java.text.StringCharacterIterator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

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
    val directory = remember(uri) { fileManager.fromUri(uri.toUri()) }
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(text = stringResource(id = R.string.home_pick_file)) },
          navigationIcon = {
            IconButton(
              onClick = {
                backstack.removeAll { it is FilePickerScreen }
              },
            ) {
              Icon(Icons.AutoMirrored.Default.ArrowBack, null)
            }
          },
        )
      },
    ) { paddingValues ->
      if (directory == null) {
        LaunchedEffect(uri) {
          backstack.removeLastOrNull()
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        )
        return@Scaffold
      }
      FilePicker(
        directory = directory,
        onNavigate = { newFile ->
          coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
              if (fileManager.isFile(newFile)) {
                if (subtitlesPreferences.autoLoadExternal.get()) {
                  val videoNameWithoutExt = fileManager.getName(newFile).substringBeforeLast(".")
                  val parentDir = fileManager.fromUri(uri.toUri())
                  val subtitleExtensions = setOf("srt", "ass", "ssa", "vtt", "sub")
                  val subtitlePaths = if (parentDir != null) {
                    fileManager.listFiles(parentDir).filter { potentialSubFile ->
                      if (fileManager.isDirectory(potentialSubFile)) {
                        false
                      } else {
                        val subFileName = fileManager.getName(potentialSubFile)
                        val subFileNameWithoutExt = subFileName.substringBeforeLast('.')
                        val subFileExt = subFileName.substringAfterLast('.').lowercase()
                        // Matching rule: File names have the same prefix and the extension is a subtitle format
                        subFileNameWithoutExt.startsWith(videoNameWithoutExt) && subFileExt in subtitleExtensions
                      }
                    }.map { it.getFullPath() }
                  } else {
                    emptyList()
                  }
                  NavigationResult.PlayWithSubs(newFile.getFullPath(), subtitlePaths)
                } else {
                  NavigationResult.Play(newFile.getFullPath())
                }
              } else {
                NavigationResult.OpenDir(newFile.getFullPath())
              }
            }
            when (result) {
              is NavigationResult.PlayWithSubs -> playFileWithSubtitles(result.path, result.subtitlePaths, context)
              is NavigationResult.Play -> HomeScreen.playFile(result.path, context)
              is NavigationResult.OpenDir -> backstack.add(FilePickerScreen(result.path))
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
  fun FilePicker(directory: AbstractFile, onNavigate: (AbstractFile) -> Unit, modifier: Modifier = Modifier) {
    val navigator = LocalBackStack.current
    val fileManager = App.graph.fileManager
    var entries by remember(directory) { mutableStateOf<List<FileEntry>>(emptyList()) }

    LaunchedEffect(directory) {
      entries = withContext(Dispatchers.IO) {
        // SAF child counts require a full listFiles() per directory; skip them entirely
        // instead of paying O(dirs) provider round-trips just to render the listing.
        val dateFormatter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm:ss")
        } else {
          null
        }
        fileManager.listFiles(directory)
          .filterNot {
            (!Utils.MEDIA_EXTENSIONS.contains(fileManager.getName(it).substringAfterLast('.')) &&
              fileManager.isFile(it)) || fileManager.getName(it).startsWith('.')
          }
          .sortedWith(FilesComparator(fileManager))
          .map { file ->
            val isDir = fileManager.isDirectory(file)
            val lastModified = fileManager.lastModified(file)
            val length = if (isDir) null else fileManager.getLength(file)
            FileEntry(
              file = file,
              name = fileManager.getName(file),
              path = file.getFullPath(),
              isDirectory = isDir,
              formattedTime = if (dateFormatter != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Instant.ofEpochMilli(lastModified)
                  .atZone(ZoneId.systemDefault())
                  .format(dateFormatter)
              } else {
                null
              },
              formattedSize = length?.asHumanReadableByteCountBin(),
            )
          }
      }
    }

    LazyColumn(modifier) {
      item(key = "parent_dir", contentType = "parent_dir") {
        FileListing(
          name = "..",
          isDirectory = true,
          formattedTime = null,
          formattedSize = null,
          onClick = { navigator.removeLastOrNull() },
          modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
      }
      itemsIndexed(
        items = entries,
        key = { _, entry -> entry.path },
        contentType = { _, entry -> if (entry.isDirectory) "dir" else "file" },
      ) { index, entry ->
        FileListing(
          name = entry.name,
          isDirectory = entry.isDirectory,
          formattedTime = entry.formattedTime,
          formattedSize = entry.formattedSize,
          modifier = Modifier.background(
            if (index % 2 == 1) {
              MaterialTheme.colorScheme.surfaceContainerLow
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
          ),
          onClick = { onNavigate(entry.file) },
        )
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
  ) {
    Row(
      modifier = modifier
        .clickable(onClick = onClick)
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .padding(vertical = MaterialTheme.spacing.smaller, horizontal = MaterialTheme.spacing.medium),
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = fileIcon(isDirectory = isDirectory, fileExtension = name.substringAfterLast('.')),
        contentDescription = null,
      )
      Column {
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

  @Composable
  fun fileIcon(isDirectory: Boolean, fileExtension: String): ImageVector {
    if (isDirectory) return Icons.Filled.Folder
    return when (fileExtension) {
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
    context.startActivity(i)
  }

  private fun Long.asHumanReadableByteCountBin(): String {
    val absB = if (this == Long.MIN_VALUE) Long.MAX_VALUE else abs(this)
    if (absB < 1024) return "$this B"
    var value = absB
    val units = StringCharacterIterator("KMGTPE")
    var i = 40
    while (i >= 0 && absB > 0xfffccccccccccccL shr i) {
      value = value shr 10
      units.next()
      i -= 10
    }
    value *= signum(this)
    return String.format(
      locale = java.util.Locale.US,
      format = "%.1f %ciB",
      value / 1024.0,
      units.current(),
    )
  }
}
