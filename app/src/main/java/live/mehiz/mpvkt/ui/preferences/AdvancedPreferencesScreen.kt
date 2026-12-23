package live.mehiz.mpvkt.ui.preferences

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.util.fastJoinToString
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.presentation.components.ConfirmDialog
import live.mehiz.mpvkt.presentation.crash.CrashActivity
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference
import me.zhanghai.compose.preference.TextFieldPreference
import me.zhanghai.compose.preference.TwoTargetIconButtonPreference
import java.io.File
import kotlin.io.path.deleteIfExists
import kotlin.io.path.outputStream
import kotlin.io.path.readLines

@Serializable
object AdvancedPreferencesScreen : Screen {
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backStack = LocalBackStack.current
    val preferences = App.graph.advancedPreferences
    val fileManager = App.graph.fileManager
    val scope = rememberCoroutineScope()
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(stringResource(R.string.pref_advanced))
          },
          navigationIcon = {
            IconButton(onClick = backStack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.generic_back),
              )
            }
          },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        val locationPicker = rememberLauncherForActivityResult(
          ActivityResultContracts.OpenDocumentTree(),
        ) { uri ->
          if (uri == null) return@rememberLauncherForActivityResult

          val flags = Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
          runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
          preferences.mpvConfStorageUri.set(uri.toString())
        }
        val mpvConfStorageLocation by preferences.mpvConfStorageUri.collectAsState()
        Column(
          Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding),
        ) {
          TwoTargetIconButtonPreference(
            title = { Text(stringResource(R.string.pref_advanced_mpv_conf_storage_location)) },
            summary = {
              if (mpvConfStorageLocation.isNotBlank()) {
                Text(getSimplifiedPathFromUri(mpvConfStorageLocation))
              }
            },
            onClick = {
              runCatching { locationPicker.launch(null) }
                .onFailure {
                  Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
                }
            },
            iconButtonIcon = {
              Icon(
                Icons.Default.Clear,
                contentDescription = stringResource(R.string.generic_clear),
              )
            },
            onIconButtonClick = { preferences.mpvConfStorageUri.delete() },
            iconButtonEnabled = mpvConfStorageLocation.isNotBlank(),
          )
          var mpvConf by remember { mutableStateOf(preferences.mpvConf.get()) }
          LaunchedEffect(mpvConfStorageLocation) {
            if (mpvConfStorageLocation.isBlank()) return@LaunchedEffect
            val loaded = withContext(Dispatchers.IO) {
              val tempFile = kotlin.io.path.createTempFile()
              try {
                runCatching {
                  val uri = DocumentFile.fromTreeUri(
                    context,
                    mpvConfStorageLocation.toUri(),
                  )?.findFile("mpv.conf")?.uri ?: return@runCatching null
                  context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { out -> input.copyTo(out) }
                  } ?: return@runCatching null
                  tempFile.readLines().fastJoinToString("\n")
                }.getOrNull()
              } finally {
                tempFile.deleteIfExists()
              }
            }
            if (loaded != null) {
              preferences.mpvConf.set(loaded)
              mpvConf = loaded
            }
          }
          TextFieldPreference(
            value = mpvConf,
            onValueChange = { mpvConf = it },
            title = { Text(stringResource(R.string.pref_advanced_mpv_conf)) },
            textField = { value, onValueChange, onOk ->
              OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                minLines = 4,
                maxLines = Int.MAX_VALUE,
                keyboardActions = KeyboardActions(onDone = { onOk() }),
              )
            },
            textToValue = {
              scope.launch(Dispatchers.IO) {
                preferences.mpvConf.set(it)
                runCatching { File(context.filesDir.path, "mpv.conf").writeText(it) }
                if (mpvConfStorageLocation.isNotBlank()) {
                  runCatching {
                    val tree = DocumentFile.fromTreeUri(context, mpvConfStorageLocation.toUri()) ?: return@runCatching
                    val uri = tree.findFile("mpv.conf")?.uri
                      ?: tree.createFile("text/plain", "mpv.conf")?.also { conf ->
                        conf.renameTo("mpv.conf")
                      }?.uri
                      ?: return@runCatching
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                      out.write(it.toByteArray())
                      out.flush()
                    }
                  }
                }
              }
              it
            },
            summary = { if (mpvConf.isNotBlank()) Text(mpvConf.lines()[0]) },
          )
          var inputConf by remember { mutableStateOf(preferences.inputConf.get()) }
          LaunchedEffect(mpvConfStorageLocation) {
            if (mpvConfStorageLocation.isBlank()) return@LaunchedEffect
            val loaded = withContext(Dispatchers.IO) {
              val tempFile = kotlin.io.path.createTempFile()
              try {
                runCatching {
                  val uri = DocumentFile.fromTreeUri(
                    context,
                    mpvConfStorageLocation.toUri(),
                  )?.findFile("input.conf")?.uri ?: return@runCatching null
                  context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { out -> input.copyTo(out) }
                  } ?: return@runCatching null
                  tempFile.readLines().fastJoinToString("\n")
                }.getOrNull()
              } finally {
                tempFile.deleteIfExists()
              }
            }
            if (loaded != null) {
              preferences.inputConf.set(loaded)
              inputConf = loaded
            }
          }
          TextFieldPreference(
            value = inputConf,
            onValueChange = { inputConf = it },
            title = { Text(stringResource(R.string.pref_advanced_input_conf)) },
            textField = { value, onValueChange, onOk ->
              OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                minLines = 4,
                maxLines = Int.MAX_VALUE,
                keyboardActions = KeyboardActions(onDone = { onOk() }),
              )
            },
            textToValue = {
              scope.launch(Dispatchers.IO) {
                preferences.inputConf.set(it)
                runCatching { File(context.filesDir.path, "input.conf").writeText(it) }
                if (mpvConfStorageLocation.isNotBlank()) {
                  runCatching {
                    val tree = DocumentFile.fromTreeUri(context, mpvConfStorageLocation.toUri()) ?: return@runCatching
                    val uri = tree.findFile("input.conf")?.uri
                      ?: tree.createFile("text/plain", "input.conf")?.also { conf ->
                        conf.renameTo("input.conf")
                      }?.uri
                      ?: return@runCatching
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                      out.write(it.toByteArray())
                      out.flush()
                    }
                  }
                }
              }
              it
            },
            summary = { if (inputConf.isNotBlank()) Text(inputConf.lines()[0]) },
          )
          val activity = LocalActivity.current
          Preference(
            title = { Text(stringResource(R.string.pref_advanced_dump_logs_title)) },
            summary = { Text(stringResource(R.string.pref_advanced_dump_logs_summary)) },
            onClick = {
              scope.launch(Dispatchers.IO) {
                val deviceInfo = CrashActivity.collectDeviceInfo()
                val logcat = CrashActivity.collectLogcat()
                val combined = CrashActivity.concatLogs(deviceInfo, null, logcat)
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("FOG logs", combined))
                activity?.let { CrashActivity.shareLogs(deviceInfo, null, logcat, it) }
              }
            },
          )
          val verboseLogging by preferences.verboseLogging.collectAsState()
          SwitchPreference(
            value = verboseLogging,
            onValueChange = preferences.verboseLogging::set,
            title = { Text(stringResource(R.string.pref_advanced_verbose_logging_title)) },
            summary = { Text(stringResource(R.string.pref_advanced_verbose_logging_summary)) },
          )
          var isConfirmDialogShown by remember { mutableStateOf(false) }
          val mpvKtDatabase = App.graph.database
          Preference(
            title = { Text(stringResource(R.string.pref_advanced_clear_playback_history)) },
            onClick = { isConfirmDialogShown = true },
          )
          if (isConfirmDialogShown) {
            ConfirmDialog(
              stringResource(R.string.pref_advanced_clear_playback_history_confirm_title),
              stringResource(R.string.pref_advanced_clear_playback_history_confirm_subtitle),
              onConfirm = {
                isConfirmDialogShown = false
                scope.launch(Dispatchers.IO) {
                  val succeeded = runCatching {
                    mpvKtDatabase.videoDataDao().clearAllPlaybackStates()
                  }.isSuccess
                  withContext(Dispatchers.Main) {
                    val messageRes = if (succeeded) {
                      R.string.pref_advanced_cleared_playback_history
                    } else {
                      R.string.pref_advanced_action_failed
                    }
                    Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
                  }
                }
              },
              onCancel = { isConfirmDialogShown = false },
            )
          }
          Preference(
            title = { Text(text = stringResource(id = R.string.pref_advanced_clear_mpv_conf_cache)) },
            onClick = {
              scope.launch(Dispatchers.IO) {
                val succeeded = runCatching {
                  val targetDir = File(context.filesDir.path)
                  if (!targetDir.exists()) {
                    true
                  } else {
                    fileManager.deleteContent(fileManager.fromPath(targetDir.path))
                    targetDir.listFiles()?.isEmpty() == true
                  }
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                  val messageRes = if (succeeded) {
                    R.string.pref_advanced_cleared_mpv_conf_cache
                  } else {
                    R.string.pref_advanced_action_failed
                  }
                  Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
                }
              }
            },
          )
          Preference(
            title = { Text(text = stringResource(id = R.string.pref_advanced_clear_fonts_cache)) },
            onClick = {
              scope.launch(Dispatchers.IO) {
                val succeeded = runCatching {
                  val targetDir = File(context.cacheDir, "fonts")
                  if (!targetDir.exists()) {
                    true
                  } else {
                    fileManager.deleteContent(fileManager.fromPath(targetDir.path))
                    targetDir.listFiles()?.isEmpty() == true
                  }
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                  val messageRes = if (succeeded) {
                    R.string.pref_advanced_cleared_fonts_cache
                  } else {
                    R.string.pref_advanced_action_failed
                  }
                  Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
                }
              }
            },
          )
        }
      }
    }
  }
}

fun getSimplifiedPathFromUri(uri: String): String =
  Environment.getExternalStorageDirectory().canonicalPath + "/" + Uri.decode(uri).substringAfterLast(":")
