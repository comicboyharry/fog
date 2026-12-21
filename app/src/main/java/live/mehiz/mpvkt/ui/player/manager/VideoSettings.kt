package live.mehiz.mpvkt.ui.player.manager

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.prop
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import live.mehiz.mpvkt.preferences.AdvancedPreferences
import live.mehiz.mpvkt.preferences.DecoderPreferences
import live.mehiz.mpvkt.preferences.PlayerPreferences
import live.mehiz.mpvkt.preferences.preference.deleteAndGet
import live.mehiz.mpvkt.ui.player.CUSTOM_PRESET_KEY
import live.mehiz.mpvkt.ui.player.CustomHdrPreset
import live.mehiz.mpvkt.ui.player.DebandSettings
import live.mehiz.mpvkt.ui.player.Debanding
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.HDR_CONTRAST_RECOVERY_MAX
import live.mehiz.mpvkt.ui.player.HDR_CONTRAST_RECOVERY_MIN
import live.mehiz.mpvkt.ui.player.HDR_PEAK_MAX
import live.mehiz.mpvkt.ui.player.HDR_PEAK_MIN
import live.mehiz.mpvkt.ui.player.TONE_MAPPING_PARAM_MAX
import live.mehiz.mpvkt.ui.player.TONE_MAPPING_PARAM_MIN
import live.mehiz.mpvkt.ui.player.ToneMappingAlgorithm
import live.mehiz.mpvkt.ui.player.VideoAspect
import live.mehiz.mpvkt.ui.player.VideoFilters
import live.mehiz.mpvkt.ui.player.VideoPreset
import live.mehiz.mpvkt.ui.player.formatMpvFloat
import live.mehiz.mpvkt.ui.player.isHdrSignal
import live.mehiz.mpvkt.ui.player.mapState

@Suppress("TooManyFunctions")
class VideoSettings(
  private val mpv: MPV,
  private val decoderPreferences: DecoderPreferences,
  private val advancedPreferences: AdvancedPreferences,
  private val playerPreferences: PlayerPreferences,
  scope: CoroutineScope,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  val decoder: StateFlow<Decoder> = mpv.propFlow<String>("hwdec-current")
    .mapState(scope, { decoderPreferences.defaultDecoder.get() }, Decoder::getDecoderFromValue)
  val isGpuNext: StateFlow<Boolean> = mpv.propFlow<String>("vo").mapState(scope, { false }) { it == "gpu-next" }
  val debanding: StateFlow<Debanding> = decoderPreferences.debanding.stateIn(scope)
  val debandSettings: Map<DebandSettings, StateFlow<Int>> =
    DebandSettings.entries.associateWith { mpv.propFlow(it.mpvProperty, 0) }
  val filters: Map<VideoFilters, StateFlow<Int>> = VideoFilters.entries.associateWith {
    mpv.propFlow(
      it.mpvProperty,
      0,
    )
  }
  val statisticsPage: StateFlow<Int> = advancedPreferences.enabledStatisticsPage.stateIn(scope)
  val aspect: StateFlow<VideoAspect> = playerPreferences.videoAspect.stateIn(scope)

  val hdrPassthrough: StateFlow<Boolean> = decoderPreferences.hdrPassthrough.stateIn(scope)
  val targetPeak: StateFlow<Int> = decoderPreferences.hdrTargetPeak.stateIn(scope)
  val toneMapping: StateFlow<ToneMappingAlgorithm> = decoderPreferences.toneMapping.stateIn(scope)
  val toneMappingParam: StateFlow<Float> = decoderPreferences.toneMappingParam.stateIn(scope)
  val hdrContrastRecovery: StateFlow<Float> = decoderPreferences.hdrContrastRecovery.stateIn(scope)
  val hdrComputePeak: StateFlow<Boolean> = decoderPreferences.hdrComputePeak.stateIn(scope)
  val activePreset: StateFlow<String> = decoderPreferences.activeVideoPreset.stateIn(scope)

  val customHdrPreset: StateFlow<CustomHdrPreset?> = decoderPreferences.customHdrPresetJson.changes()
    .map(::decodeCustomPreset)
    .stateIn(scope, SharingStarted.Eagerly, decodeCustomPreset(decoderPreferences.customHdrPresetJson.get()))

  val videoPrimaries: StateFlow<String> = mpv.propFlow<String>("video-params/primaries")
    .mapState(scope, { "" }) { it }
  val videoTransfer: StateFlow<String> = mpv.propFlow<String>("video-params/gamma")
    .mapState(scope, { "" }) { it }
  val videoColormatrix: StateFlow<String> = mpv.propFlow<String>("video-params/colormatrix")
    .mapState(scope, { "" }) { it }

  val isHdrContent: StateFlow<Boolean> = combine(
    videoPrimaries,
    videoTransfer,
    videoColormatrix,
  ) { primaries, transfer, colormatrix ->
    isHdrSignal(primaries = primaries, transfer = transfer, colormatrix = colormatrix)
  }.stateIn(
    scope,
    SharingStarted.Eagerly,
    isHdrSignal(
      primaries = videoPrimaries.value,
      transfer = videoTransfer.value,
      colormatrix = videoColormatrix.value,
    ),
  )

  fun setDecoder(decoder: Decoder) {
    decoderPreferences.defaultDecoder.set(decoder)
    decoderPreferences.tryHWDecoding.set(decoder != Decoder.SW)
    mpv.prop("hwdec", decoder.value)
  }

  fun cycleDecoder() {
    setDecoder(
      when (decoder.value) {
        Decoder.AutoCopy, Decoder.Auto -> Decoder.HW
        Decoder.HW -> Decoder.HWPlus
        Decoder.HWPlus -> Decoder.SW
        Decoder.SW -> Decoder.AutoCopy
      },
    )
  }

  fun setHdrPassthrough(enabled: Boolean) {
    applyHdrPassthrough(enabled)
    markPresetModified()
  }

  fun setTargetPeak(nits: Int) {
    applyTargetPeak(nits)
    markPresetModified()
  }

  fun setToneMapping(algo: ToneMappingAlgorithm) {
    applyToneMapping(algo)
    markPresetModified()
  }

  fun setToneMappingParam(value: Float) {
    applyToneMappingParam(value)
    markPresetModified()
  }

  fun setHdrContrastRecovery(value: Float) {
    applyHdrContrastRecovery(value)
    markPresetModified()
  }

  fun setHdrComputePeak(enabled: Boolean) {
    applyHdrComputePeak(enabled)
    markPresetModified()
  }

  fun applyPreset(preset: VideoPreset) {
    applyHdrPassthrough(preset.hdrPassthrough)
    applyTargetPeak(preset.targetPeak)
    applyToneMapping(preset.toneMapping)
    applyToneMappingParam(preset.toneMappingParam)
    applyHdrContrastRecovery(preset.contrastRecovery)
    applyFilter(VideoFilters.BRIGHTNESS, preset.brightness)
    applyFilter(VideoFilters.CONTRAST, preset.contrast)
    applyFilter(VideoFilters.GAMMA, preset.gamma)
    applyFilter(VideoFilters.SATURATION, preset.saturation)
    applyFilter(VideoFilters.HUE, preset.hue)
    applyDebanding(preset.debanding)
    decoderPreferences.activeVideoPreset.set(preset.name)
  }

  fun saveCustomPreset(name: String) {
    val preset = CustomHdrPreset(
      name = name.trim().ifBlank { CUSTOM_PRESET_KEY },
      targetPeak = decoderPreferences.hdrTargetPeak.get(),
      toneMapping = decoderPreferences.toneMapping.get().mpvValue,
      toneMappingParam = decoderPreferences.toneMappingParam.get(),
      contrastRecovery = decoderPreferences.hdrContrastRecovery.get(),
      hdrPassthrough = decoderPreferences.hdrPassthrough.get(),
      hdrComputePeak = decoderPreferences.hdrComputePeak.get(),
      brightness = decoderPreferences.brightnessFilter.get(),
      contrast = decoderPreferences.contrastFilter.get(),
      gamma = decoderPreferences.gammaFilter.get(),
      saturation = decoderPreferences.saturationFilter.get(),
      hue = decoderPreferences.hueFilter.get(),
      debanding = decoderPreferences.debanding.get().name,
    )
    decoderPreferences.customHdrPresetJson.set(
      json.encodeToString(CustomHdrPreset.serializer(), preset),
    )
    decoderPreferences.activeVideoPreset.set(CUSTOM_PRESET_KEY)
  }

  fun applyCustomPreset() {
    val preset = decodeCustomPreset(decoderPreferences.customHdrPresetJson.get()) ?: return
    applyHdrPassthrough(preset.hdrPassthrough)
    applyTargetPeak(preset.targetPeak)
    applyToneMapping(ToneMappingAlgorithm.fromMpvValue(preset.toneMapping))
    applyToneMappingParam(preset.toneMappingParam)
    applyHdrContrastRecovery(preset.contrastRecovery)
    applyHdrComputePeak(preset.hdrComputePeak)
    applyFilter(VideoFilters.BRIGHTNESS, preset.brightness)
    applyFilter(VideoFilters.CONTRAST, preset.contrast)
    applyFilter(VideoFilters.GAMMA, preset.gamma)
    applyFilter(VideoFilters.SATURATION, preset.saturation)
    applyFilter(VideoFilters.HUE, preset.hue)
    val debanding = Debanding.entries.firstOrNull { it.name == preset.debanding } ?: Debanding.None
    applyDebanding(debanding)
    decoderPreferences.activeVideoPreset.set(CUSTOM_PRESET_KEY)
  }

  fun resetHdrCalibration() {
    applyHdrPassthrough(decoderPreferences.hdrPassthrough.deleteAndGet())
    applyTargetPeak(decoderPreferences.hdrTargetPeak.deleteAndGet())
    applyToneMapping(decoderPreferences.toneMapping.deleteAndGet())
    applyToneMappingParam(decoderPreferences.toneMappingParam.deleteAndGet())
    applyHdrContrastRecovery(decoderPreferences.hdrContrastRecovery.deleteAndGet())
    applyHdrComputePeak(decoderPreferences.hdrComputePeak.deleteAndGet())
    decoderPreferences.activeVideoPreset.set(VideoPreset.Default.name)
  }

  fun resetAllVideoCalibration() {
    resetHdrCalibration()
    resetFilters()
    decoderPreferences.debanding.deleteAndGet()
    resetDebanding()
    decoderPreferences.activeVideoPreset.set(VideoPreset.Default.name)
  }

  fun setDebanding(debanding: Debanding) {
    applyDebanding(debanding)
    markPresetModified()
  }

  fun resetDebanding() {
    mpv.prop("deband", "no")
    mpv.command("vf", "remove", "@deband")
    DebandSettings.entries.forEach { mpv.prop(it.mpvProperty, it.preference(decoderPreferences).deleteAndGet()) }
  }

  fun setDebandSetting(setting: DebandSettings, value: Int) {
    setting.preference(decoderPreferences).set(value)
    mpv.prop(setting.mpvProperty, value)
  }

  fun setFilter(filter: VideoFilters, value: Int) {
    applyFilter(filter, value)
    markPresetModified()
  }

  fun resetFilters() {
    VideoFilters.entries.forEach { mpv.prop(it.mpvProperty, it.preference(decoderPreferences).deleteAndGet()) }
  }

  fun setStatisticsPage(page: Int) {
    if ((page == 0) xor (statisticsPage.value == 0)) mpv.command("script-binding", "stats/display-stats-toggle")
    if (page != 0) mpv.command("script-binding", "stats/display-page-$page")
    advancedPreferences.enabledStatisticsPage.set(page)
  }

  fun setAspect(aspect: VideoAspect, displayRatio: Double) {
    val (ratio, pan) = when (aspect) {
      VideoAspect.Crop -> -1.0 to 1.0
      VideoAspect.Fit -> -1.0 to 0.0
      VideoAspect.Stretch -> displayRatio to 0.0
    }
    mpv.prop("panscan", pan)
    mpv.prop("video-aspect-override", ratio)
    playerPreferences.videoAspect.set(aspect)
  }

  private fun applyHdrPassthrough(enabled: Boolean) {
    decoderPreferences.hdrPassthrough.set(enabled)
    setMpvStringSafe("target-colorspace-hint", if (enabled) "yes" else "no")
  }

  private fun applyTargetPeak(nits: Int) {
    val normalized = if (nits <= 0) 0 else nits.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
    decoderPreferences.hdrTargetPeak.set(normalized)
    setMpvStringSafe("target-peak", if (normalized == 0) "auto" else normalized.toString())
  }

  private fun applyToneMapping(algo: ToneMappingAlgorithm) {
    decoderPreferences.toneMapping.set(algo)
    setMpvStringSafe("tone-mapping", algo.mpvValue)
  }

  private fun applyToneMappingParam(value: Float) {
    val clamped = value.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
    decoderPreferences.toneMappingParam.set(clamped)
    setMpvStringSafe("tone-mapping-param", if (clamped <= 0f) "default" else formatMpvFloat(clamped))
  }

  private fun applyHdrContrastRecovery(value: Float) {
    val clamped = value.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
    decoderPreferences.hdrContrastRecovery.set(clamped)
    setMpvStringSafe("hdr-contrast-recovery", formatMpvFloat(clamped))
  }

  private fun applyHdrComputePeak(enabled: Boolean) {
    decoderPreferences.hdrComputePeak.set(enabled)
    setMpvStringSafe("hdr-compute-peak", if (enabled) "yes" else "no")
  }

  private fun applyFilter(filter: VideoFilters, value: Int) {
    val clamped = value.coerceIn(-100, 100)
    filter.preference(decoderPreferences).set(clamped)
    mpv.prop(filter.mpvProperty, clamped)
  }

  private fun applyDebanding(debanding: Debanding) {
    decoderPreferences.debanding.set(debanding)
    // only one may be on
    mpv.prop("deband", if (debanding == Debanding.GPU) "yes" else "no")
    if (debanding == Debanding.CPU) {
      mpv.command("vf", "add", "@deband:gradfun=radius=12")
    } else {
      mpv.command("vf", "remove", "@deband")
    }
  }

  private fun markPresetModified() {
    if (decoderPreferences.activeVideoPreset.get().isNotEmpty()) {
      decoderPreferences.activeVideoPreset.set("")
    }
  }

  private fun decodeCustomPreset(raw: String): CustomHdrPreset? {
    if (raw.isBlank()) return null
    return runCatching {
      json.decodeFromString(CustomHdrPreset.serializer(), raw)
    }.getOrNull()
  }

  private fun setMpvStringSafe(property: String, value: String) {
    runCatching {
      mpv.prop(property, value)
    }
  }
}
