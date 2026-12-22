package live.mehiz.mpvkt.ui.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.view.Surface
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.text.isDigitsOnly
import androidx.media.AudioAttributesCompat
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import androidx.media.MediaBrowserServiceCompat
import androidx.media.session.MediaButtonReceiver
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.Utils
import `is`.xyz.mpv.prop
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.database.entities.PlaybackStateEntity
import live.mehiz.mpvkt.ui.player.controls.components.panels.toColorHexString
import live.mehiz.mpvkt.ui.player.manager.PlayerManager
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

@Suppress("TooManyFunctions", "LargeClass")
class MediaPlaybackService : MediaBrowserServiceCompat() {
  companion object {
    private const val NOTIFICATION_ID = 69420
    private const val NOTIFICATION_CHANNEL_ID = "mpvkt_playback_channel"

    private const val HWDEC_MODE_DIRECT = "mediacodec"
    private const val HWDEC_MODE_COPY = "mediacodec-copy"
    private const val HWDEC_MODE_SW = "no"
    private const val HWDEC_FLAG_COPY = 1 shl 0
    private const val HWDEC_FLAG_DIRECT = 1 shl 1
    private const val HWDEC_FLAG_SW = 1 shl 2
    private const val HWDEC_FALLBACK_DEBOUNCE_MS = 3000L
    private const val HWDEC_MAX_TRANSITIONS_PER_FILE = 2

    const val ACTION_PLAY = "live.mehiz.mpvkt.action.PLAY"
    const val ACTION_PAUSE = "live.mehiz.mpvkt.action.PAUSE"
    const val ACTION_STOP = "live.mehiz.mpvkt.action.STOP"
    const val ACTION_SKIP_FORWARD = "live.mehiz.mpvkt.action.SKIP_FORWARD"
    const val ACTION_SKIP_BACKWARD = "live.mehiz.mpvkt.action.SKIP_BACKWARD"
  }

  inner class MediaPlaybackBinder : Binder() {
    val service: MediaPlaybackService get() = this@MediaPlaybackService
  }

  private val playerPreferences = App.graph.playerPreferences
  private val gesturePreferences = App.graph.gesturePreferences
  private val audioPreferences = App.graph.audioPreferences
  private val subtitlesPreferences = App.graph.subtitlesPreferences
  private val decoderPreferences = App.graph.decoderPreferences
  private val advancedPreferences = App.graph.advancedPreferences
  private val playbackStateRepository = App.graph.playbackStateRepository
  private val fileManager = App.graph.fileManager

  private val binder = MediaPlaybackBinder()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  // not tied to [scope], a state save started right before onDestroy must still finish
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  lateinit var mpv: MPV
    private set

  lateinit var playerManager: PlayerManager
    private set

  private val _closeRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

  /** Emits when playback was stopped from outside the activity (notification, media session). */
  val closeRequests = _closeRequests.asSharedFlow()

  @Volatile
  var fileName = ""
    private set
  private var playIntent: Intent? = null
  private var pendingFile: String? = null
  @Volatile private var hasSurface = false
  private var voNeedsRestore = false
  private var voInUse = "gpu-next"
  @Volatile var isHdrPassthroughSupported = false
    private set
  @Volatile private var isForeground = false
  @Volatile private var isStopping = false
  @Volatile private var cachedMediaArtist: String? = null
  @Volatile private var userConfiguredHwdecOption: String = Decoder.SW.value
  @Volatile private var cachedHwdecOption: String = Decoder.SW.value
  @Volatile private var hwdecFallbackEchoes: Set<String> = emptySet()
  @Volatile private var lastDisplayRefreshRate: Float = 0f
  @Volatile var cachedVideoAspect: Double? = null
    private set
  @Volatile var cachedVideoRotate: Int = 0
    private set

  private val fileLoadEpoch = AtomicLong(0L)
  private var hwdecAttemptedMask = 0
  private var hwdecTransitionsForEpoch = 0
  private var hwdecAttemptEpoch = -1L
  private var hwdecActiveMode: String? = null
  private var hwdecFallbackJob: Job? = null

  private val _isFileLoaded = MutableStateFlow(false)
  private val _surfaceAttached = MutableStateFlow(false)
  private val _hwdecCurrent = MutableStateFlow("")
  private val _isSeeking = MutableStateFlow(false)

  private var paused: Boolean
    get() = if (::playerManager.isInitialized) playerManager.playback.paused.value else true
    set(value) {
      if (::playerManager.isInitialized) {
        playerManager.playback.setPaused(value)
      } else if (::mpv.isInitialized && mpv.isInitialized) {
        runCatching { mpv.prop("pause", value) }
      }
    }

  private val mediaTitle: String?
    get() = if (::playerManager.isInitialized) {
      playerManager.playback.mediaTitle.value.ifBlank { null }
    } else {
      null
    }
  private val mediaArtist: String? get() = cachedMediaArtist
  private val durationMs: Long
    get() = if (::playerManager.isInitialized) playerManager.playback.duration.value * 1000L else 0L
  private var positionMs: Long
    get() = if (::playerManager.isInitialized) playerManager.playback.position.value * 1000L else 0L
    set(value) {
      if (::playerManager.isInitialized) {
        playerManager.asyncWriter.submitCommand("seek", (value / 1000f).toString(), "absolute")
      } else if (::mpv.isInitialized && mpv.isInitialized) {
        runCatching { mpv.command("seek", (value / 1000f).toString(), "absolute") }
      }
    }

  private lateinit var mediaSession: MediaSessionCompat
  @Volatile private var mediaThumbnail: Bitmap? = null

  private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
  private var audioFocusRequest: AudioFocusRequestCompat? = null
  private var hasAudioFocus = false
  private var resumeOnFocusGain = false
  private var isDucked = false
  private var preDuckVolume: Int? = null
  private var noisyRegistered = false

  private val noisyReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && ::mpv.isInitialized && mpv.isInitialized) {
        setPausedWithFocus(true)
      }
    }
  }

  private fun setNoisyReceiverRegistered(registered: Boolean) {
    if (registered && !noisyRegistered) {
      runCatching {
        ContextCompat.registerReceiver(
          this,
          noisyReceiver,
          IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
          ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        noisyRegistered = true
      }
    } else if (!registered && noisyRegistered) {
      noisyRegistered = false
      runCatching { unregisterReceiver(noisyReceiver) }
    }
  }

  override fun onCreate() {
    super.onCreate()
    setupMPV()
    setupMediaSession()
    createNotificationChannel()

    mpv.propFlow<Boolean>("pause")
      .onEach { isPaused ->
        if (isPaused == false) {
          setNoisyReceiverRegistered(true)
          if (!hasAudioFocus) requestAudioFocus()
        } else {
          setNoisyReceiverRegistered(false)
        }
        updatePlaybackState()
        updateNotification()
        scheduleHwdecFallbackCheck()
      }
      .launchIn(scope)
    mpv.propFlow<String>("metadata/artist")
      .onEach { artist ->
        cachedMediaArtist = artist
        updateMediaSessionMetadata()
        updateNotification()
      }
      .launchIn(scope)
    mpv.propFlow<String>("media-title")
      .onEach {
        updateMediaSessionMetadata()
        updateNotification()
      }
      .launchIn(scope)
    merge(mpv.propFlow<Long>("time-pos"), mpv.propFlow<Long>("duration"))
      .onEach { updatePlaybackState() }
      .launchIn(scope)
    mpv.propFlow<String>("vo")
      .onEach { vo ->
        if (hasSurface && (vo == "gpu-next" || vo == "gpu")) voInUse = vo
      }
      .launchIn(scope)
    mpv.propFlow<Double>("video-params/aspect")
      .onEach { cachedVideoAspect = it }
      .launchIn(scope)
    mpv.propFlow<Int>("video-params/rotate")
      .onEach { cachedVideoRotate = it ?: 0 }
      .launchIn(scope)
    mpv.propFlow<String>("hwdec")
      .onEach { raw ->
        if (raw != null) {
          cachedHwdecOption = raw
          if (raw !in hwdecFallbackEchoes) {
            userConfiguredHwdecOption = raw
          }
          val resolved = resolveRequestedHwdecMode(raw)
          if (hwdecTransitionsForEpoch == 0 || (hwdecAttemptedMask and hwdecFlag(resolved)) == 0) {
            hwdecActiveMode = resolved
            if (hwdecTransitionsForEpoch == 0) {
              hwdecAttemptedMask = hwdecFlag(resolved)
            }
          }
          scheduleHwdecFallbackCheck()
        }
      }
      .launchIn(scope)
    mpv.propFlow<String>("hwdec-current")
      .onEach { current ->
        _hwdecCurrent.value = current.orEmpty()
        scheduleHwdecFallbackCheck()
      }
      .launchIn(scope)
    mpv.propFlow<Boolean>("seeking")
      .onEach { seeking ->
        _isSeeking.value = seeking == true
        scheduleHwdecFallbackCheck()
      }
      .launchIn(scope)
    playerManager.playback.pausedForCache
      .onEach { scheduleHwdecFallbackCheck() }
      .launchIn(scope)
    playerManager.playback.position
      .map { it >= 2 }
      .distinctUntilChanged()
      .onEach { scheduleHwdecFallbackCheck() }
      .launchIn(scope)
    mpv.eventFlow
      .onEach { (eventId, _) -> if (eventId == MPV.mpvEvent.MPV_EVENT_FILE_LOADED) onFileLoaded() }
      .launchIn(scope)
  }

  override fun onBind(intent: Intent): IBinder =
    if (intent.action == SERVICE_INTERFACE) super.onBind(intent)!! else binder

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    MediaButtonReceiver.handleIntent(mediaSession, intent)
    when (intent?.action) {
      ACTION_PLAY -> setPausedWithFocus(false)
      ACTION_PAUSE -> setPausedWithFocus(true)
      ACTION_STOP -> stopPlayback(fromOutside = true)
      ACTION_SKIP_FORWARD -> seekBy(1)
      ACTION_SKIP_BACKWARD -> seekBy(-1)
    }
    return START_NOT_STICKY
  }

  // swiped away from recents while nothing plays in the background: nobody can reach us anymore
  override fun onTaskRemoved(rootIntent: Intent?) {
    if (!isForeground) stopPlayback(fromOutside = true)
    super.onTaskRemoved(rootIntent)
  }

  override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: android.os.Bundle?) =
    BrowserRoot("root_id", null)

  override fun onLoadChildren(parentId: String, result: Result<MutableList<MediaBrowserCompat.MediaItem>>) {
    result.sendResult(mutableListOf())
  }

  override fun onDestroy() {
    hwdecFallbackJob?.cancel()
    hwdecFallbackJob = null
    scope.cancel()
    setNoisyReceiverRegistered(false)
    mediaSession.release()
    abandonAudioFocus()
    if (::playerManager.isInitialized) playerManager.thumbnailer.close()
    if (::mpv.isInitialized) mpv.close()
    super.onDestroy()
  }

  // playback
  fun play(intent: Intent) {
    val path = getPlayableUri(intent) ?: return
    if (fileName.isNotBlank()) saveState()
    val restoreHwdec = hwdecFallbackEchoes.isNotEmpty()
    hwdecFallbackEchoes = emptySet()
    cachedHwdecOption = userConfiguredHwdecOption
    resetHwdecFallback(fileLoadEpoch.incrementAndGet(), fileLoaded = false)
    if (restoreHwdec && ::playerManager.isInitialized) {
      playerManager.asyncWriter.setString("hwdec", userConfiguredHwdecOption)
    }
    if (::mpv.isInitialized && mpv.isInitialized) {
      runCatching { mpv.setPropertyString("force-media-title", "") }
    }
    refreshDisplayFpsOverride()
    mediaThumbnail = null
    playIntent = intent
    playerManager.thumbnailer.sourceUri = intent.data ?: intent.getParcelableExtra(Intent.EXTRA_STREAM)
    if (hasSurface) mpv.command("loadfile", path) else pendingFile = path
    requestAudioFocus()
    mediaSession.isActive = true
  }

  fun stopPlayback(fromOutside: Boolean = false) {
    if (isStopping) return
    isStopping = true
    hwdecFallbackJob?.cancel()
    hwdecFallbackJob = null
    saveState()
    setNoisyReceiverRegistered(false)
    abandonAudioFocus()
    mediaSession.isActive = false
    if (fromOutside) _closeRequests.tryEmit(Unit)
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  fun enterBackground() {
    if (isForeground || isStopping) return
    ServiceCompat.startForeground(
      this,
      NOTIFICATION_ID,
      createNotification(),
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
    )
    isForeground = true
    val grabEpoch = fileLoadEpoch.get()
    ioScope.launch {
      val thumb = if (::mpv.isInitialized && mpv.isInitialized) {
        runCatching { mpv.grabThumbnail(1080) }.getOrNull()
      } else {
        null
      } ?: return@launch
      scope.launch {
        if (!isForeground || isStopping || fileLoadEpoch.get() != grabEpoch) return@launch
        mediaThumbnail = thumb
        updateMediaSessionMetadata()
        updateNotification()
      }
    }
  }

  fun exitBackground() {
    if (!isForeground) return
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    isForeground = false
  }

  private fun seekBy(direction: Int) {
    positionMs += direction * gesturePreferences.doubleTapToSeekDuration.get() * 1000L
  }

  fun attachSurface(surface: Surface) {
    hasSurface = true
    _surfaceAttached.value = true
    mpv.attachSurface(surface)
    mpv.setPropertyString("force-window", "yes")
    val pending = pendingFile
    pendingFile = null
    if (voNeedsRestore || pending == null) {
      mpv.setPropertyString("vo", voInUse)
      voNeedsRestore = false
    }
    if (pending != null) {
      mpv.command("loadfile", pending)
    }
    refreshDisplayFpsOverride()
    scheduleHwdecFallbackCheck()
  }

  fun resizeSurface(width: Int, height: Int) {
    mpv.setPropertyString("android-surface-size", "${width}x$height")
    refreshDisplayFpsOverride()
  }

  private fun refreshDisplayFpsOverride() {
    if (!::playerManager.isInitialized || !::mpv.isInitialized || !mpv.isInitialized) return
    runCatching {
      val sync = mpv.getPropertyString("video-sync").orEmpty()
      if (!sync.startsWith("display-")) return@runCatching
      val refreshRate = ContextCompat.getDisplayOrDefault(this).mode.refreshRate
      if (refreshRate > 0f && refreshRate.isFinite() && kotlin.math.abs(refreshRate - lastDisplayRefreshRate) > 0.5f) {
        lastDisplayRefreshRate = refreshRate
        playerManager.asyncWriter.setString("display-fps-override", refreshRate.toString())
      }
    }
  }

  fun detachSurface() {
    hasSurface = false
    _surfaceAttached.value = false
    voNeedsRestore = true
    scheduleHwdecFallbackCheck()
    mpv.setPropertyString("vo", "null")
    mpv.setPropertyString("force-window", "no")
    mpv.detachSurface()
  }

  // mpv setup

  private fun setupMPV() {
    decoderPreferences.migrateColorPipelineIfNeeded()
    Utils.copyAssets(this)
    copyMPVScripts()
    copyMPVConfigFiles()
    // fonts can be lazily loaded
    ioScope.launch { copyMPVFonts() }

    mpv = MPV(this)
    val configDir = filesDir.path
    mpv.setConfigDir(configDir)
    mpv.setCacheDir(cacheDir.path)
    initOptions()
    File(configDir, "mpv.conf").takeIf { it.exists() && it.length() > 0L }?.let { file ->
      runCatching { mpv.command("load-config-file", file.path) }
        .onFailure { Log.w(TAG, "Failed to load user mpv.conf: ${it.message}") }
    }
    File(configDir, "input.conf").takeIf { it.exists() && it.length() > 0L }?.let { file ->
      runCatching { mpv.command("load-input-conf", file.path) }
        .onFailure { Log.w(TAG, "Failed to load user input.conf: ${it.message}") }
    }
    postInitOptions()
    // could mess up VO init before a surface is attached
    mpv.setOptionString("force-window", "no")
    audioPreferences.audioChannels.get().let { mpv.setPropertyString(it.property, it.value) }
    playerManager = PlayerManager(
      mpv,
      this,
      App.graph,
      scope,
      isHdrPassthroughSupported = isHdrPassthroughSupported,
    )
  }

  private fun initOptions() {
    voInUse = if (decoderPreferences.gpuNext.get()) "gpu-next" else "gpu"
    val useVulkan = decoderPreferences.useVulkan.get()
    isHdrPassthroughSupported = useVulkan && voInUse == "gpu-next"
    mpv.setOptionString("vo", voInUse)
    setOptionalMpvOption("gpu-shader-cache-dir", cacheDir.path)
    setOptionalMpvOption("icc-cache-dir", cacheDir.path)
    if (useVulkan) {
      setOptionalMpvOption("gpu-api", "vulkan,opengl")
      setOptionalMpvOption("gpu-context", "androidvk,android")
      setOptionalMpvOption("vulkan-swap-mode", "auto")
      setOptionalMpvOption("swapchain-depth", "3")
    } else {
      setOptionalMpvOption("gpu-api", "opengl")
      setOptionalMpvOption("gpu-context", "android")
      setOptionalMpvOption("opengl-es", "yes")
    }
    mpv.setOptionString("profile", "fast")
    setOptionalMpvOption("dscale", "bilinear")
    val hwdec = if (decoderPreferences.tryHWDecoding.get()) {
      val selected = decoderPreferences.defaultDecoder.get()
      when (selected) {
        Decoder.AutoCopy, Decoder.Auto -> Decoder.HW_FALLBACK_CHAIN
        Decoder.SW -> Decoder.SW.value
        else -> if (selected.value.endsWith(",no")) selected.value else "${selected.value},no"
      }
    } else {
      Decoder.SW.value
    }
    userConfiguredHwdecOption = hwdec
    cachedHwdecOption = hwdec
    hwdecFallbackEchoes = emptySet()
    mpv.setOptionString("hwdec", hwdec)
    setOptionalMpvOption("hwdec-codecs", "all")

    // Audio-clocked sync avoids display-resample jitter on 120Hz panels when Surface.setFrameRate() handles pulldown.
    setOptionalMpvOption("video-sync", "audio")
    setOptionalMpvOption("framedrop", "vo")
    setOptionalMpvOption("vd-lavc-threads", "0")
    setOptionalMpvOption("flatten-editions", "yes")
    setOptionalMpvOption("save-position-on-quit", "no")
    val preciseSeeking = playerPreferences.preciseSeeking.get()
    setOptionalMpvOption("hr-seek", if (preciseSeeking) "yes" else "no")
    setOptionalMpvOption("hr-seek-framedrop", if (preciseSeeking) "yes" else "no")

    // Only force yuv420p when explicitly opted in; it destroys 10-bit HDR color
    if (decoderPreferences.useYUV420P.get()) mpv.setOptionString("vf", "format=yuv420p")

    mpv.setOptionString("msg-level", "all=" + if (advancedPreferences.verboseLogging.get()) "v" else "warn")

    mpv.setPropertyBoolean("keep-open", true)
    mpv.setPropertyBoolean("input-default-bindings", true)

    mpv.setOptionString("tls-verify", "yes")
    mpv.setOptionString("tls-ca-file", "${filesDir.path}/cacert.pem")

    // Limit demuxer cache since the defaults are too high for mobile devices
    val cacheMegs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) 64 else 32
    setOptionalMpvOption("cache", "yes")
    setOptionalMpvOption("demuxer-readahead-secs", "30")
    mpv.setOptionString("demuxer-max-bytes", "${cacheMegs * 1024 * 1024}")
    mpv.setOptionString("demuxer-max-back-bytes", "${cacheMegs * 1024 * 1024}")

    val screenshotDir = android.os.Environment.getExternalStoragePublicDirectory(
      android.os.Environment.DIRECTORY_PICTURES,
    )
    screenshotDir.mkdirs()
    mpv.setOptionString("screenshot-directory", screenshotDir.path)

    VideoFilters.entries.forEach {
      mpv.setOptionString(it.mpvProperty, it.preference(decoderPreferences).get().toString())
    }

    mpv.setOptionString("speed", playerPreferences.defaultSpeed.get().toString())
    // Keep CPU film-grain synthesis as crash workaround for <https://github.com/mpv-player/mpv/issues/14651> on Mali-G615
    setOptionalMpvOption("vd-lavc-film-grain", "cpu")

    setupHdrOptions()
    setupSubtitlesOptions()
    setupAudioOptions()
  }

  private fun setOptionalMpvOption(name: String, value: String) {
    runCatching {
      mpv.setOptionString(name, value)
    }.onFailure { error ->
      Log.w(TAG, "Optional mpv option '$name=$value' rejected: ${error.message}")
    }
  }

  private fun setupHdrOptions() {
    // Initialize non-passthrough safely so SDR and DV P5 never flash target-colorspace-hint=yes before video-params arrive;
    // OpenGL ES (android) does not support swapchain colorspace hinting, so passthrough is gated to Vulkan + gpu-next.
    setOptionalMpvOption("target-colorspace-hint", "no")
    val targetPeak = decoderPreferences.hdrTargetPeak.get()
    setOptionalMpvOption("target-peak", if (targetPeak <= 0) "auto" else targetPeak.toString())
    setOptionalMpvOption("tone-mapping", decoderPreferences.toneMapping.get().mpvValue)
    val toneMappingParam = decoderPreferences.toneMappingParam.get()
    setOptionalMpvOption(
      "tone-mapping-param",
      if (toneMappingParam <= 0f) "default" else formatMpvFloat(toneMappingParam),
    )
    setOptionalMpvOption("gamut-mapping-mode", decoderPreferences.gamutMapping.get().mpvValue)
    setOptionalMpvOption(
      "hdr-contrast-recovery",
      formatMpvFloat(decoderPreferences.hdrContrastRecovery.get()),
    )
    setOptionalMpvOption("hdr-contrast-smoothness", "3.5")
    // Match profile=high-quality so a stray specular/subtitle pixel cannot crush scene tone-mapping.
    setOptionalMpvOption("hdr-peak-percentile", "99.995")
    setOptionalMpvOption(
      "hdr-compute-peak",
      if (decoderPreferences.hdrComputePeak.get()) "auto" else "no",
    )
    // Re-enable fruit dithering after profile=fast to eliminate gradient banding in skies and dark falloff.
    setOptionalMpvOption("dither", "fruit")
    setOptionalMpvOption("dither-depth", "auto")
  }

  private fun postInitOptions() {
    when (decoderPreferences.debanding.get()) {
      Debanding.None -> {}
      Debanding.CPU -> mpv.command("vf", "add", "@deband:gradfun=radius=12")
      Debanding.GPU -> mpv.setOptionString("deband", "yes")
    }

    advancedPreferences.enabledStatisticsPage.get().let {
      if (it != 0) {
        mpv.command("script-binding", "stats/display-stats-toggle")
        mpv.command("script-binding", "stats/display-page-$it")
      }
    }
  }

  private fun setupAudioOptions() {
    setOptionalMpvOption("ao", "aaudio,audiotrack,opensles")
    setOptionalMpvOption("audio-set-media-role", "yes")
    val audioSessionId = runCatching { audioManager.generateAudioSessionId() }.getOrDefault(AudioManager.ERROR)
    if (audioSessionId != AudioManager.ERROR) {
      setOptionalMpvOption("audiotrack-session-id", audioSessionId.toString())
      setOptionalMpvOption("aaudio-session-id", audioSessionId.toString())
    }
    mpv.setOptionString("alang", audioPreferences.preferredLanguages.get())
    mpv.setOptionString("audio-delay", (audioPreferences.defaultAudioDelay.get() / 1000.0).toString())
    mpv.setOptionString("audio-pitch-correction", audioPreferences.audioPitchCorrection.get().toString())
    mpv.setOptionString("volume-max", (audioPreferences.volumeBoostCap.get() + 100).toString())
    // Empty audio-spdif keeps full FFmpeg software decode for EAC3/AC3/DTS/DTS-HD/TrueHD/Atmos/FLAC/Opus/AAC
    setOptionalMpvOption(
      "audio-spdif",
      if (audioPreferences.audioSpdifPassthrough.get()) "ac3,eac3,dts,dts-hd,truehd" else "",
    )
    val normalizeDownmix = audioPreferences.normalizeDownmix.get()
    setOptionalMpvOption(
      "audio-normalize-downmix",
      if (normalizeDownmix) "yes" else "no",
    )
    // Per mpv manual, ad-lavc-downmix=yes bypasses audio-normalize-downmix; keep no when normalizing.
    setOptionalMpvOption("ad-lavc-downmix", if (normalizeDownmix) "no" else "yes")
    setOptionalMpvOption("ad-lavc-threads", "0")
  }

  private fun setupSubtitlesOptions() {
    mpv.setOptionString("slang", subtitlesPreferences.preferredLanguages.get())

    mpv.setOptionString("sub-fonts-dir", cacheDir.path + "/fonts/")
    mpv.setOptionString("sub-delay", (subtitlesPreferences.defaultSubDelay.get() / 1000.0).toString())
    mpv.setOptionString("sub-speed", subtitlesPreferences.defaultSubSpeed.get().toString())
    mpv.setOptionString(
      "secondary-sub-delay",
      (subtitlesPreferences.defaultSecondarySubDelay.get() / 1000.0).toString(),
    )

    mpv.setOptionString("sub-font", subtitlesPreferences.font.get())
    if (subtitlesPreferences.overrideAssSubs.get()) {
      mpv.setOptionString("sub-ass-override", "force")
      mpv.setOptionString("sub-ass-justify", "yes")
    }
    mpv.setOptionString("sub-font-size", subtitlesPreferences.fontSize.get().toString())
    mpv.setOptionString("sub-bold", if (subtitlesPreferences.bold.get()) "yes" else "no")
    mpv.setOptionString("sub-italic", if (subtitlesPreferences.italic.get()) "yes" else "no")
    mpv.setOptionString("sub-justify", subtitlesPreferences.justification.get().value)
    mpv.setOptionString("sub-color", subtitlesPreferences.textColor.get().toColorHexString())
    mpv.setOptionString("sub-back-color", subtitlesPreferences.backgroundColor.get().toColorHexString())
    mpv.setOptionString("sub-border-color", subtitlesPreferences.borderColor.get().toColorHexString())
    mpv.setOptionString("sub-border-size", subtitlesPreferences.borderSize.get().toString())
    mpv.setOptionString("sub-border-style", subtitlesPreferences.borderStyle.get().value)
    mpv.setOptionString("sub-shadow-offset", subtitlesPreferences.shadowOffset.get().toString())
    mpv.setOptionString("sub-pos", subtitlesPreferences.subPos.get().toString())
    mpv.setOptionString("sub-scale", subtitlesPreferences.subScale.get().toString())

    // Mirror typography onto secondary subtitles (pattern adapted from mpvEx, Apache-2.0)
    setOptionalMpvOption("secondary-sub-font", subtitlesPreferences.font.get())
    setOptionalMpvOption("secondary-sub-font-size", subtitlesPreferences.fontSize.get().toString())
    setOptionalMpvOption("secondary-sub-bold", if (subtitlesPreferences.bold.get()) "yes" else "no")
    setOptionalMpvOption("secondary-sub-italic", if (subtitlesPreferences.italic.get()) "yes" else "no")
    setOptionalMpvOption("secondary-sub-justify", subtitlesPreferences.justification.get().value)
    setOptionalMpvOption("secondary-sub-color", subtitlesPreferences.textColor.get().toColorHexString())
    setOptionalMpvOption("secondary-sub-back-color", subtitlesPreferences.backgroundColor.get().toColorHexString())
    setOptionalMpvOption("secondary-sub-border-color", subtitlesPreferences.borderColor.get().toColorHexString())
    setOptionalMpvOption("secondary-sub-border-size", subtitlesPreferences.borderSize.get().toString())
    setOptionalMpvOption("secondary-sub-border-style", subtitlesPreferences.borderStyle.get().value)
    setOptionalMpvOption("secondary-sub-shadow-offset", subtitlesPreferences.shadowOffset.get().toString())
    setOptionalMpvOption("secondary-sub-scale", subtitlesPreferences.subScale.get().toString())
    setOptionalMpvOption("secondary-sub-pos", "10")
  }

  private fun copyMPVConfigFiles() {
    val applicationPath = filesDir.path
    try {
      val mpvConf = fileManager.fromUri(advancedPreferences.mpvConfStorageUri.get().toUri())
        ?: error("User hasn't set any mpvConfig directory")
      if (!fileManager.exists(mpvConf)) error("Couldn't access mpv configuration directory")
      fileManager.copyDirectoryWithContent(mpvConf, fileManager.fromPath(applicationPath), true)
    } catch (e: Exception) {
      File("$applicationPath/mpv.conf")
        .also { if (!it.exists()) it.createNewFile() }
        .writeText(advancedPreferences.mpvConf.get())
      File("$applicationPath/input.conf")
        .also { if (!it.exists()) it.createNewFile() }
        .writeText(advancedPreferences.inputConf.get())
      Log.e(TAG, "Couldn't copy mpv configuration files: ${e.message}")
    }
  }

  private fun copyMPVScripts() {
    val scriptsDir = fileManager.createDir(fileManager.fromPath(filesDir.path), "scripts")!!
    fileManager.deleteContent(scriptsDir)
    File("$scriptsDir/mpvkt.lua")
      .also { if (!it.exists()) it.createNewFile() }
      .writeText(assets.open("mpvkt.lua").bufferedReader().use { it.readText() })
  }

  private fun copyMPVFonts() {
    try {
      val cachePath = cacheDir.path
      val fontsDir = fileManager.fromUri(subtitlesPreferences.fontsFolder.get().toUri())
        ?: error("User hasn't set any fonts directory")
      if (!fileManager.exists(fontsDir)) error("Couldn't access fonts directory")

      val destDir = fileManager.fromPath("$cachePath/fonts")
      if (!fileManager.exists(destDir)) fileManager.createDir(fileManager.fromPath(cachePath), "fonts")

      if (fileManager.findFile(destDir, "subfont.ttf") == null) {
        resources.assets.open("subfont.ttf")
          .copyTo(File("$cachePath/fonts/subfont.ttf").outputStream())
      }

      fileManager.copyDirectoryWithContent(fontsDir, destDir, false)
    } catch (e: Exception) {
      Log.e(TAG, "Couldn't copy fonts to application directory: ${e.message}")
    }
  }

  fun setupCustomButtons(buttons: List<CustomButtonEntity>) {
    val scriptsDir = fileManager.createDir(fileManager.fromPath(filesDir.path), "scripts")!!

    val customButtonsContent = buildString {
      appendLine("local lua_modules = mp.find_config_file('scripts')")
      appendLine("if lua_modules then")
      appendLine("package.path = package.path .. ';' .. lua_modules .. '/?.lua;' .. lua_modules .. '/?/init.lua'")
      appendLine("end")
      appendLine("local mpvkt = require 'mpvkt'")
      buttons.forEach { button ->
        appendLine("function button${button.id}()")
        appendLine(button.content)
        appendLine("end")
        appendLine("mp.register_script_message('call_button_${button.id}', button${button.id})")
        appendLine("function button${button.id}long()")
        appendLine(button.longPressContent)
        appendLine("end")
        appendLine("mp.register_script_message('call_button_${button.id}_long', button${button.id}long)")
      }
    }

    val file = File("$scriptsDir/custombuttons.lua")
      .also { if (!it.exists()) it.createNewFile() }
    file.writeText(customButtonsContent)
    mpv.command("load-script", file.absolutePath)
  }

  private fun getPlayableUri(intent: Intent): String? {
    val uri = parsePathFromIntent(intent)
    return if (uri?.startsWith("content://") == true) uri.toUri().openContentFd(this) else uri
  }

  private fun parsePathFromIntent(intent: Intent): String? = when (intent.action) {
    Intent.ACTION_VIEW -> intent.data?.resolveUri(this)

    Intent.ACTION_SEND -> {
      if (intent.hasExtra(Intent.EXTRA_STREAM)) {
        intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!.resolveUri(this)
      } else {
        intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
          val uri = it.trim().toUri()
          if (uri.isHierarchical && !uri.isRelative) uri.resolveUri(this) else null
        }
      }
    }

    else -> intent.getStringExtra("uri")
  }

  private fun String?.isUsableTitle(): Boolean = !isNullOrBlank() && !trim().isDigitsOnly()

  @Suppress("DEPRECATION")
  private fun getFileName(intent: Intent): String {
    val uri = if (intent.type == "text/plain") {
      intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri()
    } else {
      intent.data ?: intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }
    if (uri != null && uri.scheme == "content") {
      runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val displayName = when {
              col >= 0 -> cursor.getString(col)
              cursor.columnCount > 0 -> cursor.getString(0)
              else -> null
            }
            if (displayName != null && displayName.isUsableTitle()) return displayName
          }
        }
      }
      runCatching {
        val projection = arrayOf(MediaStore.MediaColumns.DATA, MediaStore.Video.Media.TITLE)
        contentResolver.query(uri, projection, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val dataIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
            val dataName = if (dataIdx >= 0) cursor.getString(dataIdx)?.substringAfterLast('/') else null
            if (dataName != null && dataName.isUsableTitle()) return dataName
            val titleIdx = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
            val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
            if (title != null && title.isUsableTitle()) return title
          }
        }
      }
    }
    if (::mpv.isInitialized && mpv.isInitialized) {
      runCatching {
        val path = mpv.getPropertyString("path")
        if (!path.isNullOrBlank() &&
          !path.startsWith("fd://") &&
          !path.startsWith("fdclose://") &&
          !path.startsWith("content://")
        ) {
          val pathName = path.substringBefore('?').substringAfterLast('/')
          if (pathName.isUsableTitle()) return pathName
        }
      }
    }
    return uri?.lastPathSegment?.substringAfterLast("/") ?: uri?.path?.substringAfterLast("/") ?: ""
  }

  private fun onFileLoaded() {
    val loadEpoch = fileLoadEpoch.incrementAndGet()
    resetHwdecFallback(loadEpoch, fileLoaded = true)
    if (::playerManager.isInitialized) playerManager.asyncWriter.resetDeduplication()
    val intent = playIntent ?: return
    val extraTitle = intent.extras?.getString("title")?.takeIf { it.isUsableTitle() }
    fileName = getFileName(intent)
    setIntentExtras(intent.extras)
    val mpvTitle = mpv.getPropertyString("media-title")
    val rawLastSegment = (intent.data ?: intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))?.lastPathSegment
    val isRawContentId = !rawLastSegment.isNullOrBlank() &&
      mpvTitle == rawLastSegment &&
      fileName != rawLastSegment
    if (extraTitle == null && fileName.isUsableTitle() && (!mpvTitle.isUsableTitle() || isRawContentId)) {
      mpv.setPropertyString("force-media-title", fileName)
    } else if (extraTitle == null && !mpvTitle.isUsableTitle() && fileName.isNotBlank()) {
      mpv.setPropertyString("force-media-title", fileName)
    }
    val name = fileName
    ioScope.launch { loadVideoPlaybackState(name, loadEpoch) }
    scheduleHwdecFallbackCheck()
  }

  private fun resolveRequestedHwdecMode(raw: String?): String {
    val primary = raw?.substringBefore(',')?.trim().orEmpty()
    return when (primary) {
      HWDEC_MODE_DIRECT, "auto", "auto-copy" -> HWDEC_MODE_DIRECT
      HWDEC_MODE_COPY -> HWDEC_MODE_COPY
      else -> HWDEC_MODE_SW
    }
  }

  private fun hwdecFlag(mode: String): Int = when (mode) {
    HWDEC_MODE_COPY -> HWDEC_FLAG_COPY
    HWDEC_MODE_DIRECT -> HWDEC_FLAG_DIRECT
    HWDEC_MODE_SW -> HWDEC_FLAG_SW
    else -> 0
  }

  private fun nextHwdecFallbackMode(currentMode: String): String? = when (currentMode) {
    HWDEC_MODE_DIRECT -> {
      if ((hwdecAttemptedMask and HWDEC_FLAG_COPY) == 0) HWDEC_MODE_COPY
      else if ((hwdecAttemptedMask and HWDEC_FLAG_SW) == 0) HWDEC_MODE_SW
      else null
    }

    HWDEC_MODE_COPY -> {
      if ((hwdecAttemptedMask and HWDEC_FLAG_SW) == 0) HWDEC_MODE_SW
      else null
    }

    else -> null
  }

  private fun resetHwdecFallback(epoch: Long, fileLoaded: Boolean) {
    hwdecFallbackJob?.cancel()
    hwdecFallbackJob = null
    hwdecAttemptEpoch = epoch
    hwdecTransitionsForEpoch = 0
    val initialMode = resolveRequestedHwdecMode(userConfiguredHwdecOption)
    hwdecActiveMode = initialMode
    hwdecAttemptedMask = hwdecFlag(initialMode)
    _isFileLoaded.value = fileLoaded
  }

  private fun scheduleHwdecFallbackCheck() {
    val epoch = fileLoadEpoch.get()
    val currentMode = hwdecActiveMode ?: resolveRequestedHwdecMode(userConfiguredHwdecOption)
    val hwdecCurrent = _hwdecCurrent.value
    val isHwMode = currentMode == HWDEC_MODE_DIRECT || currentMode == HWDEC_MODE_COPY
    val pausedForCache = ::playerManager.isInitialized && playerManager.playback.pausedForCache.value
    val position = if (::playerManager.isInitialized) playerManager.playback.position.value else 0
    val isChain = cachedHwdecOption == Decoder.HW_FALLBACK_CHAIN
    val isHwFailed = if (isChain) {
      hwdecCurrent == HWDEC_MODE_SW
    } else {
      hwdecCurrent == HWDEC_MODE_SW || (hwdecCurrent.isEmpty() && !_isSeeking.value && position >= 2)
    }
    val shouldCheck = _isFileLoaded.value &&
      _surfaceAttached.value &&
      !paused &&
      !pausedForCache &&
      !_isSeeking.value &&
      isHwMode &&
      isHwFailed &&
      hwdecTransitionsForEpoch < HWDEC_MAX_TRANSITIONS_PER_FILE

    if (!shouldCheck) {
      hwdecFallbackJob?.cancel()
      hwdecFallbackJob = null
      return
    }
    if (hwdecFallbackJob?.isActive == true) return

    hwdecFallbackJob = scope.launch {
      delay(HWDEC_FALLBACK_DEBOUNCE_MS)
      if (epoch != fileLoadEpoch.get() || epoch != hwdecAttemptEpoch) return@launch
      val latestPausedForCache = ::playerManager.isInitialized && playerManager.playback.pausedForCache.value
      val latestPosition = if (::playerManager.isInitialized) playerManager.playback.position.value else 0
      if (!_isFileLoaded.value || !_surfaceAttached.value || paused || latestPausedForCache || _isSeeking.value) return@launch
      val latestCurrent = _hwdecCurrent.value
      val latestIsChain = cachedHwdecOption == Decoder.HW_FALLBACK_CHAIN
      val latestHwFailed = if (latestIsChain) {
        latestCurrent == HWDEC_MODE_SW
      } else {
        latestCurrent == HWDEC_MODE_SW || (latestCurrent.isEmpty() && !_isSeeking.value && latestPosition >= 2)
      }
      if (!latestHwFailed) return@launch
      if (hwdecTransitionsForEpoch >= HWDEC_MAX_TRANSITIONS_PER_FILE) return@launch

      val fromMode = hwdecActiveMode ?: return@launch
      if (fromMode != HWDEC_MODE_DIRECT && fromMode != HWDEC_MODE_COPY) return@launch
      val nextMode = nextHwdecFallbackMode(fromMode) ?: return@launch

      hwdecAttemptedMask = hwdecAttemptedMask or hwdecFlag(fromMode) or hwdecFlag(nextMode)
      hwdecActiveMode = nextMode
      hwdecFallbackEchoes = hwdecFallbackEchoes + nextMode
      hwdecTransitionsForEpoch += 1
      val reason = "hwdec-current=${latestCurrent.ifEmpty { "<empty>" }}"
      Log.i(TAG, "hwdec fallback: from=$fromMode, to=$nextMode, reason=$reason")
      if (::playerManager.isInitialized) {
        playerManager.asyncWriter.setString("hwdec", nextMode)
      }
      hwdecFallbackJob = null
      if (nextMode != HWDEC_MODE_SW && hwdecTransitionsForEpoch < HWDEC_MAX_TRANSITIONS_PER_FILE) {
        scheduleHwdecFallbackCheck()
      }
    }
  }

  private fun setIntentExtras(extras: android.os.Bundle?) {
    if (extras == null) return

    extras.getString("title")?.takeIf { it.isUsableTitle() }?.let { mpv.setPropertyString("force-media-title", it) }
    mpv.setPropertyInt("time-pos", extras.getInt("position", 0) / 1000)

    if (extras.containsKey("subs")) {
      val subList = Utils.getParcelableArray<Uri>(extras, "subs")
      val subsToEnable = Utils.getParcelableArray<Uri>(extras, "subs.enable")

      for (suburi in subList) {
        val subfile = suburi.resolveUri(this) ?: continue
        val flag = if (subsToEnable.any { it == suburi }) "select" else "auto"
        Log.v(TAG, "Adding subtitles from intent extras: $subfile")
        mpv.command("sub-add", subfile, flag)
      }
    }

    extras.getStringArray("headers")?.let { headers ->
      if (headers[0].startsWith("User-Agent", true)) mpv.setPropertyString("user-agent", headers[1])
      val headersString = headers.asSequence().drop(2).chunked(2).associate { it[0] to it[1] }
        .map { "${it.key}: ${it.value.replace(",", "\\,")}" }.joinToString(",")
      mpv.setPropertyString("http-header-fields", headersString)
    }
  }

  fun saveState() {
    val name = fileName
    if (name.isBlank() || !::playerManager.isInitialized) return
    val pos = playerManager.playback.position.value
    val duration = playerManager.playback.duration.value
    val snapshot = PlaybackStateEntity(
      mediaTitle = name,
      lastPosition = if (pos < duration - 1) pos else 0,
      playbackSpeed = playerManager.playback.speed.value.toDouble(),
      sid = playerManager.tracks.primarySubId.value ?: 0,
      subDelay = playerManager.subtitles.delayMs.value,
      subSpeed = playerManager.subtitles.speed.value,
      secondarySid = playerManager.tracks.secondarySubId.value ?: 0,
      secondarySubDelay = playerManager.subtitles.secondaryDelayMs.value,
      aid = playerManager.tracks.activeAudioId.value ?: 0,
      audioDelay = playerManager.audio.delayMs.value,
    )
    ioScope.launch {
      runCatching {
        val keepOld = !playerPreferences.savePositionOnQuit.get()
        val state = if (keepOld) {
          snapshot.copy(lastPosition = playbackStateRepository.getVideoDataByTitle(name)?.lastPosition ?: 0)
        } else {
          snapshot
        }
        Log.d(TAG, "Saving playback state")
        playbackStateRepository.upsert(state)
      }.onFailure { error ->
        Log.w(TAG, "Failed to save playback state: ${error.message}")
      }
    }
  }

  private suspend fun loadVideoPlaybackState(mediaTitle: String, epoch: Long) {
    if (mediaTitle.isBlank()) return
    val state = playbackStateRepository.getVideoDataByTitle(mediaTitle)
    if (epoch != fileLoadEpoch.get() || fileName != mediaTitle) return
    val getDelay: (Int, Int?) -> Double = { preferenceDelay, stateDelay ->
      (stateDelay ?: preferenceDelay) / 1000.0
    }
    val subDelay = getDelay(subtitlesPreferences.defaultSubDelay.get(), state?.subDelay)
    val secondarySubDelay = getDelay(subtitlesPreferences.defaultSecondarySubDelay.get(), state?.secondarySubDelay)
    val audioDelay = getDelay(audioPreferences.defaultAudioDelay.get(), state?.audioDelay)
    val savePositionOnQuit = playerPreferences.savePositionOnQuit.get()
    val subSpeed = state?.subSpeed ?: subtitlesPreferences.defaultSubSpeed.get().toDouble()
    if (epoch != fileLoadEpoch.get() || fileName != mediaTitle || !::playerManager.isInitialized) return
    val writer = playerManager.asyncWriter
    state?.let {
      writer.setInt("sid", it.sid)
      writer.setInt("secondary-sid", it.secondarySid)
      writer.setInt("aid", it.aid)
      writer.setDouble("sub-delay", subDelay)
      writer.setDouble("secondary-sub-delay", secondarySubDelay)
      writer.setFloat("speed", it.playbackSpeed.toFloat())
      writer.setDouble("audio-delay", audioDelay)
    }
    if (savePositionOnQuit) {
      state?.lastPosition?.let { if (it != 0) writer.setInt("time-pos", it) }
    }
    writer.setDouble("sub-speed", subSpeed)
  }

  private fun restoreDuckIfNeeded() {
    if (!isDucked) return
    val volumeToRestore = preDuckVolume
    isDucked = false
    preDuckVolume = null
    if (volumeToRestore == null) return
    if (::playerManager.isInitialized && scope.isActive) {
      playerManager.asyncWriter.setInt("volume", volumeToRestore)
    } else if (::mpv.isInitialized && mpv.isInitialized) {
      runCatching { mpv.setPropertyInt("volume", volumeToRestore) }
    }
  }

  private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
    if (!::mpv.isInitialized || !mpv.isInitialized) return@OnAudioFocusChangeListener
    when (focusChange) {
      AudioManager.AUDIOFOCUS_LOSS -> {
        hasAudioFocus = false
        resumeOnFocusGain = false
        setNoisyReceiverRegistered(false)
        restoreDuckIfNeeded()
        paused = true
        abandonAudioFocus()
      }

      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
        hasAudioFocus = false
        resumeOnFocusGain = !paused
        setNoisyReceiverRegistered(false)
        paused = true
      }

      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
        if (!isDucked) {
          val currentVolume = if (::playerManager.isInitialized) {
            playerManager.audio.mpvVolume.value
          } else {
            100
          }
          preDuckVolume = currentVolume
          isDucked = true
          val duckedVolume = (currentVolume * 0.5).roundToInt().coerceAtLeast(0)
          if (::playerManager.isInitialized) {
            playerManager.asyncWriter.setInt("volume", duckedVolume)
          } else {
            runCatching { mpv.setPropertyInt("volume", duckedVolume) }
          }
        }
      }

      AudioManager.AUDIOFOCUS_GAIN -> {
        hasAudioFocus = true
        restoreDuckIfNeeded()
        if (resumeOnFocusGain) {
          resumeOnFocusGain = false
          paused = false
        }
      }
    }
  }

  private fun requestAudioFocus(): Boolean {
    if (hasAudioFocus) return true
    val request = audioFocusRequest ?: AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN)
      .setAudioAttributes(
        AudioAttributesCompat.Builder()
          .setUsage(AudioAttributesCompat.USAGE_MEDIA)
          .setContentType(AudioAttributesCompat.CONTENT_TYPE_MOVIE)
          .build(),
      )
      .setOnAudioFocusChangeListener(audioFocusChangeListener)
      .build()
      .also { audioFocusRequest = it }

    return when (AudioManagerCompat.requestAudioFocus(audioManager, request)) {
      AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> {
        hasAudioFocus = true
        restoreDuckIfNeeded()
        true
      }

      AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> {
        hasAudioFocus = false
        resumeOnFocusGain = true
        paused = true
        Log.d(TAG, "Audio focus request delayed")
        false
      }

      else -> {
        hasAudioFocus = false
        resumeOnFocusGain = false
        paused = true
        Log.d(TAG, "Audio focus request failed")
        false
      }
    }
  }

  private fun abandonAudioFocus() {
    audioFocusRequest?.let {
      runCatching { AudioManagerCompat.abandonAudioFocusRequest(audioManager, it) }
    }
    audioFocusRequest = null
    hasAudioFocus = false
    resumeOnFocusGain = false
    restoreDuckIfNeeded()
  }

  private fun setPausedWithFocus(pause: Boolean) {
    if (pause) {
      resumeOnFocusGain = false
      paused = true
    } else if (requestAudioFocus()) {
      paused = false
    }
  }

  private fun runGesture(gesture: SingleActionGesture, direction: Int, key: CustomKeyCodes) {
    when (gesture) {
      SingleActionGesture.None -> {}
      SingleActionGesture.Seek -> if (direction != 0) seekBy(direction)
      SingleActionGesture.PlayPause -> setPausedWithFocus(!paused)
      SingleActionGesture.Custom -> mpv.command("keypress", key.keyCode)
    }
  }

  // play and pause are separate session calls, so PlayPause sets instead of toggling
  private fun playOrPause(pause: Boolean) {
    val gesture = gesturePreferences.mediaPlayGesture.get()
    if (gesture == SingleActionGesture.PlayPause) setPausedWithFocus(pause) else runGesture(gesture, 0, CustomKeyCodes.MediaPlay)
  }

  private fun setupMediaSession() {
    mediaSession = MediaSessionCompat(this, "MediaPlaybackService").apply {
      setCallback(
        object : MediaSessionCompat.Callback() {
          override fun onPlay() = playOrPause(pause = false)
          override fun onPause() = playOrPause(pause = true)

          override fun onSkipToPrevious() =
            runGesture(gesturePreferences.mediaPreviousGesture.get(), -1, CustomKeyCodes.MediaPrevious)
          override fun onSkipToNext() =
            runGesture(gesturePreferences.mediaNextGesture.get(), 1, CustomKeyCodes.MediaNext)

          override fun onStop() = stopPlayback(fromOutside = true)
          override fun onSeekTo(pos: Long) {
            positionMs = pos
          }
        },
      )
      setSessionToken(sessionToken)
      setPlaybackState(
        PlaybackStateCompat.Builder()
          .setActions(availableActions)
          .setState(PlaybackStateCompat.STATE_PAUSED, 0, 1.0f)
          .build(),
      )
    }
  }

  private val availableActions: Long = PlaybackStateCompat.ACTION_PLAY or
    PlaybackStateCompat.ACTION_PAUSE or
    PlaybackStateCompat.ACTION_PLAY_PAUSE or
    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
    PlaybackStateCompat.ACTION_STOP or
    PlaybackStateCompat.ACTION_SEEK_TO

  private fun updateMediaSessionMetadata() {
    val metadataBuilder = MediaMetadataCompat.Builder()
      .putString(MediaMetadataCompat.METADATA_KEY_TITLE, mediaTitle)
      .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, mediaArtist)
      .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
      .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, mediaTitle)
      .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, mediaTitle.hashCode().toString())
    mediaThumbnail?.let {
      metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
      metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
    }
    mediaSession.setMetadata(metadataBuilder.build())
  }

  private fun updatePlaybackState() {
    mediaSession.setPlaybackState(
      PlaybackStateCompat.Builder()
        .setActions(availableActions)
        .setState(
          if (paused) PlaybackStateCompat.STATE_PAUSED else PlaybackStateCompat.STATE_PLAYING,
          positionMs,
          1.0f,
        )
        .build(),
    )
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val channel = NotificationChannel(
      NOTIFICATION_CHANNEL_ID,
      getString(R.string.notification_channel_name),
      NotificationManager.IMPORTANCE_LOW,
    ).apply {
      description = getString(R.string.notification_channel_description)
      setShowBadge(false)
      enableLights(false)
      enableVibration(false)
    }
    getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
  }

  private fun serviceIntent(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
    this,
    requestCode,
    Intent(this, MediaPlaybackService::class.java).setAction(action),
    PendingIntent.FLAG_IMMUTABLE,
  )

  private fun createNotification(): Notification {
    val openPlayer = PendingIntent.getActivity(
      this,
      0,
      Intent(this, PlayerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
      .setContentTitle(mediaTitle)
      .setContentText(mediaArtist?.ifBlank { getString(R.string.notification_playing) })
      .setSmallIcon(R.drawable.ic_launcher_foreground_monochrome)
      .setLargeIcon(mediaThumbnail)
      .setContentIntent(openPlayer)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOnlyAlertOnce(true)
      .setOngoing(!paused)
      .addAction(
        R.drawable.baseline_fast_rewind_24,
        getString(R.string.notification_rewind),
        serviceIntent(ACTION_SKIP_BACKWARD, 4),
      )
      .addAction(
        if (paused) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24,
        getString(if (paused) R.string.notification_play else R.string.notification_pause),
        if (paused) serviceIntent(ACTION_PLAY, 1) else serviceIntent(ACTION_PAUSE, 2),
      )
      .addAction(
        R.drawable.baseline_fast_forward_24,
        getString(R.string.notification_forward),
        serviceIntent(ACTION_SKIP_FORWARD, 3),
      )
      .addAction(
        R.drawable.sharp_shadow_24,
        getString(R.string.notification_stop),
        serviceIntent(ACTION_STOP, 5),
      )
      .setStyle(
        androidx.media.app.NotificationCompat.MediaStyle()
          .setMediaSession(mediaSession.sessionToken)
          .setShowActionsInCompactView(0, 1, 2),
      )
      .setColorized(true)
      .setColor(Color.BLUE)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()
  }

  private fun updateNotification() {
    if (!isForeground) return // only play when activity is not on the foreground
    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, createNotification())
  }
}
