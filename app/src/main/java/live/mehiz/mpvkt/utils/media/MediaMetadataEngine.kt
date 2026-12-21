package live.mehiz.mpvkt.utils.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.reflect.Method
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

data class MediaMetadataInfo(
  val displayName: String = "",
  val extension: String = "",
  val width: Int = 0,
  val height: Int = 0,
  val frameRate: Float = 0f,
  val videoBitrateBps: Long = 0L,
  val audioBitrateBps: Long = 0L,
  val totalBitrateBps: Long = 0L,
  val videoCodec: String? = null,
  val audioCodec: String? = null,
  val audioChannels: Int = 0,
  val audioSampleRateHz: Int = 0,
  val audioFormatHint: String = "",
  val bitDepth: Int = 0,
  val hdrFormat: String? = null,
  val subtitleCount: Int = 0,
  val durationMs: Long = 0L,
  val rotation: Int = 0,
)

data class MediaMetadataSnapshot(
  val info: MediaMetadataInfo,
  val badges: List<CodecBadge>,
)

data class MediaVideoItem(
  val id: Long,
  val uri: Uri,
  val displayName: String,
  val title: String,
  val year: String? = null,
  val seasonEpisodeTag: String? = null,
  val folderPath: String,
  val folderName: String,
  val extension: String,
  val sizeBytes: Long,
  val dateModifiedMs: Long,
  val durationMs: Long,
  val playedPositionMs: Long = 0L,
  val width: Int = 0,
  val height: Int = 0,
  val frameRate: Float = 0f,
  val videoBitrateBps: Long = 0L,
  val audioBitrateBps: Long = 0L,
  val totalBitrateBps: Long = 0L,
  val videoCodec: String? = null,
  val audioCodec: String? = null,
  val audioChannels: Int = 0,
  val audioSampleRateHz: Int = 0,
  val bitDepth: Int = 0,
  val hdrFormat: String? = null,
  val subtitleCount: Int = 0,
  val badges: List<CodecBadge> = emptyList(),
  val fullPath: String? = null,
  val isMetadataEnriched: Boolean = false,
) {
  val cacheKey: String get() = uri.toString()

  val progressFraction: Float
    get() = if (durationMs > 0L && playedPositionMs > 0L) {
      (playedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

  val isPartiallyWatched: Boolean
    get() = playedPositionMs > 0L && durationMs > 0L && progressFraction < 0.98f

  val resolutionPixels: Long
    get() = width.toLong() * height.toLong()
}

object MediaMetadataEngine {

  private const val MAX_THUMBNAIL_CACHE_BYTES = 24 * 1024 * 1024
  private const val DEFAULT_THUMBNAIL_WIDTH_PX = 480
  private const val MIN_FRAME_TIME_MS = 1_000L

  // CodecProfileLevel numeric constants (safe on API 24+)
  private const val HEVC_PROFILE_MAIN_10 = 0x2
  private const val HEVC_PROFILE_MAIN_10_HDR10 = 0x1000
  private const val HEVC_PROFILE_MAIN_10_HDR10_PLUS = 0x2000
  private const val AV1_PROFILE_MAIN_10 = 0x2
  private const val AV1_PROFILE_MAIN_10_HDR10 = 0x1000
  private const val AV1_PROFILE_MAIN_10_HDR10_PLUS = 0x2000
  private const val VP9_PROFILE_2 = 0x4
  private const val VP9_PROFILE_2_HDR = 0x1000
  private const val VP9_PROFILE_2_HDR10_PLUS = 0x4000

  private data class CachedEntry(
    val sizeBytes: Long,
    val dateModifiedMs: Long,
    val snapshot: MediaMetadataSnapshot,
  )

  private val metadataCache = ConcurrentHashMap<String, CachedEntry>()

  private val thumbnailCache = object : LruCache<String, Bitmap>(MAX_THUMBNAIL_CACHE_BYTES) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
  }

  private val bit12NameRegex = Regex("""(?:^|[\s._\-\[\(])12[\s._-]?bit(?=$|[\s._\-\]\)])""", RegexOption.IGNORE_CASE)
  private val bit10NameRegex = Regex(
    """(?:^|[\s._\-\[\(])(10[\s._-]?bit|hi10p?)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val dvNameRegex = Regex(
    """(?:^|[\s._\-\[\(])(dovi|dv|dolby[\s._-]?vision)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val hdr10PlusNameRegex = Regex(
    """(?:^|[\s._\-\[\(])(hdr10\+|hdr10plus)(?=$|[\s._\-\]\)])""",
    RegexOption.IGNORE_CASE,
  )
  private val hdr10NameRegex = Regex("""(?:^|[\s._\-\[\(])(hdr10|hdr)(?=$|[\s._\-\]\)])""", RegexOption.IGNORE_CASE)
  private val hlgNameRegex = Regex("""(?:^|[\s._\-\[\(])hlg(?=$|[\s._\-\]\)])""", RegexOption.IGNORE_CASE)

  fun getCachedMetadata(
    uri: Uri,
    sizeBytes: Long,
    dateModifiedMs: Long,
  ): MediaMetadataSnapshot? {
    val cached = metadataCache[uri.toString()] ?: return null
    return if (cached.sizeBytes == sizeBytes && cached.dateModifiedMs == dateModifiedMs) {
      cached.snapshot
    } else {
      null
    }
  }

  fun getCachedThumbnail(uri: Uri): Bitmap? = thumbnailCache.get(uri.toString())

  fun clearCaches() {
    metadataCache.clear()
    thumbnailCache.evictAll()
  }

  fun mergeSnapshot(item: MediaVideoItem, snapshot: MediaMetadataSnapshot): MediaVideoItem {
    val info = snapshot.info
    return item.copy(
      durationMs = info.durationMs.takeIf { it > 0L } ?: item.durationMs,
      width = info.width.takeIf { it > 0 } ?: item.width,
      height = info.height.takeIf { it > 0 } ?: item.height,
      frameRate = info.frameRate.takeIf { it > 0f } ?: item.frameRate,
      videoBitrateBps = info.videoBitrateBps.takeIf { it > 0L } ?: item.videoBitrateBps,
      audioBitrateBps = info.audioBitrateBps.takeIf { it > 0L } ?: item.audioBitrateBps,
      totalBitrateBps = info.totalBitrateBps.takeIf { it > 0L } ?: item.totalBitrateBps,
      videoCodec = info.videoCodec ?: item.videoCodec,
      audioCodec = info.audioCodec ?: item.audioCodec,
      audioChannels = info.audioChannels.takeIf { it > 0 } ?: item.audioChannels,
      audioSampleRateHz = info.audioSampleRateHz.takeIf { it > 0 } ?: item.audioSampleRateHz,
      bitDepth = info.bitDepth.takeIf { it > 0 } ?: item.bitDepth,
      hdrFormat = info.hdrFormat ?: item.hdrFormat,
      subtitleCount = maxOf(info.subtitleCount, item.subtitleCount),
      badges = if (snapshot.badges.isNotEmpty()) snapshot.badges else item.badges,
      isMetadataEnriched = true,
    )
  }

  suspend fun extractMetadata(
    context: Context,
    uri: Uri,
    displayName: String,
    extension: String = displayName.substringAfterLast('.', "").lowercase(Locale.US),
    fallbackWidth: Int = 0,
    fallbackHeight: Int = 0,
    fallbackDurationMs: Long = 0L,
    sizeBytes: Long = 0L,
    dateModifiedMs: Long = 0L,
    fullPath: String? = null,
  ): MediaMetadataSnapshot = withContext(Dispatchers.IO) {
    getCachedMetadata(uri, sizeBytes, dateModifiedMs)?.let { return@withContext it }

    val isLocalUri = isLocalScheme(uri)
    var width = fallbackWidth
    var height = fallbackHeight
    var rotation = 0
    var durationMs = fallbackDurationMs
    var frameRate = 0f
    var videoBitrateBps = 0L
    var audioBitrateBps = 0L
    var totalBitrateBps = 0L
    var videoCodec: String? = null
    var audioCodec: String? = null
    var audioChannels = 0
    var audioSampleRateHz = 0
    var audioFormatHint = ""
    var bitDepth = 0
    var hdrFormat: String? = null
    var subtitleCount = 0

    if (isLocalUri) {
      // 1. MediaMetadataRetriever pass
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        if (width <= 0) {
          width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        }
        if (height <= 0) {
          height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        }
        rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (durationMs <= 0L) {
          durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        }
        totalBitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
        val captureFps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
          ?.toFloatOrNull() ?: 0f
        if (captureFps > 0f) frameRate = captureFps
      } catch (_: Exception) {
        // Ignore unreadable formats; fall back to MediaExtractor / MediaInfo / filename tags
      } finally {
        runCatching { retriever.release() }
      }

      // 2. MediaExtractor pass for exact codec, frame rate, HDR transfer/profile, audio, and subtitle tracks
      val extractor = MediaExtractor()
      try {
        extractor.setDataSource(context, uri, null)
        var foundVideo = false
        var foundAudio = false
        for (i in 0 until extractor.trackCount) {
          val format = extractor.getTrackFormat(i)
          val mime = format.safeString(MediaFormat.KEY_MIME)?.lowercase(Locale.US) ?: continue
          when {
            mime.startsWith("video/") && !foundVideo -> {
              foundVideo = true
              videoCodec = CodecBadgeParser.normalizeVideoCodec(mime) ?: mime.removePrefix("video/").uppercase(Locale.US)
              val fmtWidth = format.safeInt(MediaFormat.KEY_WIDTH)
              val fmtHeight = format.safeInt(MediaFormat.KEY_HEIGHT)
              if (fmtWidth > 0) width = fmtWidth
              if (fmtHeight > 0) height = fmtHeight

              val fmtFps = format.safeFrameRate()
              if (fmtFps > 0f) frameRate = fmtFps

              val fmtBitrate = format.safeLong(MediaFormat.KEY_BIT_RATE)
              if (fmtBitrate > 0L) videoBitrateBps = fmtBitrate

              if (durationMs <= 0L) {
                val durUs = format.safeLong(MediaFormat.KEY_DURATION)
                if (durUs > 0L) durationMs = durUs / 1_000L
              }

              val detectedHdrAndDepth = detectHdrAndBitDepth(mime, format)
              if (detectedHdrAndDepth.first != null) hdrFormat = detectedHdrAndDepth.first
              if (detectedHdrAndDepth.second > 0) bitDepth = detectedHdrAndDepth.second
            }

            mime.startsWith("audio/") && !foundAudio -> {
              foundAudio = true
              audioCodec = CodecBadgeParser.normalizeAudioCodec(mime) ?: mime.removePrefix("audio/").uppercase(Locale.US)
              audioFormatHint = mime
              audioChannels = format.safeInt(MediaFormat.KEY_CHANNEL_COUNT)
              audioSampleRateHz = format.safeInt(MediaFormat.KEY_SAMPLE_RATE)
              audioBitrateBps = format.safeLong(MediaFormat.KEY_BIT_RATE)
            }

            isSubtitleMime(mime) -> {
              subtitleCount += 1
            }
          }
        }
      } catch (_: Exception) {
        // Containers like certain MKV/AVI/FLV variants may fail in MediaExtractor; handled below.
      } finally {
        runCatching { extractor.release() }
      }

      // 3. Optional MediaInfoLib reflective pass for MKV/BluRay/Dolby Vision/TrueHD/Atmos/bit depth accuracy
      val readablePath = fullPath?.takeIf { path -> runCatching { File(path).canRead() }.getOrDefault(false) }
        ?: uri.takeIf { it.scheme == "file" }?.path?.takeIf { path ->
          runCatching { File(path).canRead() }.getOrDefault(false)
        }
      if (readablePath != null) {
        MediaInfoReflectiveReader.read(readablePath)?.let { mi ->
          if (mi.width > 0) width = mi.width
          if (mi.height > 0) height = mi.height
          if (mi.durationMs > 0L) durationMs = mi.durationMs
          if (mi.frameRate > 0f) frameRate = mi.frameRate
          if (mi.videoBitrateBps > 0L) videoBitrateBps = mi.videoBitrateBps
          if (mi.audioBitrateBps > 0L) audioBitrateBps = mi.audioBitrateBps
          if (mi.totalBitrateBps > 0L) totalBitrateBps = mi.totalBitrateBps
          if (!mi.videoCodec.isNullOrBlank()) {
            videoCodec = CodecBadgeParser.normalizeVideoCodec(mi.videoCodec) ?: mi.videoCodec
          }
          if (!mi.audioCodec.isNullOrBlank()) {
            audioCodec = CodecBadgeParser.normalizeAudioCodec(mi.audioCodec) ?: mi.audioCodec
          }
          if (mi.audioFormatHint.isNotBlank()) audioFormatHint = mi.audioFormatHint
          if (mi.audioChannels > 0) audioChannels = mi.audioChannels
          if (mi.audioSampleRateHz > 0) audioSampleRateHz = mi.audioSampleRateHz
          if (mi.bitDepth > 0) bitDepth = mi.bitDepth
          if (!mi.hdrFormat.isNullOrBlank()) hdrFormat = mi.hdrFormat
          if (mi.subtitleCount > subtitleCount) subtitleCount = mi.subtitleCount
        }
      }
    }

    // Apply rotation swap if portrait-rotated video reports landscape raw dimensions
    if ((rotation == 90 || rotation == 270) && width > 0 && height > 0 && width > height) {
      val tmp = width
      width = height
      height = tmp
    }

    // Compute missing overall bitrate from file size & duration
    if (totalBitrateBps <= 0L && sizeBytes > 0L && durationMs > 0L) {
      totalBitrateBps = (sizeBytes * 8L * 1_000L) / durationMs
    }
    if (videoBitrateBps <= 0L && totalBitrateBps > 0L) {
      val estimated = totalBitrateBps - audioBitrateBps
      if (estimated > 0L) videoBitrateBps = estimated
    }

    // Filename hints fill gaps left by Android extractors on complex MKV/remux containers
    if (bitDepth <= 0) {
      bitDepth = when {
        bit12NameRegex.containsMatchIn(displayName) -> 12
        bit10NameRegex.containsMatchIn(displayName) -> 10
        else -> 0
      }
    }
    if (hdrFormat.isNullOrBlank()) {
      hdrFormat = inferHdrFromFilename(displayName)
    }

    val info = MediaMetadataInfo(
      displayName = displayName,
      extension = extension,
      width = width,
      height = height,
      frameRate = frameRate,
      videoBitrateBps = videoBitrateBps,
      audioBitrateBps = audioBitrateBps,
      totalBitrateBps = totalBitrateBps,
      videoCodec = videoCodec,
      audioCodec = audioCodec,
      audioChannels = audioChannels,
      audioSampleRateHz = audioSampleRateHz,
      audioFormatHint = audioFormatHint,
      bitDepth = bitDepth,
      hdrFormat = hdrFormat,
      subtitleCount = subtitleCount,
      durationMs = durationMs,
      rotation = rotation,
    )
    val snapshot = MediaMetadataSnapshot(
      info = info,
      badges = CodecBadgeParser.parse(info, includeContainer = false),
    )
    metadataCache[uri.toString()] = CachedEntry(
      sizeBytes = sizeBytes,
      dateModifiedMs = dateModifiedMs,
      snapshot = snapshot,
    )
    snapshot
  }

  suspend fun extractThumbnail(
    context: Context,
    uri: Uri,
    durationMs: Long,
    targetWidthPx: Int = DEFAULT_THUMBNAIL_WIDTH_PX,
  ): Bitmap? = withContext(Dispatchers.IO) {
    val key = uri.toString()
    thumbnailCache.get(key)?.let { return@withContext it }
    if (!isLocalScheme(uri)) return@withContext null

    val retriever = MediaMetadataRetriever()
    val bitmap = try {
      retriever.setDataSource(context, uri)
      val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
      val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
      val effectiveDur = durationMs.takeIf { it > 0L }
        ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        ?: 0L

      // Grab ~15% into the video to avoid black intro frames.
      val frameMs = if (effectiveDur > MIN_FRAME_TIME_MS * 2) {
        (effectiveDur * 0.15).toLong().coerceIn(MIN_FRAME_TIME_MS, effectiveDur - MIN_FRAME_TIME_MS)
      } else {
        0L
      }
      val timeUs = frameMs * 1_000L

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && rawW > 0 && rawH > 0) {
        val scale = targetWidthPx.toFloat() / rawW.toFloat()
        val dstW = targetWidthPx.coerceAtLeast(160)
        val dstH = (rawH * scale).roundToInt().coerceAtLeast(90)
        retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, dstW, dstH)
          ?: retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, dstW, dstH)
      } else {
        val full = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        full?.let { scaleBitmap(it, targetWidthPx) }
      }
    } catch (_: Exception) {
      null
    } finally {
      runCatching { retriever.release() }
    }

    if (bitmap != null) {
      thumbnailCache.put(key, bitmap)
    }
    bitmap
  }

  suspend fun inspectSingleUri(
    context: Context,
    uri: Uri,
    fallbackTitle: String = "",
    playedPositionMs: Long = 0L,
  ): MediaVideoItem = withContext(Dispatchers.IO) {
    var displayName = fallbackTitle
    var sizeBytes = 0L
    var dateModifiedMs = 0L
    var durationMs = 0L
    var width = 0
    var height = 0
    var fullPath: String? = if (uri.scheme == "file") uri.path else null

    if (uri.scheme == "content") {
      runCatching {
        val projection = arrayOf(
          OpenableColumns.DISPLAY_NAME,
          OpenableColumns.SIZE,
          MediaStore.MediaColumns.DATE_MODIFIED,
          MediaStore.Video.Media.DURATION,
          MediaStore.Video.Media.WIDTH,
          MediaStore.Video.Media.HEIGHT,
          @Suppress("DEPRECATION")
          MediaStore.Video.Media.DATA,
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val durIdx = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val widthIdx = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightIdx = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            @Suppress("DEPRECATION")
            val dataIdx = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

            if (nameIdx >= 0 && !cursor.isNull(nameIdx)) displayName = cursor.getString(nameIdx)
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            if (modIdx >= 0 && !cursor.isNull(modIdx)) {
              val rawMod = cursor.getLong(modIdx)
              dateModifiedMs = if (rawMod in 1L..9_999_999_999L) rawMod * 1_000L else rawMod
            }
            if (durIdx >= 0 && !cursor.isNull(durIdx)) durationMs = cursor.getLong(durIdx)
            if (widthIdx >= 0 && !cursor.isNull(widthIdx)) width = cursor.getInt(widthIdx)
            if (heightIdx >= 0 && !cursor.isNull(heightIdx)) height = cursor.getInt(heightIdx)
            if (dataIdx >= 0 && !cursor.isNull(dataIdx)) fullPath = cursor.getString(dataIdx)
          }
        }
      }
    } else if (uri.scheme == "file") {
      val localPath = fullPath
      if (localPath != null) {
        runCatching {
          val file = File(localPath)
          if (displayName.isBlank()) displayName = file.name
          sizeBytes = file.length()
          dateModifiedMs = file.lastModified()
        }
      }
    }

    if (displayName.isBlank()) {
      displayName = uri.lastPathSegment?.substringAfterLast('/') ?: fallbackTitle.ifBlank { uri.toString() }
    }
    val ext = displayName.substringAfterLast('.', "").takeIf { it != displayName }?.lowercase(Locale.US).orEmpty()
    val parsed = MediaFilenameParser.parse(displayName)
    val folderPath = fullPath?.substringBeforeLast('/', "").orEmpty()
    val folderName = folderPath.substringAfterLast('/', "").ifBlank { uri.host.orEmpty() }

    val snapshot = extractMetadata(
      context = context,
      uri = uri,
      displayName = displayName,
      extension = ext,
      fallbackWidth = width,
      fallbackHeight = height,
      fallbackDurationMs = durationMs,
      sizeBytes = sizeBytes,
      dateModifiedMs = dateModifiedMs,
      fullPath = fullPath,
    )

    val baseItem = MediaVideoItem(
      id = uri.toString().hashCode().toLong(),
      uri = uri,
      displayName = displayName,
      title = parsed.title.ifBlank { displayName },
      year = parsed.year,
      seasonEpisodeTag = parsed.seasonEpisodeTag,
      folderPath = folderPath,
      folderName = folderName,
      extension = ext,
      sizeBytes = sizeBytes,
      dateModifiedMs = dateModifiedMs,
      durationMs = durationMs,
      playedPositionMs = playedPositionMs,
      width = width,
      height = height,
      fullPath = fullPath ?: uri.toString(),
    )
    mergeSnapshot(baseItem, snapshot)
  }

  private fun isLocalScheme(uri: Uri): Boolean = uri.scheme == "content" || uri.scheme == "file"

  private fun scaleBitmap(source: Bitmap, targetWidthPx: Int): Bitmap {
    if (source.width <= targetWidthPx || source.width <= 0 || source.height <= 0) return source
    val scale = targetWidthPx.toFloat() / source.width.toFloat()
    val dstH = (source.height * scale).roundToInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(source, targetWidthPx, dstH, true)
    if (scaled != source) source.recycle()
    return scaled
  }

  private fun detectHdrAndBitDepth(mime: String, format: MediaFormat): Pair<String?, Int> {
    var hdr: String? = null
    var depth = 0

    if (mime == "video/dolby-vision") {
      hdr = "Dolby Vision"
      depth = 10
    }

    val colorTransfer = format.safeInt(MediaFormat.KEY_COLOR_TRANSFER)
    when (colorTransfer) {
      MediaFormat.COLOR_TRANSFER_ST2084 -> {
        if (hdr == null) hdr = "HDR10"
        if (depth == 0) depth = 10
      }
      MediaFormat.COLOR_TRANSFER_HLG -> {
        if (hdr == null) hdr = "HLG"
        if (depth == 0) depth = 10
      }
    }

    if (format.containsKey("hdr10-plus-info") && hdr != "Dolby Vision") {
      hdr = "HDR10+"
      if (depth == 0) depth = 10
    }

    val profile = format.safeInt(MediaFormat.KEY_PROFILE)
    when {
      mime.contains("hevc") -> {
        when (profile) {
          HEVC_PROFILE_MAIN_10_HDR10_PLUS -> {
            hdr = hdr ?: "HDR10+"
            depth = 10
          }
          HEVC_PROFILE_MAIN_10_HDR10 -> {
            hdr = hdr ?: "HDR10"
            depth = 10
          }
          HEVC_PROFILE_MAIN_10 -> {
            depth = maxOf(depth, 10)
          }
        }
      }
      mime.contains("av01") || mime.contains("av1") -> {
        when (profile) {
          AV1_PROFILE_MAIN_10_HDR10_PLUS -> {
            hdr = hdr ?: "HDR10+"
            depth = 10
          }
          AV1_PROFILE_MAIN_10_HDR10 -> {
            hdr = hdr ?: "HDR10"
            depth = 10
          }
          AV1_PROFILE_MAIN_10 -> {
            depth = maxOf(depth, 10)
          }
        }
      }
      mime.contains("vp9") -> {
        when (profile) {
          VP9_PROFILE_2_HDR10_PLUS -> {
            hdr = hdr ?: "HDR10+"
            depth = 10
          }
          VP9_PROFILE_2_HDR -> {
            hdr = hdr ?: "HDR10"
            depth = 10
          }
          VP9_PROFILE_2 -> {
            depth = maxOf(depth, 10)
          }
        }
      }
    }

    return hdr to depth
  }

  private fun inferHdrFromFilename(name: String): String? {
    val parts = mutableListOf<String>()
    if (dvNameRegex.containsMatchIn(name)) parts += "Dolby Vision"
    when {
      hdr10PlusNameRegex.containsMatchIn(name) -> parts += "HDR10+"
      hdr10NameRegex.containsMatchIn(name) -> parts += "HDR10"
      hlgNameRegex.containsMatchIn(name) -> parts += "HLG"
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" / ")
  }

  private fun isSubtitleMime(mime: String): Boolean = mime.startsWith("text/") ||
    mime == "application/x-subrip" ||
    mime == "application/ttml+xml" ||
    mime.contains("subtitle") ||
    mime.contains("pgs") ||
    mime.contains("vobsub") ||
    mime.contains("cea-")

  private fun MediaFormat.safeString(key: String): String? =
    if (containsKey(key)) runCatching { getString(key) }.getOrNull() else null

  private fun MediaFormat.safeInt(key: String): Int =
    if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(0) else 0

  private fun MediaFormat.safeLong(key: String): Long =
    if (containsKey(key)) {
      runCatching { getLong(key) }.getOrElse {
        runCatching { getInteger(key).toLong() }.getOrDefault(0L)
      }
    } else {
      0L
    }

  private fun MediaFormat.safeFrameRate(): Float {
    if (!containsKey(MediaFormat.KEY_FRAME_RATE)) return 0f
    return runCatching { getFloat(MediaFormat.KEY_FRAME_RATE) }.getOrElse {
      runCatching { getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }.getOrDefault(0f)
    }
  }
}

/**
 * Safe reflective bridge over `net.mediaarea.mediainfo.lib.MediaInfo` so the build never breaks
 * if library overloads shift across versions of `mediainfo-android`.
 */
private object MediaInfoReflectiveReader {

  private class ReflectedApi(
    val mediaInfoClass: Class<*>,
    val openPathMethod: Method,
    val getParamMethod: Method,
    val countGetMethod: Method?,
    val closeMethod: Method,
    val generalKind: Any,
    val videoKind: Any,
    val audioKind: Any,
    val textKind: Any?,
  )

  @Volatile
  private var apiLookupAttempted = false

  @Volatile
  private var cachedApi: ReflectedApi? = null

  fun read(path: String): MediaMetadataInfo? {
    val api = getApi() ?: return null
    val instance = runCatching { api.mediaInfoClass.getDeclaredConstructor().newInstance() }.getOrNull()
      ?: return null
    return try {
      val opened = api.openPathMethod.invoke(instance, path)
      val openSuccess = when (opened) {
        is Number -> opened.toLong() > 0L
        is Boolean -> opened
        else -> true
      }
      if (!openSuccess) return null

      fun getStr(kind: Any, param: String): String =
        runCatching { (api.getParamMethod.invoke(instance, kind, 0, param) as? String)?.trim().orEmpty() }
          .getOrDefault("")

      fun getCount(kind: Any?): Int {
        if (kind == null || api.countGetMethod == null) return 0
        return runCatching { (api.countGetMethod.invoke(instance, kind) as? Number)?.toInt() ?: 0 }
          .getOrDefault(0)
      }

      fun parseIntLoose(raw: String): Int =
        raw.substringBefore('/').replace(" ", "").toDoubleOrNull()?.toInt() ?: 0

      fun parseLongLoose(raw: String): Long =
        raw.substringBefore('/').replace(" ", "").toDoubleOrNull()?.toLong() ?: 0L

      val width = parseIntLoose(getStr(api.videoKind, "Width"))
      val height = parseIntLoose(getStr(api.videoKind, "Height"))
      val frameRate = getStr(api.videoKind, "FrameRate").substringBefore('/').replace(" ", "").toFloatOrNull() ?: 0f
      val videoBitrate = parseLongLoose(getStr(api.videoKind, "BitRate"))
      val bitDepth = parseIntLoose(getStr(api.videoKind, "BitDepth"))
      val videoFormat = getStr(api.videoKind, "Format").ifBlank { getStr(api.videoKind, "CodecID") }
      val hdrCommercial = getStr(api.videoKind, "HDR_Format_Commercial")
        .ifBlank { getStr(api.videoKind, "HDR_Format") }
      val transferCharacteristics = getStr(api.videoKind, "transfer_characteristics")
      val hdr = hdrCommercial.ifBlank {
        when {
          transferCharacteristics.contains("PQ", ignoreCase = true) ||
            transferCharacteristics.contains("2084") -> "HDR10"
          transferCharacteristics.contains("HLG", ignoreCase = true) -> "HLG"
          else -> ""
        }
      }.ifBlank { null }

      val audioFormat = getStr(api.audioKind, "Format")
      val audioCommercial = getStr(api.audioKind, "Format_Commercial_IfAny")
      val audioAdditional = getStr(api.audioKind, "Format_AdditionalFeatures")
      val audioHint = listOf(audioFormat, audioCommercial, audioAdditional).filter { it.isNotBlank() }.joinToString(" ")
      val audioChannels = parseIntLoose(getStr(api.audioKind, "Channel(s)"))
      val audioBitrate = parseLongLoose(getStr(api.audioKind, "BitRate"))
      val audioSampleRate = parseIntLoose(getStr(api.audioKind, "SamplingRate"))

      val overallBitrate = parseLongLoose(getStr(api.generalKind, "OverallBitRate"))
      val durationMs = parseLongLoose(getStr(api.generalKind, "Duration"))
      val textCount = getCount(api.textKind)

      MediaMetadataInfo(
        width = width,
        height = height,
        frameRate = frameRate,
        videoBitrateBps = videoBitrate,
        audioBitrateBps = audioBitrate,
        totalBitrateBps = overallBitrate,
        videoCodec = audioVideoFallback(videoFormat),
        audioCodec = audioVideoFallback(audioCommercial.ifBlank { audioFormat }),
        audioChannels = audioChannels,
        audioSampleRateHz = audioSampleRate,
        audioFormatHint = audioHint,
        bitDepth = bitDepth,
        hdrFormat = hdr,
        subtitleCount = textCount,
        durationMs = durationMs,
      )
    } catch (_: Exception) {
      null
    } finally {
      runCatching { api.closeMethod.invoke(instance) }
    }
  }

  private fun audioVideoFallback(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() }

  private fun getApi(): ReflectedApi? {
    if (apiLookupAttempted) return cachedApi
    synchronized(this) {
      if (apiLookupAttempted) return cachedApi
      apiLookupAttempted = true
      cachedApi = runCatching {
        val miClass = Class.forName("net.mediaarea.mediainfo.lib.MediaInfo")
        val streamKindClass = Class.forName("net.mediaarea.mediainfo.lib.StreamKind")
        val constants = streamKindClass.enumConstants ?: return@runCatching null

        fun findKind(name: String): Any? = constants.firstOrNull { (it as? Enum<*>)?.name.equals(name, true) }

        val general = findKind("General") ?: return@runCatching null
        val video = findKind("Video") ?: return@runCatching null
        val audio = findKind("Audio") ?: return@runCatching null
        val text = findKind("Text")

        val openMethod = miClass.methods.firstOrNull {
          it.name.equals("Open", ignoreCase = true) &&
            it.parameterTypes.size == 1 &&
            it.parameterTypes[0] == String::class.java
        } ?: return@runCatching null

        val getMethod = miClass.methods.firstOrNull {
          it.name.equals("Get", ignoreCase = true) &&
            it.parameterTypes.size == 3 &&
            it.parameterTypes[0] == streamKindClass &&
            it.parameterTypes[1] == Int::class.javaPrimitiveType &&
            it.parameterTypes[2] == String::class.java
        } ?: return@runCatching null

        val countMethod = miClass.methods.firstOrNull {
          it.name.equals("Count_Get", ignoreCase = true) &&
            it.parameterTypes.size == 1 &&
            it.parameterTypes[0] == streamKindClass
        }

        val closeMethod = miClass.methods.firstOrNull {
          it.name.equals("Close", ignoreCase = true) && it.parameterTypes.isEmpty()
        } ?: return@runCatching null

        ReflectedApi(
          mediaInfoClass = miClass,
          openPathMethod = openMethod,
          getParamMethod = getMethod,
          countGetMethod = countMethod,
          closeMethod = closeMethod,
          generalKind = general,
          videoKind = video,
          audioKind = audio,
          textKind = text,
        )
      }.getOrNull()
      return cachedApi
    }
  }
}
