package live.mehiz.mpvkt.ui.network

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import `is`.xyz.mpv.Utils.PROTOCOLS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.BuildConfig
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveMorphChip
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDecorativeShapes
import live.mehiz.mpvkt.ui.theme.FogGradients
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.fogAtmosphericWash
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

private const val PREF_SAVED_STREAMS = "fog_saved_network_streams"

@Serializable
data object NetworkStreamsScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val json = App.graph.json
    val prefStore = remember { App.graph.context.getSharedPreferences("fog_network", Context.MODE_PRIVATE) }
    val snackbarHostState = remember { SnackbarHostState() }

    var savedStreams by remember { mutableStateOf<List<SavedNetworkStream>>(emptyList()) }
    var streamsLoaded by remember { mutableStateOf(false) }
    val ioScope = rememberCoroutineScope()
    val writeMutex = remember { Mutex() }
    val latestPendingStreams = remember { AtomicReference<List<SavedNetworkStream>?>(null) }

    LaunchedEffect(Unit) {
      val loaded = withContext(Dispatchers.IO) {
        loadSavedStreams(prefStore.getString(PREF_SAVED_STREAMS, null), json)
      }
      if (!streamsLoaded) {
        savedStreams = loaded
        streamsLoaded = true
      }
    }
    var selectedProtocol by remember { mutableStateOf(StreamProtocol.Direct) }
    var titleInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var userAgentInput by remember { mutableStateOf("") }
    var refererInput by remember { mutableStateOf("") }
    var authInput by remember { mutableStateOf("") }
    var showHeaders by remember { mutableStateOf(false) }
    var showAuthValue by remember { mutableStateOf(false) }

    val trimmedUrl = urlInput.trim()
    val urlValid = trimmedUrl.isEmpty() || isStreamUrlValid(trimmedUrl)
    val deletedMessage = stringResource(R.string.stream_bookmark_deleted)
    val isAmoled = MaterialTheme.colorScheme.background == FogColors.AmoledBackground
    val sheenTint = MaterialTheme.colorScheme.onSurface
    val sheenBrush = remember(sheenTint) { FogGradients.cardSurfaceSheen(sheenTint) }

    fun persistStreams(next: List<SavedNetworkStream>) {
      savedStreams = next
      streamsLoaded = true
      latestPendingStreams.set(next)
      ioScope.launch(Dispatchers.IO) {
        writeMutex.withLock {
          val snapshot = latestPendingStreams.getAndSet(null) ?: return@withLock
          withContext(NonCancellable) {
            val encoded = runCatching { json.encodeToString(snapshot) }.getOrDefault("[]")
            prefStore.edit().putString(PREF_SAVED_STREAMS, encoded).apply()
          }
        }
      }
    }

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .fogAtmosphericWash(isAmoled = isAmoled),
        ) {
          TopAppBar(
            title = {
              Text(
                text = stringResource(R.string.network_streams_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              )
            },
            navigationIcon = {
              IconButton(onClick = { backstack.removeLastOrNull() }) {
                Icon(
                  Icons.AutoMirrored.Default.ArrowBack,
                  contentDescription = stringResource(R.string.generic_back),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        }
      },
    ) { padding ->
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
        contentPadding = PaddingValues(
          horizontal = MaterialTheme.spacing.medium,
          vertical = MaterialTheme.spacing.smaller,
        ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        item(key = "hero_url_card", contentType = "hero_card") {
          Surface(
            shape = FogShapes.Card,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(sheenBrush)
                .padding(MaterialTheme.spacing.medium),
              verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StreamProtocol.entries.forEach { proto ->
                  ExpressiveMorphChip(
                    label = proto.label,
                    selected = selectedProtocol == proto,
                    onClick = {
                      selectedProtocol = proto
                      val current = urlInput.trim()
                      val isOnlyPrefix = StreamProtocol.entries.any { it.prefix.equals(current, ignoreCase = true) }
                      if (current.isEmpty() || isOnlyPrefix) {
                        urlInput = proto.prefix
                      }
                    },
                    tone = ExpressiveTone.Secondary,
                  )
                }
              }

              OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text(stringResource(R.string.network_stream_url_label)) },
                placeholder = { Text(selectedProtocol.prefix + "example.com/video.m3u8") },
                shape = FogShapes.Pill,
                isError = !urlValid,
                supportingText = if (!urlValid) {
                  { Text(stringResource(R.string.network_stream_url_invalid)) }
                } else if (selectedProtocol == StreamProtocol.SMB) {
                  { Text(stringResource(R.string.network_smb_note)) }
                } else if (selectedProtocol == StreamProtocol.WebDAV) {
                  { Text(stringResource(R.string.network_webdav_note)) }
                } else {
                  null
                },
                trailingIcon = {
                  if (urlInput.isNotEmpty()) {
                    IconButton(onClick = { urlInput = "" }) {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.generic_clear),
                      )
                    }
                  } else {
                    IconButton(
                      onClick = {
                        val clipText = runCatching {
                          val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                          val clip = clipboard?.primaryClip
                          clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                        }.getOrNull()
                        if (!clipText.isNullOrEmpty()) {
                          urlInput = clipText
                        } else {
                          Toast.makeText(
                            context,
                            context.getString(R.string.stream_clipboard_empty),
                            Toast.LENGTH_SHORT,
                          ).show()
                        }
                      },
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.stream_paste_clipboard),
                      )
                    }
                  }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )

              OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text(stringResource(R.string.network_stream_title_label)) },
                shape = FogShapes.Pill,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )

              ExpressiveMorphChip(
                label = stringResource(R.string.network_custom_headers),
                selected = showHeaders,
                onClick = { showHeaders = !showHeaders },
                leadingIcon = if (showHeaders) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                tone = ExpressiveTone.Neutral,
              )

              AnimatedVisibility(visible = showHeaders) {
                Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller)) {
                  OutlinedTextField(
                    value = userAgentInput,
                    onValueChange = { userAgentInput = it },
                    label = { Text(stringResource(R.string.network_header_user_agent)) },
                    shape = FogShapes.CardCompact,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = refererInput,
                    onValueChange = { refererInput = it },
                    label = { Text(stringResource(R.string.network_header_referer)) },
                    shape = FogShapes.CardCompact,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = authInput,
                    onValueChange = { authInput = it },
                    label = { Text(stringResource(R.string.network_header_authorization)) },
                    placeholder = { Text("Basic ... / Bearer ...") },
                    shape = FogShapes.CardCompact,
                    visualTransformation = if (showAuthValue) {
                      VisualTransformation.None
                    } else {
                      PasswordVisualTransformation()
                    },
                    trailingIcon = {
                      IconButton(onClick = { showAuthValue = !showAuthValue }) {
                        Icon(
                          imageVector = if (showAuthValue) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                          contentDescription = null,
                        )
                      }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ExpressiveTonalPillButton(
                  label = stringResource(R.string.network_play_stream),
                  icon = Icons.Default.PlayArrow,
                  onClick = {
                    playNetworkStream(
                      context = context,
                      url = trimmedUrl,
                      title = titleInput.trim().ifBlank { null },
                      userAgent = userAgentInput.trim(),
                      referer = refererInput.trim(),
                      authorization = authInput.trim(),
                    )
                  },
                  tone = ExpressiveTone.Primary,
                  selected = true,
                  enabled = trimmedUrl.isNotEmpty() && urlValid,
                  shape = fogConnectedSegmentShape(index = 0, count = 2),
                  modifier = Modifier.weight(1f),
                )
                ExpressiveTonalPillButton(
                  label = stringResource(R.string.network_save_bookmark),
                  icon = Icons.Default.BookmarkAdd,
                  onClick = {
                    if (streamsLoaded) {
                      val entry = SavedNetworkStream(
                        id = UUID.randomUUID().toString(),
                        title = titleInput.trim().ifBlank { trimmedUrl.substringAfterLast('/').ifBlank { trimmedUrl } },
                        url = trimmedUrl,
                        protocol = selectedProtocol,
                        userAgent = userAgentInput.trim(),
                        referer = refererInput.trim(),
                        authorization = authInput.trim(),
                      )
                      persistStreams(listOf(entry) + savedStreams.filterNot { it.url == entry.url })
                      Toast.makeText(context, R.string.stream_bookmark_saved, Toast.LENGTH_SHORT).show()
                    }
                  },
                  tone = ExpressiveTone.Secondary,
                  selected = false,
                  enabled = streamsLoaded && trimmedUrl.isNotEmpty() && urlValid,
                  shape = fogConnectedSegmentShape(index = 1, count = 2),
                )
              }
            }
          }
        }

        item(key = "bookmarks_header", contentType = "header") {
          Text(
            text = stringResource(R.string.network_saved_bookmarks),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(top = MaterialTheme.spacing.small, start = FogSpacing.XSmall),
          )
        }

        if (!streamsLoaded) {
          item(key = "bookmarks_loading", contentType = "loading") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = FogSpacing.XXLarge),
              contentAlignment = Alignment.Center,
            ) {
              FogLoadingIndicator(contained = true)
            }
          }
        } else if (savedStreams.isEmpty()) {
          item(key = "bookmarks_empty", contentType = "empty") {
            Surface(
              shape = FogShapes.Card,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = MaterialTheme.spacing.large, vertical = FogSpacing.XXLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
              ) {
                Box(
                  modifier = Modifier
                    .size(72.dp)
                    .clip(FogDecorativeShapes.cookie9Sided())
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(32.dp),
                  )
                }
                Text(
                  text = stringResource(R.string.stream_empty_bookmarks),
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(
            items = savedStreams,
            key = { it.id },
            contentType = { "stream_bookmark" },
          ) { stream ->
            Card(
              shape = FogShapes.Card,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  playNetworkStream(
                    context = context,
                    url = stream.url,
                    title = stream.title,
                    userAgent = stream.userAgent,
                    referer = stream.referer,
                    authorization = stream.authorization,
                  )
                },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(MaterialTheme.spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
              ) {
                Icon(Icons.Default.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stream.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${stream.protocol.label} · ${stream.url}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                ExpressiveTonalIconButton(
                  icon = Icons.Default.ContentCopy,
                  contentDescription = stringResource(R.string.network_stream_copy_url),
                  onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                      val copied = runCatching {
                        clipboard.setPrimaryClip(ClipData.newPlainText("stream_url", stream.url))
                      }.isSuccess
                      if (copied && Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                        Toast.makeText(context, R.string.stream_url_copied, Toast.LENGTH_SHORT).show()
                      }
                    }
                  },
                  tone = ExpressiveTone.Neutral,
                )
                ExpressiveTonalIconButton(
                  icon = Icons.Default.Delete,
                  contentDescription = stringResource(R.string.network_stream_delete),
                  onClick = {
                    val removedIndex = savedStreams.indexOfFirst { it.id == stream.id }
                    val removedStream = stream
                    persistStreams(savedStreams.filterNot { it.id == stream.id })
                    ioScope.launch {
                      snackbarHostState.currentSnackbarData?.dismiss()
                      val result = snackbarHostState.showSnackbar(
                        message = deletedMessage,
                        actionLabel = context.getString(R.string.generic_undo),
                        duration = SnackbarDuration.Short,
                      )
                      if (result == SnackbarResult.ActionPerformed && savedStreams.none { it.id == removedStream.id }) {
                        val restored = savedStreams.toMutableList()
                        val insertIndex = removedIndex.coerceIn(0, restored.size)
                        restored.add(insertIndex, removedStream)
                        persistStreams(restored)
                      }
                    }
                  },
                  tone = ExpressiveTone.Destructive,
                )
              }
            }
          }
        }
      }
    }
  }
}

fun isStreamUrlValid(url: String): Boolean {
  val uri = url.toUri()
  val scheme = uri.scheme?.lowercase() ?: return false
  val extraSchemes = setOf(
    "smb", "webdav", "webdavs", "http", "https", "rtsp", "rtmp", "rtmps",
    "rtp", "mms", "mmst", "mmsh", "udp", "tcp",
  )
  return uri.isHierarchical && !uri.isRelative &&
    !(uri.host.isNullOrBlank() && uri.path.isNullOrBlank()) &&
    (PROTOCOLS.contains(scheme) || scheme in extraSchemes)
}

fun playNetworkStream(
  context: Context,
  url: String,
  title: String? = null,
  userAgent: String = "",
  referer: String = "",
  authorization: String = "",
) {
  val normalizedUrl = when {
    url.startsWith("webdav://", ignoreCase = true) -> "http://" + url.substring("webdav://".length)
    url.startsWith("webdavs://", ignoreCase = true) -> "https://" + url.substring("webdavs://".length)
    else -> url
  }
  val intent = Intent(Intent.ACTION_VIEW, normalizedUrl.toUri()).apply {
    setClass(context, PlayerActivity::class.java)
    if (!title.isNullOrBlank()) putExtra("title", title)
    val headers = mutableListOf<String>()
    if (userAgent.isNotBlank() || referer.isNotBlank() || authorization.isNotBlank()) {
      // MediaPlaybackService reads index 0/1 as User-Agent and drops 2 before pairing HTTP headers
      headers.add("User-Agent")
      headers.add(userAgent.ifBlank { "FOG/${BuildConfig.VERSION_NAME} libmpv" })
      if (referer.isNotBlank()) {
        headers.add("Referer")
        headers.add(referer)
      }
      if (authorization.isNotBlank()) {
        headers.add("Authorization")
        headers.add(authorization)
      }
      putExtra("headers", headers.toTypedArray())
    }
  }
  if (runCatching { context.startActivity(intent) }.isFailure) {
    Toast.makeText(context, R.string.home_picker_unavailable, Toast.LENGTH_SHORT).show()
  }
}

private fun loadSavedStreams(raw: String?, json: kotlinx.serialization.json.Json): List<SavedNetworkStream> {
  if (raw.isNullOrBlank()) return emptyList()
  return runCatching { json.decodeFromString<List<SavedNetworkStream>>(raw) }.getOrDefault(emptyList())
}
