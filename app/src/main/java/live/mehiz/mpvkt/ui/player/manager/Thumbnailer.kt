package live.mehiz.mpvkt.ui.player.manager

import android.content.Context
import android.net.Uri
import android.view.Surface
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.prop
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import live.mehiz.mpvkt.preferences.DecoderPreferences
import live.mehiz.mpvkt.ui.player.openContentFd
import kotlin.time.Duration.Companion.seconds

class Thumbnailer(
  private val mainMpv: MPV,
  private val context: Context,
  private val decoderPreferences: DecoderPreferences,
  scope: CoroutineScope,
) {
  // mpv work runs on this single thread
  private val dispatcher = Dispatchers.IO.limitedParallelism(1)
  private val scope = CoroutineScope(scope.coroutineContext + dispatcher)
  private val lock = Any()

  private var mpv: MPV? = null
  private var surface: Surface? = null
  private var surfaceSize = "0x0"
  private var loadedSourceKey: String? = null
  @Volatile private var closed = false

  /** Uri the main player was opened with: fd:// can't be shared, so content:// gets reopened. */
  @Volatile
  var sourceUri: Uri? = null

  private val requested = MutableStateFlow<Int?>(null)
  private val surfaceReady = MutableStateFlow(false)
  private val _aspect = MutableStateFlow<Float?>(null)

  @Volatile private var mainPath: String? = null
  @Volatile private var mainDemuxerViaNetwork = false
  @Volatile private var mainHasVideoTrack = false
  @Volatile private var mainVideoIsImage = false

  val aspect = _aspect.asStateFlow()

  init {
    mainMpv.propFlow<String>("path")
      .onEach { mainPath = it }
      .launchIn(this.scope)
    mainMpv.propFlow<Boolean>("demuxer-via-network")
      .onEach { mainDemuxerViaNetwork = it == true }
      .launchIn(this.scope)
    mainMpv.propFlow<String>("current-tracks/video/id")
      .onEach { mainHasVideoTrack = it != null }
      .launchIn(this.scope)
    mainMpv.propFlow<Boolean>("current-tracks/video/image")
      .onEach { mainVideoIsImage = it == true }
      .launchIn(this.scope)
    mainMpv.eventFlow
      .filter { it.first == MPV.mpvEvent.MPV_EVENT_FILE_LOADED }
      .onEach { onMainFileLoaded() }
      .launchIn(this.scope)
    // Lazy-creates the lightweight SW OpenGL thumbnailer only on active scrub with an attached surface.
    combine(requested, surfaceReady) { seconds, ready ->
      if (ready && seconds != null) seconds else null
    }
      .filterNotNull()
      .onEach(::seek)
      .launchIn(this.scope)
  }

  // Which second to show? set to null when not previewing
  fun request(seconds: Int?) {
    requested.value = seconds
  }

  fun attachSurface(surface: Surface, width: Int, height: Int) = synchronized(lock) {
    this.surface = surface
    surfaceSize = "${width}x$height"
    mpv?.attach()
    surfaceReady.value = true
    Unit
  }

  fun resizeSurface(width: Int, height: Int) = synchronized(lock) {
    if (width <= 0 || height <= 0) return@synchronized
    val nextSize = "${width}x$height"
    if (nextSize == surfaceSize) return@synchronized
    surfaceSize = nextSize
    mpv?.prop("android-surface-size", surfaceSize)
    Unit
  }

  fun detachSurface() = synchronized(lock) {
    surfaceReady.value = false
    surface = null
    mpv?.run {
      prop("vo", "null")
      prop("force-window", "no")
      detachSurface()
    }
    Unit
  }

  fun close() {
    closed = true
    surfaceReady.value = false
    synchronized(lock) { surface = null }
    CoroutineScope(dispatcher).launch {
      synchronized(lock) {
        loadedSourceKey = null
        mpv?.close()
        mpv = null
      }
    }
  }

  private fun MPV.attach() {
    attachSurface(surface ?: return)
    prop("android-surface-size", surfaceSize)
    prop("force-window", "yes")
    // Keep thumbnailer on lightweight OpenGL so it never competes with main gpu-next Vulkan HDR swapchain.
    prop("vo", "gpu")
  }

  private fun onMainFileLoaded() {
    requested.value = null
    _aspect.value = null
    loadedSourceKey = null
    synchronized(lock) { mpv }?.command("stop")
  }

  private fun currentSourceKey(): String? {
    val path = mainPath ?: return null
    if (path.contains("://") && !path.startsWith("fd") && !path.startsWith("file://")) return null
    if (mainDemuxerViaNetwork || !mainHasVideoTrack || mainVideoIsImage) return null
    return if (path.startsWith("fd")) {
      sourceUri?.takeIf { it.scheme == "content" }?.toString()
    } else {
      path
    }
  }

  private fun resolveSourceFile(): String? {
    val path = mainPath ?: return null
    // local video only, like thumbfast's defaults: no network streams, audio files or cover art
    return when {
      path.contains("://") && !path.startsWith("fd") && !path.startsWith("file://") -> null
      mainDemuxerViaNetwork -> null
      !mainHasVideoTrack -> null
      mainVideoIsImage -> null

      // our own fd, closed by mpv on unload
      path.startsWith("fd") ->
        sourceUri?.takeIf { it.scheme == "content" }?.openContentFd(context)?.replace("fd://", "fdclose://")

      else -> path
    }
  }

  private fun getOrCreateInstance(): MPV? {
    synchronized(lock) {
      if (closed || surface == null) return null
      mpv?.let { return it }
    }
    val created = runCatching { createInstance() }.getOrNull() ?: return null
    var discard = false
    synchronized(lock) {
      if (closed || surface == null || mpv != null) {
        discard = true
      } else {
        mpv = created
        created.attach()
      }
    }
    if (discard) {
      runCatching { created.close() }
      return synchronized(lock) { if (closed) null else mpv }
    }
    return created
  }

  private fun MPV.setOpt(name: String, value: String) {
    runCatching { setOptionString(name, value) }
  }

  private fun createInstance(): MPV {
    // empty config dir so the user's mpv.conf and scripts don't run in here
    val dir = context.cacheDir.resolve("thumbnailer").apply { mkdirs() }.path
    return MPV(context, configDir = dir, cacheDir = dir).apply {
      setOpt("profile", "fast")
      setOpt("msg-level", "all=error")
      // idle=yes so it never shuts down automatically
      setOpt("idle", "yes")
      setOpt("keep-open", "always")
      setOpt("vo", "null")
      // Lightweight OpenGL context: never share/compete with main Vulkan gpu-next HDR pipeline.
      setOpt("gpu-api", "opengl")
      setOpt("gpu-context", "android")
      setOpt("opengl-es", "yes")
      // Always software-decode thumbnails so VDEC slots stay exclusively for main playback.
      setOpt("hwdec", "no")
      setOpt("vd-lavc-threads", "2")
      setOpt("vd-lavc-skiploopfilter", "all")
      setOpt("vd-lavc-fast", "yes")
      setOpt("vd-lavc-o", "lowres=2")
      setOpt("vd-lavc-dr", "no")
      setOpt("hr-seek", "no")
      setOpt("audio", "no")
      setOpt("sub", "no")
      setOpt("sid", "no")
      setOpt("aid", "no")
      if (decoderPreferences.useYUV420P.get()) setOpt("vf", "format=yuv420p")
      setOpt("vd-lavc-film-grain", "cpu")
      setOpt("scale", "bilinear")
      setOpt("dscale", "bilinear")
      setOpt("cscale", "bilinear")
      prop("pause", true)
      propFlow<Boolean>("pause")
        .onEach { if (it == false) prop("pause", true) }
        .launchIn(scope)
    }
  }

  // throttle requests
  private suspend fun seek(seconds: Int) {
    if (closed) return
    val sourceKey = currentSourceKey() ?: return
    val instance = getOrCreateInstance() ?: return
    if (loadedSourceKey != sourceKey) {
      val file = resolveSourceFile()
      if (file == null) {
        instance.command("stop")
        loadedSourceKey = null
        return
      }
      val loaded = withTimeoutOrNull(3.seconds) {
        instance.eventFlow
          .onSubscription { instance.command("loadfile", file) }
          .first { it.first == MPV.mpvEvent.MPV_EVENT_FILE_LOADED }
      }
      if (loaded == null) return
      loadedSourceKey = sourceKey
    }
    val targetSeconds = requested.value ?: return
    val restarted = withTimeoutOrNull(2.seconds) {
      instance.eventFlow
        .onSubscription { instance.command("seek", targetSeconds.toString(), "absolute+keyframes") }
        .first { it.first == MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART }
    }
    if (restarted != null) _aspect.value = instance.getPropertyFloat("video-params/aspect")
  }
}
