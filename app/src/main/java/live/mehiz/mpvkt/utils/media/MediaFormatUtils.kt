package live.mehiz.mpvkt.utils.media

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object MediaFormatUtils {

  private val dateFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
  }

  fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "0s"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
      hours > 0L -> String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
      minutes > 0L -> String.format(Locale.US, "%d:%02d", minutes, seconds)
      else -> "${seconds}s"
    }
  }

  fun formatPlayedProgress(playedPositionMs: Long, durationMs: Long): String {
    if (playedPositionMs <= 0L || durationMs <= 0L) return ""
    val clamped = playedPositionMs.coerceAtMost(durationMs)
    return "${formatDuration(clamped)} / ${formatDuration(durationMs)}"
  }

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    val tb = gb * 1024.0
    return when {
      bytes >= tb -> String.format(Locale.US, "%.2f TB", bytes / tb)
      bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
      bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
      bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
      else -> "$bytes B"
    }
  }

  fun formatResolution(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return ""
    val label = formatResolutionShort(width, height)
    return if (label.isNotEmpty()) "$label (${width}×${height})" else "${width}×${height}"
  }

  fun formatResolutionShort(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return ""
    val maxDim = maxOf(width, height)
    val minDim = minOf(width, height)
    return when {
      maxDim >= 7600 || minDim >= 4200 -> "8K"
      maxDim >= 3800 || minDim >= 2100 -> "4K"
      maxDim >= 2500 || minDim >= 1400 -> "1440p"
      maxDim >= 1900 || minDim >= 1000 -> "1080p"
      maxDim >= 1200 || minDim >= 700 -> "720p"
      maxDim >= 640 || minDim >= 360 -> "SD"
      else -> "SD"
    }
  }

  fun formatAspectRatio(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return ""
    val ratio = width.toDouble() / height.toDouble()
    val known = listOf(
      2.39 to "2.39:1",
      2.35 to "2.35:1",
      2.20 to "2.20:1",
      2.00 to "2:1",
      1.85 to "1.85:1",
      16.0 / 9.0 to "16:9",
      16.0 / 10.0 to "16:10",
      3.0 / 2.0 to "3:2",
      4.0 / 3.0 to "4:3",
      1.0 to "1:1",
      9.0 / 16.0 to "9:16",
      9.0 / 19.5 to "9:19.5",
      9.0 / 20.0 to "9:20",
    )
    known.firstOrNull { abs(ratio - it.first) < 0.025 }?.let { return it.second }
    val g = gcd(width, height)
    val rw = width / g
    val rh = height / g
    return if (rw <= 32 && rh <= 32) {
      "$rw:$rh"
    } else {
      String.format(Locale.US, "%.2f:1", ratio)
    }
  }

  fun formatFrameRate(fps: Float): String {
    if (!fps.isFinite() || fps <= 0f) return ""
    val standard = listOf(
      23.976f to "23.976 fps",
      24f to "24 fps",
      25f to "25 fps",
      29.97f to "29.97 fps",
      30f to "30 fps",
      48f to "48 fps",
      50f to "50 fps",
      59.94f to "59.94 fps",
      60f to "60 fps",
      90f to "90 fps",
      120f to "120 fps",
    )
    standard.firstOrNull { abs(fps - it.first) < 0.02f }?.let { return it.second }
    val rounded = fps.roundToInt()
    return if (abs(fps - rounded) < 0.01f) {
      "$rounded fps"
    } else {
      String.format(Locale.US, "%.3f fps", fps).trimEnd('0').trimEnd('.')
        .let { if (it.endsWith("fps")) it else "$it fps" }
    }
  }

  fun formatBitrate(bps: Long): String {
    if (bps <= 0L) return ""
    return when {
      bps >= 1_000_000L -> String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0)
      bps >= 1_000L -> String.format(Locale.US, "%d kbps", (bps / 1_000.0).roundToInt())
      else -> "$bps bps"
    }
  }

  fun formatSampleRate(sampleRateHz: Int): String {
    if (sampleRateHz <= 0) return ""
    val khz = sampleRateHz / 1000.0
    val rounded = khz.roundToInt()
    return if (abs(khz - rounded) < 0.01) {
      "$rounded kHz"
    } else {
      String.format(Locale.US, "%.1f kHz", khz)
    }
  }

  fun formatDateModified(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    return runCatching {
      val formatter = dateFormatter.get() ?: SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
      formatter.format(Date(timestampMs))
    }.getOrDefault("")
  }

  fun formatChannels(channelCount: Int): String = when {
    channelCount <= 0 -> ""
    channelCount == 1 -> "1.0"
    channelCount == 2 -> "2.0"
    channelCount == 3 -> "2.1"
    channelCount == 4 -> "4.0"
    channelCount == 5 -> "4.1"
    channelCount == 6 -> "5.1"
    channelCount == 7 -> "6.1"
    channelCount == 8 -> "7.1"
    else -> "$channelCount.0"
  }

  private fun gcd(a: Int, b: Int): Int {
    var x = abs(a)
    var y = abs(b)
    while (y != 0) {
      val t = x % y
      x = y
      y = t
    }
    return if (x == 0) 1 else x
  }
}
