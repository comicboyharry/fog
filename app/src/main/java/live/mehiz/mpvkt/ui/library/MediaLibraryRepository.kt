package live.mehiz.mpvkt.ui.library

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.ui.home.HomeScreen
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.utils.media.CodecBadgeParser
import live.mehiz.mpvkt.utils.media.MediaFilenameParser
import live.mehiz.mpvkt.utils.media.MediaMetadataEngine
import live.mehiz.mpvkt.utils.media.MediaMetadataInfo
import live.mehiz.mpvkt.utils.media.MediaVideoItem
import java.io.File
import java.util.Locale

object MediaLibraryRepository {

  private val subtitleExtensions = setOf("srt", "ass", "ssa", "vtt", "sub", "idx")
  private val storagePrefixRegex = Regex("""^/storage/(?:emulated/\d+|[^/]+)/?""")
  private val skippedFolderSegments = setOf(".thumbnails", ".trash", ".nomedia")

  fun shouldSkipFolder(path: String): Boolean {
    if (path.isBlank()) return false
    val normalized = path.replace('\\', '/').trim('/').lowercase(Locale.US)
    if (normalized.isEmpty()) return false
    if (normalized == "android/data" ||
      normalized.startsWith("android/data/") ||
      normalized.contains("/android/data/") ||
      normalized == "android/obb" ||
      normalized.startsWith("android/obb/") ||
      normalized.contains("/android/obb/")
    ) {
      return true
    }
    return normalized.split('/').any { it in skippedFolderSegments }
  }

  suspend fun loadLibrary(context: Context): List<MediaVideoItem> = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val playbackRepo = App.graph.playbackStateRepository
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }

    val projection = buildList {
      add(MediaStore.Video.Media._ID)
      add(MediaStore.Video.Media.DISPLAY_NAME)
      add(MediaStore.Video.Media.TITLE)
      add(MediaStore.Video.Media.SIZE)
      add(MediaStore.Video.Media.DATE_MODIFIED)
      add(MediaStore.Video.Media.DURATION)
      add(MediaStore.Video.Media.WIDTH)
      add(MediaStore.Video.Media.HEIGHT)
      add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        add(MediaStore.Video.Media.RELATIVE_PATH)
      }
      @Suppress("DEPRECATION")
      add(MediaStore.Video.Media.DATA)
    }.toTypedArray()

    val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
    val playbackStatesByTitle = runCatching {
      playbackRepo.getAllPlaybackStates().associateBy { it.mediaTitle }
    }.getOrDefault(emptyMap())
    val skipFolderCache = HashMap<String, Boolean>()
    val items = mutableListOf<MediaVideoItem>()

    resolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
      val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
      val displayNameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
      val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
      val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
      val modifiedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
      val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
      val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
      val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
      val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
      val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
      } else {
        -1
      }
      @Suppress("DEPRECATION")
      val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

      while (cursor.moveToNext()) {
        val id = cursor.getLong(idCol)
        val uri = ContentUris.withAppendedId(collection, id)
        val rawData = if (dataCol >= 0 && !cursor.isNull(dataCol)) cursor.getString(dataCol) else null
        val relPath = if (relPathCol >= 0 && !cursor.isNull(relPathCol)) cursor.getString(relPathCol) else null
        val bucketName = if (bucketCol >= 0 && !cursor.isNull(bucketCol)) cursor.getString(bucketCol) else null

        val displayName = (if (displayNameCol >= 0 && !cursor.isNull(displayNameCol)) cursor.getString(displayNameCol) else null)
          ?.takeIf { it.isNotBlank() }
          ?: rawData?.substringAfterLast('/')
          ?: (if (titleCol >= 0 && !cursor.isNull(titleCol)) cursor.getString(titleCol) else null)
          ?: "Video $id"

        val sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
        val rawModified = if (modifiedCol >= 0 && !cursor.isNull(modifiedCol)) cursor.getLong(modifiedCol) else 0L
        val dateModifiedMs = if (rawModified in 1L..9_999_999_999L) rawModified * 1_000L else rawModified
        val durationMs = if (durationCol >= 0 && !cursor.isNull(durationCol)) cursor.getLong(durationCol) else 0L
        val width = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
        val height = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0

        val normalizedFolderPath = normalizeFolderPath(
          relativePath = relPath,
          fullDataPath = rawData,
          bucketName = bucketName,
        )
        val shouldSkip = skipFolderCache.getOrPut(normalizedFolderPath) {
          shouldSkipFolder(normalizedFolderPath) ||
            (rawData != null && shouldSkipFolder(rawData.substringBeforeLast('/', "")))
        }
        if (shouldSkip) continue

        val folderName = bucketName?.takeIf { it.isNotBlank() }
          ?: normalizedFolderPath.substringAfterLast('/').ifBlank { "Internal storage" }

        val ext = displayName.substringAfterLast('.', "").takeIf { it != displayName }?.lowercase(Locale.US).orEmpty()
        val parsed = MediaFilenameParser.parse(displayName)

        // Merge saved playback progress (PlaybackStateEntity.lastPosition is in seconds).
        val savedState = playbackStatesByTitle[displayName]
          ?: uri.lastPathSegment?.substringAfterLast('/')?.let { segment ->
            if (segment != displayName) playbackStatesByTitle[segment] else null
          }
        val playedPositionMs = (savedState?.lastPosition ?: 0).toLong().coerceAtLeast(0L) * 1_000L

        val baseInfo = MediaMetadataInfo(
          displayName = displayName,
          extension = ext,
          width = width,
          height = height,
          durationMs = durationMs,
        )
        val baseItem = MediaVideoItem(
          id = id,
          uri = uri,
          displayName = displayName,
          title = parsed.title.ifBlank { displayName },
          year = parsed.year,
          seasonEpisodeTag = parsed.seasonEpisodeTag,
          folderPath = normalizedFolderPath,
          folderName = folderName,
          extension = ext,
          sizeBytes = sizeBytes,
          dateModifiedMs = dateModifiedMs,
          durationMs = durationMs,
          playedPositionMs = playedPositionMs,
          width = width,
          height = height,
          badges = CodecBadgeParser.parse(baseInfo, includeContainer = false),
          fullPath = rawData?.takeIf { it.isNotBlank() } ?: uri.toString(),
          isMetadataEnriched = false,
        )

        items += baseItem
      }
    }

    MediaMetadataEngine.warmMemoryMetadataFromDisk(context, items)
  }

  fun buildFolders(videos: List<MediaVideoItem>): List<MediaFolder> = videos
    .groupBy { it.folderPath }
    .map { (path, folderVideos) ->
      val folderName = folderVideos.firstOrNull()?.folderName
        ?.ifBlank { path.substringAfterLast('/').ifBlank { "Root" } }
        ?: "Root"
      MediaFolder(
        path = path,
        name = folderName,
        videos = folderVideos,
        totalDurationMs = folderVideos.sumOf { it.durationMs.coerceAtLeast(0L) },
        totalSizeBytes = folderVideos.sumOf { it.sizeBytes.coerceAtLeast(0L) },
        latestModifiedMs = folderVideos.maxOfOrNull { it.dateModifiedMs } ?: 0L,
      )
    }

  private class MutableTreeNode(
    val name: String,
    val fullPath: String,
    val children: LinkedHashMap<String, MutableTreeNode> = linkedMapOf(),
    val videos: MutableList<MediaVideoItem> = mutableListOf(),
  ) {
    fun toImmutable(): MediaTreeNode {
      val immutableChildren = children.values.map { it.toImmutable() }
      val count = videos.size + immutableChildren.sumOf { it.totalVideoCount }
      return MediaTreeNode(
        name = name,
        fullPath = fullPath,
        children = immutableChildren,
        videos = videos.toList(),
        totalVideoCount = count,
      )
    }
  }

  fun buildTree(videos: List<MediaVideoItem>): List<MediaTreeNode> {
    val root = MutableTreeNode(name = "", fullPath = "")
    for (video in videos) {
      val segments = video.folderPath
        .trim('/')
        .split('/')
        .filter { it.isNotBlank() }
      if (segments.isEmpty()) {
        val rootBucket = root.children.getOrPut("Internal storage") {
          MutableTreeNode(name = "Internal storage", fullPath = "Internal storage")
        }
        rootBucket.videos += video
        continue
      }

      var current = root
      val pathBuilder = StringBuilder()
      for (segment in segments) {
        if (pathBuilder.isNotEmpty()) pathBuilder.append('/')
        pathBuilder.append(segment)
        val segPath = pathBuilder.toString()
        current = current.children.getOrPut(segment) {
          MutableTreeNode(name = segment, fullPath = segPath)
        }
      }
      current.videos += video
    }
    return root.children.values.map { it.toImmutable() }
  }

  fun playVideo(context: Context, video: MediaVideoItem) {
    val autoLoad = runCatching { App.graph.subtitlesPreferences.autoLoadExternal.get() }.getOrDefault(false)
    val subtitleUris = if (autoLoad) findSiblingSubtitles(video) else emptyList()
    if (subtitleUris.isNotEmpty()) {
      val intent = Intent(Intent.ACTION_VIEW, video.uri).apply {
        setClass(context, PlayerActivity::class.java)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val array = subtitleUris.toTypedArray()
        putExtra("subs", array)
        putExtra("subs.enable", arrayOf(array.first()))
      }
      context.startActivity(intent)
    } else {
      val intent = Intent(Intent.ACTION_VIEW, video.uri).apply {
        setClass(context, PlayerActivity::class.java)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      runCatching { context.startActivity(intent) }
        .onFailure { HomeScreen.playFile(video.uri.toString(), context) }
    }
  }

  private fun findSiblingSubtitles(video: MediaVideoItem): List<Uri> {
    val fullPath = video.fullPath ?: return emptyList()
    if (fullPath.startsWith("content://")) return emptyList()
    return runCatching {
      val videoFile = File(fullPath)
      val parentDir = videoFile.parentFile ?: return@runCatching emptyList()
      val videoStem = videoFile.nameWithoutExtension
      if (videoStem.isBlank()) return@runCatching emptyList()
      val files = parentDir.listFiles() ?: return@runCatching emptyList()
      files.filter { candidate ->
        if (!candidate.isFile) return@filter false
        val ext = candidate.extension.lowercase(Locale.US)
        if (ext !in subtitleExtensions) return@filter false
        candidate.nameWithoutExtension.startsWith(videoStem, ignoreCase = true)
      }.sortedBy { it.name.lowercase(Locale.US) }
        .map { it.toUri() }
    }.getOrDefault(emptyList())
  }

  private fun normalizeFolderPath(
    relativePath: String?,
    fullDataPath: String?,
    bucketName: String?,
  ): String {
    if (!relativePath.isNullOrBlank()) {
      return relativePath.trim('/').ifBlank { bucketName ?: "Internal storage" }
    }
    if (!fullDataPath.isNullOrBlank()) {
      val parent = fullDataPath.substringBeforeLast('/', "")
      val stripped = parent.replace(storagePrefixRegex, "").trim('/')
      if (stripped.isNotBlank()) return stripped
    }
    return bucketName?.takeIf { it.isNotBlank() } ?: "Internal storage"
  }
}
