package live.mehiz.mpvkt.ui.library

import androidx.compose.runtime.Immutable
import live.mehiz.mpvkt.utils.media.MediaFormatUtils
import live.mehiz.mpvkt.utils.media.MediaVideoItem
import java.util.Locale

enum class LibraryViewMode {
  Folders,
  Tree,
  List,
}

enum class LibrarySortMode {
  Name,
  DateModified,
  Size,
  Duration,
  Resolution,
}

@Immutable
data class MediaFolder(
  val path: String,
  val name: String,
  val videos: List<MediaVideoItem>,
  val totalDurationMs: Long,
  val totalSizeBytes: Long,
  val latestModifiedMs: Long,
)

@Immutable
data class MediaTreeNode(
  val name: String,
  val fullPath: String,
  val children: List<MediaTreeNode>,
  val videos: List<MediaVideoItem>,
  val totalVideoCount: Int,
)

@Immutable
data class MediaLibraryUiState(
  val isLoading: Boolean = false,
  val hasError: Boolean = false,
  val allVideos: List<MediaVideoItem> = emptyList(),
  val folders: List<MediaFolder> = emptyList(),
  val treeRoots: List<MediaTreeNode> = emptyList(),
  val viewMode: LibraryViewMode = LibraryViewMode.Folders,
  val sortMode: LibrarySortMode = LibrarySortMode.DateModified,
  val sortAscending: Boolean = false,
  val searchQuery: String = "",
  val isSearchVisible: Boolean = false,
  val selectedFolderPath: String? = null,
) {
  val filteredVideos: List<MediaVideoItem>
    get() = filterAndSortVideos(
      videos = allVideos,
      query = searchQuery,
      sortMode = sortMode,
      ascending = sortAscending,
    )

  val selectedFolder: MediaFolder?
    get() = selectedFolderPath?.let { path -> folders.firstOrNull { it.path == path } }

  val filteredFolders: List<MediaFolder>
    get() {
      val matchingVideos = filteredVideos
      if (matchingVideos.isEmpty()) return emptyList()
      return MediaLibraryRepository.buildFolders(matchingVideos)
        .let { list -> sortFolders(list, sortMode, sortAscending) }
    }

  val filteredTreeRoots: List<MediaTreeNode>
    get() {
      val matchingVideos = filteredVideos
      if (matchingVideos.isEmpty()) return emptyList()
      return MediaLibraryRepository.buildTree(matchingVideos)
        .let { nodes -> sortTreeNodes(nodes, sortMode, sortAscending) }
    }
}

private val whitespaceRegex = Regex("\\s+")

private fun isAsciiDigit(c: Char): Boolean = c in '0'..'9'

object NaturalOrderComparator : Comparator<String> {
  override fun compare(a: String, b: String): Int {
    var ia = 0
    var ib = 0
    val lenA = a.length
    val lenB = b.length
    while (ia < lenA && ib < lenB) {
      val ca = a[ia]
      val cb = b[ib]
      if (isAsciiDigit(ca) && isAsciiDigit(cb)) {
        val startA = ia
        val startB = ib
        while (ia < lenA && isAsciiDigit(a[ia])) ia++
        while (ib < lenB && isAsciiDigit(b[ib])) ib++

        var nzA = startA
        var nzB = startB
        while (nzA < ia && a[nzA] == '0') nzA++
        while (nzB < ib && b[nzB] == '0') nzB++

        val sigLenA = ia - nzA
        val sigLenB = ib - nzB
        if (sigLenA != sigLenB) return sigLenA - sigLenB

        for (k in 0 until sigLenA) {
          val da = a[nzA + k]
          val db = b[nzB + k]
          if (da != db) return da - db
        }
      } else {
        val la = ca.lowercaseChar()
        val lb = cb.lowercaseChar()
        if (la != lb) return la - lb
        ia++
        ib++
      }
    }
    val remCompare = (lenA - ia) - (lenB - ib)
    if (remCompare != 0) return remCompare
    return a.compareTo(b, ignoreCase = true)
  }
}

fun filterAndSortVideos(
  videos: List<MediaVideoItem>,
  query: String,
  sortMode: LibrarySortMode,
  ascending: Boolean,
): List<MediaVideoItem> {
  val trimmed = query.trim().lowercase(Locale.US)
  val filtered = if (trimmed.isEmpty()) {
    videos
  } else {
    val terms = trimmed.split(whitespaceRegex).filter { it.isNotEmpty() }
    videos.filter { video -> matchesSearchTerms(video, terms) }
  }
  val comparator = when (sortMode) {
    LibrarySortMode.Name -> {
      val base = compareBy<MediaVideoItem, String>(NaturalOrderComparator) { it.title }
        .thenBy(NaturalOrderComparator) { it.displayName }
      if (ascending) base else base.reversed()
    }
    LibrarySortMode.DateModified -> {
      val primary = compareBy<MediaVideoItem> { it.dateModifiedMs }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.displayName }
    }
    LibrarySortMode.Size -> {
      val primary = compareBy<MediaVideoItem> { it.sizeBytes }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.displayName }
    }
    LibrarySortMode.Duration -> {
      val primary = compareBy<MediaVideoItem> { it.durationMs }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.displayName }
    }
    LibrarySortMode.Resolution -> {
      val primary = compareBy<MediaVideoItem> { it.resolutionPixels }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.displayName }
    }
  }
  return filtered.sortedWith(comparator)
}

private fun matchesSearchTerms(video: MediaVideoItem, terms: List<String>): Boolean {
  val resolutionShort = MediaFormatUtils.formatResolutionShort(video.width, video.height)
  val haystack = buildString {
    append(video.displayName)
    append(' ')
    append(video.title)
    append(' ')
    append(video.folderName)
    append(' ')
    append(video.folderPath)
    append(' ')
    append(video.extension)
    append(' ')
    append(resolutionShort)
    append(' ')
    video.videoCodec?.let { append(it).append(' ') }
    video.audioCodec?.let { append(it).append(' ') }
    video.hdrFormat?.let { append(it).append(' ') }
    video.year?.let { append(it).append(' ') }
    video.seasonEpisodeTag?.let { append(it).append(' ') }
    video.badges.forEach { badge ->
      append(badge.label)
      append(' ')
    }
  }.lowercase(Locale.US)
  return terms.all { term -> haystack.contains(term) }
}

fun sortFolders(
  folders: List<MediaFolder>,
  sortMode: LibrarySortMode,
  ascending: Boolean,
): List<MediaFolder> {
  val comparator = when (sortMode) {
    LibrarySortMode.Name -> {
      val base = compareBy<MediaFolder, String>(NaturalOrderComparator) { it.name }
      if (ascending) base else base.reversed()
    }
    LibrarySortMode.DateModified -> {
      val primary = compareBy<MediaFolder> { it.latestModifiedMs }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.name }
    }
    LibrarySortMode.Size -> {
      val primary = compareBy<MediaFolder> { it.totalSizeBytes }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.name }
    }
    LibrarySortMode.Duration -> {
      val primary = compareBy<MediaFolder> { it.totalDurationMs }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.name }
    }
    LibrarySortMode.Resolution -> {
      val primary = compareBy<MediaFolder> { folder ->
        folder.videos.maxOfOrNull { it.resolutionPixels } ?: 0L
      }
      (if (ascending) primary else primary.reversed())
        .thenBy(NaturalOrderComparator) { it.name }
    }
  }
  return folders.sortedWith(comparator)
}

fun sortTreeNodes(
  nodes: List<MediaTreeNode>,
  sortMode: LibrarySortMode,
  ascending: Boolean,
): List<MediaTreeNode> {
  val sortedChildren = nodes.map { node ->
    node.copy(
      children = sortTreeNodes(node.children, sortMode, ascending),
      videos = filterAndSortVideos(node.videos, "", sortMode, ascending),
    )
  }
  val comparator = compareBy<MediaTreeNode, String>(NaturalOrderComparator) { it.name }
  return if (ascending) sortedChildren.sortedWith(comparator) else sortedChildren.sortedWith(comparator.reversed())
}
