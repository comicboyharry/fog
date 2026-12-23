package live.mehiz.mpvkt.ui.library

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import live.mehiz.mpvkt.presentation.components.EXPRESSIVE_CONNECTED_GAP
import live.mehiz.mpvkt.presentation.components.ExpressiveTone
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalIconButton
import live.mehiz.mpvkt.presentation.components.ExpressiveTonalPillButton
import live.mehiz.mpvkt.presentation.components.FogLoadingIndicator
import live.mehiz.mpvkt.presentation.components.fogConnectedSegmentShape
import live.mehiz.mpvkt.presentation.components.fogExpressivePressScale
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.library.components.MediaInfoSheet
import live.mehiz.mpvkt.ui.library.components.VideoCard
import live.mehiz.mpvkt.ui.library.components.VideoCardCompact
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDecorativeShapes
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.fogAtmosphericWash
import live.mehiz.mpvkt.ui.theme.spacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import live.mehiz.mpvkt.ui.theme.tabularSemiBold
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import live.mehiz.mpvkt.utils.media.MediaFormatUtils
import live.mehiz.mpvkt.utils.media.MediaMetadataEngine
import live.mehiz.mpvkt.utils.media.MediaVideoItem

@Serializable
data object MediaLibraryScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(text = stringResource(R.string.library_title)) },
          navigationIcon = {
            IconButton(onClick = { backstack.removeLastOrNull() }) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.generic_back),
              )
            }
          },
        )
      },
    ) { padding ->
      MediaLibraryContent(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaLibraryContent(
  modifier: Modifier = Modifier,
  onPickFileClick: (() -> Unit)? = null,
  onOpenFolderPickerClick: (() -> Unit)? = null,
  onStreamUrlClick: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val requiredPermission = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      Manifest.permission.READ_MEDIA_VIDEO
    } else {
      Manifest.permission.READ_EXTERNAL_STORAGE
    }
  }
  // API 34+ partial photo/video access: READ_MEDIA_VISUAL_USER_SELECTED grants the
  // user-selected subset alongside full READ_MEDIA_VIDEO. Referenced by literal so
  // older compile-time checks stay safe; only queried on API 34+.
  val partialAccessPermission = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
  // On Android 14+ both READ_MEDIA_VIDEO and READ_MEDIA_VISUAL_USER_SELECTED are requested
  // together, which lets the system show the "Select photos and videos" partial-access UI.
  val requestedPermissions = remember(requiredPermission) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      arrayOf(requiredPermission, partialAccessPermission)
    } else {
      arrayOf(requiredPermission)
    }
  }

  fun hasFullMediaAccess(): Boolean =
    ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED

  fun hasPartialMediaAccess(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
      !hasFullMediaAccess() &&
      ContextCompat.checkSelfPermission(context, partialAccessPermission) == PackageManager.PERMISSION_GRANTED

  fun checkMediaPermission(): Boolean = hasFullMediaAccess() || hasPartialMediaAccess()

  var hasPermission by remember { mutableStateOf(checkMediaPermission()) }
  var isPartialAccess by remember { mutableStateOf(hasPartialMediaAccess()) }
  var isPartialAccessBannerDismissed by remember { mutableStateOf(false) }
  var refreshTrigger by remember { mutableIntStateOf(0) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { _ ->
    hasPermission = checkMediaPermission()
    isPartialAccess = hasPartialMediaAccess()
    isPartialAccessBannerDismissed = false
    // Partial access can widen while hasPermission stays true, so force a library reload.
    refreshTrigger++
  }

  DisposableEffect(lifecycleOwner, context, requiredPermission) {
    var prevHasPermission = hasPermission
    var prevIsPartialAccess = isPartialAccess
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val nextHasPermission = checkMediaPermission()
        val nextIsPartialAccess = hasPartialMediaAccess()
        val changed = nextHasPermission != prevHasPermission || nextIsPartialAccess != prevIsPartialAccess
        hasPermission = nextHasPermission
        isPartialAccess = nextIsPartialAccess
        if (changed) {
          if (nextIsPartialAccess && !prevIsPartialAccess) {
            isPartialAccessBannerDismissed = false
          }
          refreshTrigger++
        }
        prevHasPermission = nextHasPermission
        prevIsPartialAccess = nextIsPartialAccess
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  var uiState by remember { mutableStateOf(MediaLibraryUiState()) }
  var infoSheetVideoId by remember { mutableStateOf<Long?>(null) }
  val expandedTreePaths = remember { mutableStateMapOf<String, Boolean>() }

  // Enriched metadata overrides keyed by id: individual cards read their own entry,
  // so enriching 200 videos during initial scroll never copies uiState.allVideos.
  val enrichedOverrides = remember { mutableStateMapOf<Long, MediaVideoItem>() }

  LaunchedEffect(hasPermission, refreshTrigger) {
    if (!hasPermission) return@LaunchedEffect
    uiState = uiState.copy(isLoading = true, hasError = false)
    try {
      val videos = MediaLibraryRepository.loadLibrary(context)
      // No eager folder/tree building here: the filtered effect below derives exactly the
      // structure the active view mode needs from the already filtered + sorted videos.
      enrichedOverrides.clear()
      uiState = uiState.copy(
        isLoading = false,
        hasError = false,
        allVideos = videos,
        folders = emptyList(),
        treeRoots = emptyList(),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      val hadVideos = uiState.allVideos.isNotEmpty()
      uiState = uiState.copy(isLoading = false, hasError = true)
      if (hadVideos) {
        Toast.makeText(context, R.string.library_load_error, Toast.LENGTH_SHORT).show()
      }
    }
  }

  var filteredVideos by remember { mutableStateOf<List<MediaVideoItem>>(emptyList()) }
  var filteredFolders by remember { mutableStateOf<List<MediaFolder>>(emptyList()) }
  var filteredTreeRoots by remember { mutableStateOf<List<MediaTreeNode>>(emptyList()) }

  BackHandler(
    enabled = hasPermission &&
      uiState.viewMode == LibraryViewMode.Folders &&
      uiState.selectedFolderPath != null &&
      filteredFolders.any { it.path == uiState.selectedFolderPath },
  ) {
    uiState = uiState.copy(selectedFolderPath = null)
  }

  LaunchedEffect(
    uiState.allVideos,
    uiState.searchQuery,
    uiState.sortMode,
    uiState.sortAscending,
    uiState.viewMode,
  ) {
    val allVideos = uiState.allVideos
    val query = uiState.searchQuery
    val sortMode = uiState.sortMode
    val ascending = uiState.sortAscending
    val viewMode = uiState.viewMode
    val computed = withContext(Dispatchers.Default) {
      // Filter + sort exactly once, then derive folders/tree from that result directly.
      val videos = filterAndSortVideos(allVideos, query, sortMode, ascending)
      val folders = if (viewMode == LibraryViewMode.Folders) {
        sortFolders(MediaLibraryRepository.buildFolders(videos), sortMode, ascending)
      } else {
        emptyList()
      }
      val treeRoots = if (viewMode == LibraryViewMode.Tree) {
        sortTreeNodes(MediaLibraryRepository.buildTree(videos), sortMode, ascending)
      } else {
        emptyList()
      }
      Triple(videos, folders, treeRoots)
    }
    filteredVideos = computed.first
    filteredFolders = computed.second
    filteredTreeRoots = computed.third
    val currentSelectedFolderPath = uiState.selectedFolderPath
    if (viewMode == LibraryViewMode.Folders &&
      currentSelectedFolderPath != null &&
      computed.second.none { it.path == currentSelectedFolderPath }
    ) {
      uiState = uiState.copy(selectedFolderPath = null)
    }
    if (viewMode == LibraryViewMode.Tree && expandedTreePaths.isEmpty()) {
      // Auto-expand top-level tree folders on first load so the hierarchy is discoverable.
      filteredTreeRoots.forEach { expandedTreePaths[it.fullPath] = true }
    }
  }

  // O(1) id -> video lookup so per-card metadata enrichment never scans allVideos.
  val videosById = remember(uiState.allVideos) { uiState.allVideos.associateBy { it.id } }
  val latestVideosById by rememberUpdatedState(videosById)

  val onVideoEnriched = remember {
    { enriched: MediaVideoItem ->
      val existing = enrichedOverrides[enriched.id] ?: latestVideosById[enriched.id]
      if (existing != null && !existing.isMetadataEnriched) {
        enrichedOverrides[enriched.id] = enriched
      }
    }
  }

  val infoVideo = infoSheetVideoId?.let { targetId ->
    enrichedOverrides[targetId] ?: videosById[targetId]
  }
  if (infoVideo != null) {
    MediaInfoSheet(
      video = infoVideo,
      onDismissRequest = { infoSheetVideoId = null },
      onPlayClick = { MediaLibraryRepository.playVideo(context, infoVideo) },
    )
  }

  if (!hasPermission) {
    PermissionRationaleView(
      onRequestPermission = { permissionLauncher.launch(requestedPermissions) },
      onOpenSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.fromParts("package", context.packageName, null)
        }
        runCatching { context.startActivity(intent) }
      },
      onPickFileClick = onPickFileClick,
      onOpenFolderPickerClick = onOpenFolderPickerClick,
      onStreamUrlClick = onStreamUrlClick,
      modifier = modifier,
    )
    return
  }

  Column(modifier = modifier.fillMaxSize()) {
    LibraryToolbar(
      viewMode = uiState.viewMode,
      sortMode = uiState.sortMode,
      sortAscending = uiState.sortAscending,
      isSearchVisible = uiState.isSearchVisible,
      searchQuery = uiState.searchQuery,
      onViewModeChange = { mode ->
        uiState = uiState.copy(
          viewMode = mode,
          selectedFolderPath = if (mode == LibraryViewMode.Folders) uiState.selectedFolderPath else null,
        )
      },
      onSortChange = { mode, ascending ->
        uiState = uiState.copy(sortMode = mode, sortAscending = ascending)
      },
      onToggleSearch = {
        val nextVisible = !uiState.isSearchVisible
        uiState = uiState.copy(
          isSearchVisible = nextVisible,
          searchQuery = if (nextVisible) uiState.searchQuery else "",
        )
      },
      onSearchQueryChange = { query -> uiState = uiState.copy(searchQuery = query) },
      onRefresh = { refreshTrigger++ },
    )

    if (isPartialAccess && !isPartialAccessBannerDismissed) {
      PartialAccessBanner(
        onSelectMore = { permissionLauncher.launch(requestedPermissions) },
        onDismiss = { isPartialAccessBannerDismissed = true },
      )
    }

    PullToRefreshBox(
      isRefreshing = uiState.isLoading,
      onRefresh = { refreshTrigger++ },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      when {
        uiState.isLoading && uiState.allVideos.isEmpty() -> {
          LoadingLibraryView()
        }

        uiState.hasError && uiState.allVideos.isEmpty() -> {
          ErrorLibraryView(onRetry = { refreshTrigger++ })
        }

        uiState.allVideos.isEmpty() -> {
          EmptyLibraryView(
            title = stringResource(R.string.library_empty_title),
            subtitle = stringResource(R.string.library_empty_subtitle),
            onPickFileClick = onPickFileClick,
            onOpenFolderPickerClick = onOpenFolderPickerClick,
            onStreamUrlClick = onStreamUrlClick,
          )
        }

        filteredVideos.isEmpty() -> {
          EmptyLibraryView(
            title = stringResource(R.string.library_no_search_results_title),
            subtitle = stringResource(R.string.library_no_search_results_subtitle),
            onPickFileClick = null,
            onOpenFolderPickerClick = null,
            onStreamUrlClick = null,
            onClearSearchClick = if (uiState.searchQuery.isNotBlank()) {
              { uiState = uiState.copy(searchQuery = "") }
            } else {
              null
            },
          )
        }

        else -> {
          when (uiState.viewMode) {
            LibraryViewMode.Folders -> {
              val selectedFolderPath = uiState.selectedFolderPath
              val activeFolder = if (selectedFolderPath != null) {
                filteredFolders.firstOrNull { it.path == selectedFolderPath }
              } else {
                null
              }
              if (activeFolder != null) {
                // activeFolder comes from filteredFolders, so its videos are already
                // filtered + sorted by the LaunchedEffect above; no recomposition work here.
                FolderDetailList(
                  folder = activeFolder,
                  videos = activeFolder.videos,
                  enrichedOverrides = enrichedOverrides,
                  onBack = { uiState = uiState.copy(selectedFolderPath = null) },
                  onVideoClick = { MediaLibraryRepository.playVideo(context, it) },
                  onVideoInfoClick = { infoSheetVideoId = it.id },
                  onVideoEnriched = onVideoEnriched,
                )
              } else {
                FoldersList(
                  folders = filteredFolders,
                  onFolderClick = { folder -> uiState = uiState.copy(selectedFolderPath = folder.path) },
                )
              }
            }

            LibraryViewMode.Tree -> {
              TreeList(
                roots = filteredTreeRoots,
                expandedPaths = expandedTreePaths,
                enrichedOverrides = enrichedOverrides,
                forceExpand = uiState.searchQuery.isNotBlank(),
                onToggleExpand = { path ->
                  val currentlyExpanded = expandedTreePaths[path] ?: false
                  expandedTreePaths[path] = !currentlyExpanded
                },
                onVideoClick = { MediaLibraryRepository.playVideo(context, it) },
                onVideoInfoClick = { infoSheetVideoId = it.id },
                onVideoEnriched = onVideoEnriched,
              )
            }

            LibraryViewMode.List -> {
              FlatVideoList(
                videos = filteredVideos,
                enrichedOverrides = enrichedOverrides,
                onVideoClick = { MediaLibraryRepository.playVideo(context, it) },
                onVideoInfoClick = { infoSheetVideoId = it.id },
                onVideoEnriched = onVideoEnriched,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryToolbar(
  viewMode: LibraryViewMode,
  sortMode: LibrarySortMode,
  sortAscending: Boolean,
  isSearchVisible: Boolean,
  searchQuery: String,
  onViewModeChange: (LibraryViewMode) -> Unit,
  onSortChange: (LibrarySortMode, Boolean) -> Unit,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onRefresh: () -> Unit,
) {
  var sortMenuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall)
      .animateContentSize(),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
  ) {
    // Single slim row: segmented view control shares the row with search/sort/refresh.
    // HomeScreen already shows the FOG TopAppBar, so no second "Library" title row.
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Expressive connected segmented pill switcher: morphing selected segment to pill/primary
      // while inactive segments use connected inner corners with tactile spring press scale.
      Row(
        modifier = Modifier
          .weight(1f, fill = false)
          .horizontalScroll(rememberScrollState())
          .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EXPRESSIVE_CONNECTED_GAP),
      ) {
        val modes = LibraryViewMode.entries
        modes.forEachIndexed { index, mode ->
          val selected = viewMode == mode
          val interactionSource = remember { MutableInteractionSource() }
          val isPressed by interactionSource.collectIsPressedAsState()
          val label = stringResource(
            when (mode) {
              LibraryViewMode.Folders -> R.string.library_view_folders
              LibraryViewMode.Tree -> R.string.library_view_tree
              LibraryViewMode.List -> R.string.library_view_list
            },
          )
          val segmentBg by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "lib_tab_bg",
          )
          val segmentFg by animateColorAsState(
            targetValue = if (selected) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "lib_tab_fg",
          )
          val segmentWidth by animateDpAsState(
            targetValue = if (selected) 68.dp else 56.dp,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "lib_tab_width",
          )
          val segmentShape = if (selected || isPressed) {
            FogShapes.PillFull
          } else {
            fogConnectedSegmentShape(index = index, count = modes.size, outerRadius = 24.dp, innerRadius = 8.dp)
          }
          Box(
            modifier = Modifier
              .size(width = segmentWidth, height = FogDimensions.MinTouchTarget)
              .fogExpressivePressScale(interactionSource, pressedScale = 0.92f)
              .clip(segmentShape)
              .background(segmentBg)
              .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = { onViewModeChange(mode) },
                role = Role.Tab,
              )
              .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = FogSpacing.XSmall),
            ) {
              Icon(
                imageVector = when (mode) {
                  LibraryViewMode.Folders -> Icons.Rounded.Folder
                  LibraryViewMode.Tree -> Icons.Rounded.AccountTree
                  LibraryViewMode.List -> Icons.AutoMirrored.Rounded.ViewList
                },
                contentDescription = null,
                tint = segmentFg,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = segmentFg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        ExpressiveTonalIconButton(
          icon = if (isSearchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
          contentDescription = stringResource(
            if (isSearchVisible) R.string.library_close_search else R.string.library_search,
          ),
          onClick = onToggleSearch,
          selected = isSearchVisible,
          tone = ExpressiveTone.Neutral,
        )

        Box {
          ExpressiveTonalIconButton(
            icon = Icons.Rounded.SwapVert,
            contentDescription = stringResource(R.string.library_sort),
            onClick = { sortMenuExpanded = true },
            selected = sortMenuExpanded,
            tone = ExpressiveTone.Neutral,
          )
          DropdownMenu(
            expanded = sortMenuExpanded,
            onDismissRequest = { sortMenuExpanded = false },
          ) {
            LibrarySortMode.entries.forEach { mode ->
              val selected = mode == sortMode
              DropdownMenuItem(
                text = { Text(text = sortModeLabel(mode)) },
                leadingIcon = {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                },
                onClick = {
                  onSortChange(mode, sortAscending)
                  sortMenuExpanded = false
                },
              )
            }
            HorizontalDivider()
            DropdownMenuItem(
              text = {
                Text(
                  text = stringResource(
                    if (sortAscending) R.string.library_sort_ascending else R.string.library_sort_descending,
                  ),
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              onClick = {
                onSortChange(sortMode, !sortAscending)
                sortMenuExpanded = false
              },
            )
          }
        }

        ExpressiveTonalIconButton(
          icon = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.library_refresh),
          onClick = onRefresh,
          tone = ExpressiveTone.Neutral,
        )
      }
    }

    AnimatedVisibility(
      visible = isSearchVisible,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        singleLine = true,
        shape = FogShapes.Pill,
        placeholder = { Text(text = stringResource(R.string.library_search_hint)) },
        leadingIcon = {
          Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.library_clear_search),
              )
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = MaterialTheme.spacing.extraSmall, bottom = MaterialTheme.spacing.extraSmall),
      )
    }
  }
}

@Composable
private fun FoldersList(
  folders: List<MediaFolder>,
  onFolderClick: (MediaFolder) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = MaterialTheme.spacing.medium,
      vertical = MaterialTheme.spacing.smaller,
    ),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    item(key = "folders_header", contentType = "header") {
      Text(
        text = folderCountLabel(folders.size),
        style = MaterialTheme.typography.labelMedium.tabularNums(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = FogSpacing.XSmall, vertical = FogSpacing.XSmall),
      )
    }
    items(
      items = folders,
      key = { it.path },
      contentType = { "folder_card" },
    ) { folder ->
      FolderCard(
        folder = folder,
        onClick = { onFolderClick(folder) },
      )
    }
  }
}

@Composable
private fun FolderCard(
  folder: MediaFolder,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val previewVideo = remember(folder.videos) {
    folder.videos.maxByOrNull { it.dateModifiedMs }
  }
  var previewBitmap by remember(previewVideo?.cacheKey) {
    mutableStateOf<Bitmap?>(previewVideo?.let { MediaMetadataEngine.getCachedThumbnail(it.uri) })
  }

  LaunchedEffect(previewVideo?.cacheKey, previewVideo?.dateModifiedMs, previewVideo?.sizeBytes) {
    if (previewVideo != null && previewBitmap == null) {
      previewBitmap = try {
        MediaMetadataEngine.extractThumbnail(
          context = context,
          uri = previewVideo.uri,
          durationMs = previewVideo.durationMs,
          targetWidthPx = 280,
          sizeBytes = previewVideo.sizeBytes,
          dateModifiedMs = previewVideo.dateModifiedMs,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        null
      }
    }
  }

  Surface(
    shape = FogShapes.Card,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .clip(FogShapes.Card)
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(FogSpacing.Small),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(FogDimensions.FolderThumbWidth)
          .aspectRatio(16f / 10f)
          .clip(FogShapes.Thumbnail)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        val bmp = previewBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(FogDimensions.IconLarge),
          )
        }
        val topFolderBadge = remember(folder.videos) {
          val topVideo = folder.videos.maxByOrNull { it.resolutionPixels }
          val resLabel = topVideo?.let { MediaFormatUtils.formatResolutionShort(it.width, it.height) }
            ?.takeIf { it.isNotEmpty() }
          val hdrLabel = folder.videos.firstNotNullOfOrNull { video ->
            video.badges.firstOrNull { it.category == live.mehiz.mpvkt.utils.media.BadgeCategory.HDR }?.label
          }
          listOfNotNull(resLabel, hdrLabel).joinToString(" · ")
        }
        if (topFolderBadge.isNotEmpty()) {
          Surface(
            shape = FogShapes.ThumbnailOverlay,
            color = FogColors.OverlayBadgeContainer,
            contentColor = FogColors.OverlayBadgeContent,
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(
                start = FogSpacing.XSmall,
                top = FogSpacing.XSmall,
                end = FogSpacing.XSmall,
              ),
          ) {
            Text(
              text = topFolderBadge,
              style = MaterialTheme.typography.labelSmall.tabularSemiBold(),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Micro),
            )
          }
        }
        Surface(
          shape = FogShapes.ThumbnailOverlay,
          color = FogColors.OverlayBadgeContainer,
          contentColor = FogColors.OverlayBadgeContent,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(FogSpacing.XSmall),
        ) {
          Text(
            text = folder.videos.size.toString(),
            style = MaterialTheme.typography.labelSmall.tabularSemiBold(),
            modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Micro),
          )
        }
      }

      Spacer(modifier = Modifier.width(FogSpacing.Medium))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
      ) {
        Text(
          text = folder.name,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (folder.path.isNotBlank() && folder.path != folder.name) {
          Text(
            text = folder.path,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        val metaLine = buildList {
          add(videoCountLabel(folder.videos.size))
          if (folder.totalSizeBytes > 0L) add(MediaFormatUtils.formatFileSize(folder.totalSizeBytes))
          if (folder.totalDurationMs > 0L) add(MediaFormatUtils.formatDuration(folder.totalDurationMs))
        }.joinToString(" · ")
        Text(
          text = metaLine,
          style = MaterialTheme.typography.labelSmall.tabularNums(),
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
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
private fun FolderDetailList(
  folder: MediaFolder,
  videos: List<MediaVideoItem>,
  enrichedOverrides: Map<Long, MediaVideoItem>,
  onBack: () -> Unit,
  onVideoClick: (MediaVideoItem) -> Unit,
  onVideoInfoClick: (MediaVideoItem) -> Unit,
  onVideoEnriched: (MediaVideoItem) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = MaterialTheme.spacing.medium,
      vertical = MaterialTheme.spacing.smaller,
    ),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    item(key = "folder_breadcrumb", contentType = "breadcrumb") {
      val backLabel = stringResource(R.string.library_back_to_folders)
      Surface(
        shape = FogShapes.CardCompact,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .fillMaxWidth()
          .clip(FogShapes.CardCompact)
          .clickable(onClickLabel = backLabel, onClick = onBack),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Small),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(FogDimensions.IconDefault),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = folder.name,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitle = buildList {
              add(videoCountLabel(videos.size))
              if (folder.totalSizeBytes > 0L) add(MediaFormatUtils.formatFileSize(folder.totalSizeBytes))
              if (folder.path.isNotBlank()) add(folder.path)
            }.joinToString(" · ")
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall.tabularNums(),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
    items(
      items = videos,
      key = { it.id },
      contentType = { "video_card" },
    ) { video ->
      val effectiveVideo = enrichedOverrides[video.id] ?: video
      VideoCard(
        video = effectiveVideo,
        onClick = { onVideoClick(effectiveVideo) },
        onInfoClick = { onVideoInfoClick(effectiveVideo) },
        onMetadataEnriched = onVideoEnriched,
      )
    }
  }
}

@Composable
private fun TreeList(
  roots: List<MediaTreeNode>,
  expandedPaths: Map<String, Boolean>,
  enrichedOverrides: Map<Long, MediaVideoItem>,
  forceExpand: Boolean,
  onToggleExpand: (String) -> Unit,
  onVideoClick: (MediaVideoItem) -> Unit,
  onVideoInfoClick: (MediaVideoItem) -> Unit,
  onVideoEnriched: (MediaVideoItem) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = MaterialTheme.spacing.medium,
      vertical = MaterialTheme.spacing.smaller,
    ),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    renderTreeNodes(
      nodes = roots,
      depth = 0,
      expandedPaths = expandedPaths,
      enrichedOverrides = enrichedOverrides,
      forceExpand = forceExpand,
      onToggleExpand = onToggleExpand,
      onVideoClick = onVideoClick,
      onVideoInfoClick = onVideoInfoClick,
      onVideoEnriched = onVideoEnriched,
    )
  }
}

private fun LazyListScope.renderTreeNodes(
  nodes: List<MediaTreeNode>,
  depth: Int,
  expandedPaths: Map<String, Boolean>,
  enrichedOverrides: Map<Long, MediaVideoItem>,
  forceExpand: Boolean,
  onToggleExpand: (String) -> Unit,
  onVideoClick: (MediaVideoItem) -> Unit,
  onVideoInfoClick: (MediaVideoItem) -> Unit,
  onVideoEnriched: (MediaVideoItem) -> Unit,
) {
  val startPadding = (depth.coerceAtMost(5) * 12).dp
  nodes.forEach { node ->
    val isExpanded = forceExpand || (expandedPaths[node.fullPath] ?: false)
    item(key = "tree_dir_${node.fullPath}", contentType = "tree_dir") {
      Surface(
        shape = FogShapes.CardCompact,
        color = if (depth == 0) {
          MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
          MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = startPadding)
          .clip(FogShapes.CardCompact)
          .clickable { onToggleExpand(node.fullPath) },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.Medium),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = if (isExpanded) Icons.Rounded.FolderOpen else Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(FogDimensions.IconDefault),
          )
          Spacer(modifier = Modifier.width(FogSpacing.Small))
          Text(
            text = node.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = FogShapes.Badge,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ) {
            Text(
              text = node.totalVideoCount.toString(),
              style = MaterialTheme.typography.labelSmall.tabularSemiBold(),
              modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = FogSpacing.Micro),
            )
          }
          Spacer(modifier = Modifier.width(FogSpacing.Small))
          Icon(
            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = stringResource(
              if (isExpanded) R.string.library_collapse_folder else R.string.library_expand_folder,
            ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (isExpanded) {
      if (node.children.isNotEmpty()) {
        renderTreeNodes(
          nodes = node.children,
          depth = depth + 1,
          expandedPaths = expandedPaths,
          enrichedOverrides = enrichedOverrides,
          forceExpand = forceExpand,
          onToggleExpand = onToggleExpand,
          onVideoClick = onVideoClick,
          onVideoInfoClick = onVideoInfoClick,
          onVideoEnriched = onVideoEnriched,
        )
      }
      if (node.videos.isNotEmpty()) {
        val childPadding = ((depth + 1).coerceAtMost(5) * 12).dp
        items(
          items = node.videos,
          key = { "tree_vid_${node.fullPath}_${it.id}" },
          contentType = { "video_card_compact" },
        ) { video ->
          val effectiveVideo = enrichedOverrides[video.id] ?: video
          VideoCardCompact(
            video = effectiveVideo,
            onClick = { onVideoClick(effectiveVideo) },
            onInfoClick = { onVideoInfoClick(effectiveVideo) },
            onMetadataEnriched = onVideoEnriched,
            modifier = Modifier.padding(start = childPadding),
          )
        }
      }
    }
  }
}

@Composable
private fun FlatVideoList(
  videos: List<MediaVideoItem>,
  enrichedOverrides: Map<Long, MediaVideoItem>,
  onVideoClick: (MediaVideoItem) -> Unit,
  onVideoInfoClick: (MediaVideoItem) -> Unit,
  onVideoEnriched: (MediaVideoItem) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = MaterialTheme.spacing.medium,
      vertical = MaterialTheme.spacing.smaller,
    ),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    item(key = "list_header", contentType = "header") {
      Text(
        text = videoCountLabel(videos.size),
        style = MaterialTheme.typography.labelMedium.tabularNums(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = FogSpacing.XSmall, vertical = FogSpacing.XSmall),
      )
    }
    items(
      items = videos,
      key = { it.id },
      contentType = { "video_card" },
    ) { video ->
      val effectiveVideo = enrichedOverrides[video.id] ?: video
      VideoCard(
        video = effectiveVideo,
        onClick = { onVideoClick(effectiveVideo) },
        onInfoClick = { onVideoInfoClick(effectiveVideo) },
        onMetadataEnriched = onVideoEnriched,
      )
    }
  }
}

/**
 * Compact, dismissible Android 14+ partial-access banner. It never blocks the library or
 * playback: it only offers to reopen the system photo/video picker for a wider selection.
 */
@Composable
private fun PartialAccessBanner(
  onSelectMore: () -> Unit,
  onDismiss: () -> Unit,
) {
  Surface(
    shape = FogShapes.CardCompact,
    color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = FogSpacing.XSmall),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = MaterialTheme.spacing.medium,
          end = FogSpacing.XSmall,
          top = FogSpacing.XSmall,
          bottom = FogSpacing.Small,
        ),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        Icon(
          imageVector = Icons.Rounded.PermMedia,
          contentDescription = null,
          modifier = Modifier.size(FogDimensions.IconMedium),
        )
        Text(
          text = stringResource(R.string.library_partial_access_message),
          style = MaterialTheme.typography.labelLarge,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        ExpressiveTonalIconButton(
          icon = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.library_partial_access_dismiss),
          onClick = onDismiss,
          tone = ExpressiveTone.Neutral,
        )
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = FogSpacing.Small),
        horizontalArrangement = Arrangement.End,
      ) {
        ExpressiveTonalPillButton(
          label = stringResource(R.string.library_partial_access_select_more),
          onClick = onSelectMore,
          tone = ExpressiveTone.Secondary,
          selected = true,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionRationaleView(
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  onPickFileClick: (() -> Unit)?,
  onOpenFolderPickerClick: (() -> Unit)?,
  onStreamUrlClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val isAmoled = MaterialTheme.colorScheme.background == FogColors.AmoledBackground
  Box(
    modifier = modifier
      .fillMaxSize()
      .fogAtmosphericWash(isAmoled = isAmoled)
      .verticalScroll(rememberScrollState())
      .padding(MaterialTheme.spacing.large),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = FogShapes.Dialog,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(MaterialTheme.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        Box(
          modifier = Modifier
            .size(FogSpacing.Hero + FogSpacing.Large)
            .clip(FogDecorativeShapes.softBurst())
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PermMedia,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(32.dp),
          )
        }
        Text(
          text = stringResource(R.string.library_permission_title),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.library_permission_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        ExpressiveTonalPillButton(
          label = stringResource(R.string.library_permission_grant),
          onClick = onRequestPermission,
          tone = ExpressiveTone.Primary,
          selected = true,
          modifier = Modifier.fillMaxWidth(),
        )
        ExpressiveTonalPillButton(
          label = stringResource(R.string.library_permission_open_settings),
          onClick = onOpenSettings,
          tone = ExpressiveTone.Neutral,
          modifier = Modifier.fillMaxWidth(),
        )
        FallbackActionRow(
          onPickFileClick = onPickFileClick,
          onOpenFolderPickerClick = onOpenFolderPickerClick,
          onStreamUrlClick = onStreamUrlClick,
        )
      }
    }
  }
}

@Composable
private fun LoadingLibraryView() {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      FogLoadingIndicator(contained = true)
      Text(
        text = stringResource(R.string.library_loading),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ErrorLibraryView(onRetry: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(MaterialTheme.spacing.large),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = stringResource(R.string.library_error_loading),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
      )
      ExpressiveTonalPillButton(
        label = stringResource(R.string.generic_retry),
        onClick = onRetry,
        tone = ExpressiveTone.Primary,
        selected = true,
      )
    }
  }
}

@Composable
private fun EmptyLibraryView(
  title: String,
  subtitle: String,
  onPickFileClick: (() -> Unit)?,
  onOpenFolderPickerClick: (() -> Unit)?,
  onStreamUrlClick: (() -> Unit)?,
  onClearSearchClick: (() -> Unit)? = null,
) {
  val isAmoled = MaterialTheme.colorScheme.background == FogColors.AmoledBackground
  Box(
    modifier = Modifier
      .fillMaxSize()
      .fogAtmosphericWash(isAmoled = isAmoled)
      .verticalScroll(rememberScrollState())
      .padding(MaterialTheme.spacing.large),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Box(
        modifier = Modifier
          .size(88.dp)
          .clip(FogDecorativeShapes.softBurst())
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.VideoLibrary,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(40.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (onClearSearchClick != null) {
        ExpressiveTonalPillButton(
          label = stringResource(R.string.library_clear_search),
          onClick = onClearSearchClick,
          tone = ExpressiveTone.Primary,
          selected = true,
          modifier = Modifier.padding(top = FogSpacing.Small),
        )
      }
      FallbackActionRow(
        onPickFileClick = onPickFileClick,
        onOpenFolderPickerClick = onOpenFolderPickerClick,
        onStreamUrlClick = onStreamUrlClick,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FallbackActionRow(
  onPickFileClick: (() -> Unit)?,
  onOpenFolderPickerClick: (() -> Unit)?,
  onStreamUrlClick: (() -> Unit)?,
) {
  if (onPickFileClick == null && onOpenFolderPickerClick == null && onStreamUrlClick == null) return
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.padding(top = 8.dp),
  ) {
    if (onPickFileClick != null) {
      ExpressiveTonalPillButton(
        label = stringResource(R.string.library_fallback_pick_file),
        icon = Icons.Rounded.FileOpen,
        onClick = onPickFileClick,
        tone = ExpressiveTone.Secondary,
        selected = false,
      )
    }
    if (onOpenFolderPickerClick != null) {
      ExpressiveTonalPillButton(
        label = stringResource(R.string.library_fallback_open_folder),
        icon = Icons.Rounded.FolderOpen,
        onClick = onOpenFolderPickerClick,
        tone = ExpressiveTone.Secondary,
        selected = false,
      )
    }
    if (onStreamUrlClick != null) {
      ExpressiveTonalPillButton(
        label = stringResource(R.string.library_fallback_stream_url),
        icon = Icons.Rounded.Link,
        onClick = onStreamUrlClick,
        tone = ExpressiveTone.Secondary,
        selected = false,
      )
    }
  }
}

@Composable
private fun sortModeLabel(mode: LibrarySortMode): String = stringResource(
  when (mode) {
    LibrarySortMode.Name -> R.string.library_sort_name
    LibrarySortMode.DateModified -> R.string.library_sort_date_modified
    LibrarySortMode.Size -> R.string.library_sort_size
    LibrarySortMode.Duration -> R.string.library_sort_duration
    LibrarySortMode.Resolution -> R.string.library_sort_resolution
  },
)

@Composable
private fun videoCountLabel(count: Int): String = if (count == 1) {
  stringResource(R.string.library_video_count_one, count)
} else {
  stringResource(R.string.library_video_count_many, count)
}

@Composable
private fun folderCountLabel(count: Int): String = if (count == 1) {
  stringResource(R.string.library_folder_count_one, count)
} else {
  stringResource(R.string.library_folder_count_many, count)
}
