package live.mehiz.mpvkt.ui.player.manager

import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.propFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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
import live.mehiz.mpvkt.ui.player.GamutMappingMode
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
  private val asyncWriter: MpvAsyncPropertyWriter,
  val isHdrPassthroughSupported: Boolean = false,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  val decoder: StateFlow<Decoder> = combine(
    mpv.propFlow<String>("hwdec-current"),
    decoderPreferences.defaultDecoder.changes(),
    decoderPreferences.tryHWDecoding.changes(),
  ) { current, configured, tryHw ->
    Decoder.getActiveDecoderFromHwdecCurrent(
      current = current.orEmpty(),
      configured = configured,
      tryHw = tryHw,
    )
  }.stateIn(
    scope,
    SharingStarted.Eagerly,
    Decoder.getActiveDecoderFromHwdecCurrent(
      current = "",
      configured = decoderPreferences.defaultDecoder.get(),
      tryHw = decoderPreferences.tryHWDecoding.get(),
    ),
  )
  val isHwdecFallbackToSw: StateFlow<Boolean> = combine(
    mpv.propFlow<String>("hwdec-current"),
    decoderPreferences.tryHWDecoding.changes(),
  ) { current, tryHw ->
    tryHw && current == "no"
  }.stateIn(
    scope,
    SharingStarted.Eagerly,
    false,
  )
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
  val gamutMapping: StateFlow<GamutMappingMode> = decoderPreferences.gamutMapping.stateIn(scope)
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

  val isDolbyVision: StateFlow<Boolean> = videoColormatrix
    .map { it.equals("dolbyvision", ignoreCase = true) }
    .stateIn(
      scope,
      SharingStarted.Eagerly,
      videoColormatrix.value.equals("dolbyvision", ignoreCase = true),
    )

  val effectiveHdrPassthrough: StateFlow<Boolean> = combine(
    hdrPassthrough,
    isHdrContent,
    isDolbyVision,
  ) { pref, hdr, dv ->
    isHdrPassthroughSupported && pref && hdr && !dv
  }.stateIn(
    scope,
    SharingStarted.Eagerly,
    isHdrPassthroughSupported && hdrPassthrough.value && isHdrContent.value && !isDolbyVision.value,
  )

  init {
    effectiveHdrPassthrough
      .drop(1)
      .distinctUntilChanged()
      .onEach { effective ->
        asyncWriter.runOffMain {
          applyEffectiveHdrPipeline(
            passthrough = effective,
            targetPeak = decoderPreferences.hdrTargetPeak.get(),
            contrastRecovery = decoderPreferences.hdrContrastRecovery.get(),
            computePeak = decoderPreferences.hdrComputePeak.get(),
          )
        }
      }
      .launchIn(scope)
  }

  fun setDecoder(decoder: Decoder) {
    val hwdecValue = when (decoder) {
      Decoder.AutoCopy, Decoder.Auto -> Decoder.HW_FALLBACK_CHAIN
      else -> decoder.value
    }
    asyncWriter.setString("hwdec", hwdecValue)
    asyncWriter.runOffMain {
      decoderPreferences.defaultDecoder.set(decoder)
      decoderPreferences.tryHWDecoding.set(decoder != Decoder.SW)
    }
  }

  fun cycleDecoder() {
    setDecoder(
      when (decoder.value) {
        Decoder.AutoCopy, Decoder.Auto -> Decoder.HWPlus
        Decoder.HWPlus -> Decoder.HW
        Decoder.HW -> Decoder.SW
        Decoder.SW -> Decoder.AutoCopy
      },
    )
  }

  fun setHdrPassthrough(enabled: Boolean) {
    applyHdrPassthrough(enabled)
    markPresetModified()
  }

  fun setTargetPeak(nits: Int, persist: Boolean = true) {
    val normalized = if (nits <= 0) 0 else nits.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
    asyncWriter.setString("target-peak", if (normalized == 0) "auto" else normalized.toString())
    if (persist) {
      asyncWriter.runOffMain {
        decoderPreferences.hdrTargetPeak.set(normalized)
        markPresetModifiedSync()
      }
    }
  }

  fun setToneMapping(algo: ToneMappingAlgorithm) {
    applyToneMapping(algo)
    markPresetModified()
  }

  fun setGamutMapping(mode: GamutMappingMode) {
    applyGamutMapping(mode)
    markPresetModified()
  }

  fun setToneMappingParam(value: Float, persist: Boolean = true) {
    val clamped = value.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
    asyncWriter.setString("tone-mapping-param", if (clamped <= 0f) "default" else formatMpvFloat(clamped))
    if (persist) {
      asyncWriter.runOffMain {
        decoderPreferences.toneMappingParam.set(clamped)
        markPresetModifiedSync()
      }
    }
  }

  fun setHdrContrastRecovery(value: Float, persist: Boolean = true) {
    val clamped = value.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
    asyncWriter.setString(
      "hdr-contrast-recovery",
      if (effectiveHdrPassthrough.value) "0.00" else formatMpvFloat(clamped),
    )
    if (persist) {
      asyncWriter.runOffMain {
        decoderPreferences.hdrContrastRecovery.set(clamped)
        markPresetModifiedSync()
      }
    }
  }

  fun setHdrComputePeak(enabled: Boolean) {
    applyHdrComputePeak(enabled)
    markPresetModified()
  }

  fun applyPreset(preset: VideoPreset) {
    asyncWriter.invalidate(
      "target-colorspace-hint",
      "target-peak",
      "tone-mapping",
      "tone-mapping-param",
      "gamut-mapping-mode",
      "hdr-contrast-recovery",
      "hdr-contrast-smoothness",
      "hdr-peak-percentile",
      "hdr-compute-peak",
    )
    val normalizedPeak = if (preset.targetPeak <= 0) 0 else preset.targetPeak.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
    val clampedParam = preset.toneMappingParam.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
    val clampedRecovery = preset.contrastRecovery.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
    applyToneMapping(preset.toneMapping)
    applyGamutMapping(preset.gamutMapping)
    applyToneMappingParam(clampedParam)
    applyFilter(VideoFilters.BRIGHTNESS, preset.brightness)
    applyFilter(VideoFilters.CONTRAST, preset.contrast)
    applyFilter(VideoFilters.GAMMA, preset.gamma)
    applyFilter(VideoFilters.SATURATION, preset.saturation)
    applyFilter(VideoFilters.HUE, preset.hue)
    applyDebanding(preset.debanding)
    asyncWriter.runOffMain {
      decoderPreferences.hdrPassthrough.set(preset.hdrPassthrough)
      decoderPreferences.hdrTargetPeak.set(normalizedPeak)
      decoderPreferences.hdrContrastRecovery.set(clampedRecovery)
      applyEffectiveHdrPipeline(
        passthrough = preset.hdrPassthrough,
        targetPeak = normalizedPeak,
        contrastRecovery = clampedRecovery,
        computePeak = decoderPreferences.hdrComputePeak.get(),
      )
      decoderPreferences.activeVideoPreset.set(preset.name)
    }
  }

  fun saveCustomPreset(name: String) {
    asyncWriter.runOffMain {
      val preset = CustomHdrPreset(
        name = name.trim().ifBlank { CUSTOM_PRESET_KEY },
        targetPeak = decoderPreferences.hdrTargetPeak.get(),
        toneMapping = decoderPreferences.toneMapping.get().mpvValue,
        gamutMapping = decoderPreferences.gamutMapping.get().mpvValue,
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
  }

  fun applyCustomPreset() {
    asyncWriter.runOffMain {
      val preset = decodeCustomPreset(decoderPreferences.customHdrPresetJson.get()) ?: return@runOffMain
      asyncWriter.invalidate(
        "target-colorspace-hint",
        "target-peak",
        "tone-mapping",
        "tone-mapping-param",
        "gamut-mapping-mode",
        "hdr-contrast-recovery",
        "hdr-contrast-smoothness",
        "hdr-peak-percentile",
        "hdr-compute-peak",
      )
      val normalizedPeak = if (preset.targetPeak <= 0) 0 else preset.targetPeak.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
      val clampedRecovery = preset.contrastRecovery.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
      val clampedParam = preset.toneMappingParam.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
      val toneMappingAlgo = ToneMappingAlgorithm.fromMpvValue(preset.toneMapping)
      val gamutMappingMode = GamutMappingMode.fromMpvValue(preset.gamutMapping)
      decoderPreferences.hdrPassthrough.set(preset.hdrPassthrough)
      decoderPreferences.hdrTargetPeak.set(normalizedPeak)
      decoderPreferences.toneMapping.set(toneMappingAlgo)
      decoderPreferences.gamutMapping.set(gamutMappingMode)
      decoderPreferences.toneMappingParam.set(clampedParam)
      decoderPreferences.hdrContrastRecovery.set(clampedRecovery)
      decoderPreferences.hdrComputePeak.set(preset.hdrComputePeak)
      asyncWriter.setString("tone-mapping", toneMappingAlgo.mpvValue)
      asyncWriter.setString("gamut-mapping-mode", gamutMappingMode.mpvValue)
      asyncWriter.setString("tone-mapping-param", if (clampedParam <= 0f) "default" else formatMpvFloat(clampedParam))
      applyEffectiveHdrPipeline(
        passthrough = preset.hdrPassthrough,
        targetPeak = normalizedPeak,
        contrastRecovery = clampedRecovery,
        computePeak = preset.hdrComputePeak,
      )
      applyFilter(VideoFilters.BRIGHTNESS, preset.brightness)
      applyFilter(VideoFilters.CONTRAST, preset.contrast)
      applyFilter(VideoFilters.GAMMA, preset.gamma)
      applyFilter(VideoFilters.SATURATION, preset.saturation)
      applyFilter(VideoFilters.HUE, preset.hue)
      val debanding = Debanding.entries.firstOrNull { it.name == preset.debanding } ?: Debanding.None
      applyDebanding(debanding)
      decoderPreferences.activeVideoPreset.set(CUSTOM_PRESET_KEY)
    }
  }

  fun resetHdrCalibration() {
    asyncWriter.runOffMain {
      resetHdrCalibrationSync()
      decoderPreferences.activeVideoPreset.set(VideoPreset.Default.name)
    }
  }

  fun resetAllVideoCalibration() {
    asyncWriter.runOffMain {
      resetHdrCalibrationSync()
      resetFiltersSync()
      decoderPreferences.debanding.deleteAndGet()
      resetDebandingSync()
      decoderPreferences.activeVideoPreset.set(VideoPreset.Default.name)
    }
  }

  fun setDebanding(debanding: Debanding) {
    applyDebanding(debanding)
    markPresetModified()
  }

  fun resetDebanding() {
    asyncWriter.setString("deband", "no")
    asyncWriter.runOffMain { resetDebandingSync() }
  }

  fun setDebandSetting(setting: DebandSettings, value: Int, persist: Boolean = true) {
    asyncWriter.setInt(setting.mpvProperty, value)
    if (persist) {
      asyncWriter.runOffMain { setting.preference(decoderPreferences).set(value) }
    }
  }

  fun setFilter(filter: VideoFilters, value: Int, persist: Boolean = true) {
    val clamped = value.coerceIn(-100, 100)
    asyncWriter.setInt(filter.mpvProperty, clamped)
    if (persist) {
      asyncWriter.runOffMain {
        filter.preference(decoderPreferences).set(clamped)
        markPresetModifiedSync()
      }
    }
  }

  fun resetFilters() {
    asyncWriter.runOffMain { resetFiltersSync() }
  }

  private fun resetHdrCalibrationSync() {
    val hdrPassthrough = decoderPreferences.hdrPassthrough.deleteAndGet()
    val targetPeak = decoderPreferences.hdrTargetPeak.deleteAndGet()
    val toneMapping = decoderPreferences.toneMapping.deleteAndGet()
    val gamutMapping = decoderPreferences.gamutMapping.deleteAndGet()
    val toneMappingParam = decoderPreferences.toneMappingParam.deleteAndGet()
    val contrastRecovery = decoderPreferences.hdrContrastRecovery.deleteAndGet()
    val computePeak = decoderPreferences.hdrComputePeak.deleteAndGet()
    asyncWriter.invalidate(
      "target-colorspace-hint",
      "target-peak",
      "tone-mapping",
      "tone-mapping-param",
      "gamut-mapping-mode",
      "hdr-contrast-recovery",
      "hdr-contrast-smoothness",
      "hdr-peak-percentile",
      "hdr-compute-peak",
    )
    asyncWriter.setString("tone-mapping", toneMapping.mpvValue)
    asyncWriter.setString("gamut-mapping-mode", gamutMapping.mpvValue)
    val clampedParam = toneMappingParam.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
    asyncWriter.setString("tone-mapping-param", if (clampedParam <= 0f) "default" else formatMpvFloat(clampedParam))
    applyEffectiveHdrPipeline(
      passthrough = hdrPassthrough,
      targetPeak = targetPeak,
      contrastRecovery = contrastRecovery,
      computePeak = computePeak,
    )
  }

  private fun resetFiltersSync() {
    VideoFilters.entries.forEach { filter ->
      val default = filter.preference(decoderPreferences).deleteAndGet()
      asyncWriter.setInt(filter.mpvProperty, default)
    }
  }

  private fun resetDebandingSync() {
    asyncWriter.setString("deband", "no")
    mpv.command("vf", "remove", "@deband")
    DebandSettings.entries.forEach {
      asyncWriter.setInt(it.mpvProperty, it.preference(decoderPreferences).deleteAndGet())
    }
  }

  fun setStatisticsPage(page: Int) {
    val prevPage = statisticsPage.value
    asyncWriter.runOffMain {
      if ((page == 0) xor (prevPage == 0)) mpv.command("script-binding", "stats/display-stats-toggle")
      if (page != 0) mpv.command("script-binding", "stats/display-page-$page")
      advancedPreferences.enabledStatisticsPage.set(page)
    }
  }

  fun setAspect(aspect: VideoAspect, displayRatio: Double) {
    val (ratio, pan) = when (aspect) {
      VideoAspect.Crop -> -1.0 to 1.0
      VideoAspect.Fit -> -1.0 to 0.0
      VideoAspect.Stretch -> displayRatio to 0.0
    }
    asyncWriter.setDouble("panscan", pan)
    asyncWriter.setDouble("video-aspect-override", ratio)
    asyncWriter.runOffMain { playerPreferences.videoAspect.set(aspect) }
  }

  /**
   * Applies effective HDR pipeline properties while enforcing the Mali-G615 SSBO-stall guard
   * and disabling passthrough for SDR and Dolby Vision content:
   * - effectivePassthrough=true: enables colorspace hint, disables compute-peak, forces contrast-recovery to 0.00.
   * - effectivePassthrough=false: disables colorspace hint, maps compute-peak to "auto"/"no" (never "yes"), applies contrast recovery.
   */
  private fun applyEffectiveHdrPipeline(
    passthrough: Boolean,
    targetPeak: Int,
    contrastRecovery: Float,
    computePeak: Boolean,
  ) {
    val effectivePassthrough = isHdrPassthroughSupported && passthrough && isHdrContent.value && !isDolbyVision.value
    val normalizedPeak = if (targetPeak <= 0) 0 else targetPeak.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
    val clampedRecovery = contrastRecovery.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
    asyncWriter.setString("target-colorspace-hint", if (effectivePassthrough) "yes" else "no")
    asyncWriter.setString("target-peak", if (normalizedPeak == 0) "auto" else normalizedPeak.toString())
    asyncWriter.setString("hdr-contrast-smoothness", "3.5")
    asyncWriter.setString("hdr-peak-percentile", "99.995")
    if (effectivePassthrough) {
      asyncWriter.setString("hdr-contrast-recovery", "0.00")
      asyncWriter.setString("hdr-compute-peak", "no")
    } else {
      asyncWriter.setString("hdr-contrast-recovery", formatMpvFloat(clampedRecovery))
      asyncWriter.setString("hdr-compute-peak", if (computePeak) "auto" else "no")
    }
  }

  private fun applyHdrPassthrough(enabled: Boolean, syncDependentHdrProps: Boolean = true) {
    asyncWriter.invalidate(
      "target-colorspace-hint",
      "target-peak",
      "tone-mapping",
      "gamut-mapping-mode",
      "hdr-contrast-recovery",
      "hdr-contrast-smoothness",
      "hdr-peak-percentile",
      "hdr-compute-peak",
    )
    val effectivePassthrough = isHdrPassthroughSupported && enabled && isHdrContent.value && !isDolbyVision.value
    asyncWriter.setString("target-colorspace-hint", if (effectivePassthrough) "yes" else "no")
    asyncWriter.runOffMain {
      decoderPreferences.hdrPassthrough.set(enabled)
      if (syncDependentHdrProps) {
        asyncWriter.setString("tone-mapping", decoderPreferences.toneMapping.get().mpvValue)
        asyncWriter.setString("gamut-mapping-mode", decoderPreferences.gamutMapping.get().mpvValue)
        applyEffectiveHdrPipeline(
          passthrough = enabled,
          targetPeak = decoderPreferences.hdrTargetPeak.get(),
          contrastRecovery = decoderPreferences.hdrContrastRecovery.get(),
          computePeak = decoderPreferences.hdrComputePeak.get(),
        )
      }
    }
  }

  private fun applyTargetPeak(nits: Int) {
    val normalized = if (nits <= 0) 0 else nits.coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
    asyncWriter.setString("target-peak", if (normalized == 0) "auto" else normalized.toString())
    asyncWriter.runOffMain { decoderPreferences.hdrTargetPeak.set(normalized) }
  }

  private fun applyToneMapping(algo: ToneMappingAlgorithm) {
    asyncWriter.setString("tone-mapping", algo.mpvValue)
    asyncWriter.runOffMain { decoderPreferences.toneMapping.set(algo) }
  }

  private fun applyGamutMapping(mode: GamutMappingMode) {
    asyncWriter.setString("gamut-mapping-mode", mode.mpvValue)
    asyncWriter.runOffMain { decoderPreferences.gamutMapping.set(mode) }
  }

  private fun applyToneMappingParam(value: Float) {
    val clamped = value.coerceIn(TONE_MAPPING_PARAM_MIN, TONE_MAPPING_PARAM_MAX)
    asyncWriter.setString("tone-mapping-param", if (clamped <= 0f) "default" else formatMpvFloat(clamped))
    asyncWriter.runOffMain { decoderPreferences.toneMappingParam.set(clamped) }
  }

  private fun applyHdrContrastRecovery(value: Float) {
    val clamped = value.coerceIn(HDR_CONTRAST_RECOVERY_MIN, HDR_CONTRAST_RECOVERY_MAX)
    asyncWriter.runOffMain {
      decoderPreferences.hdrContrastRecovery.set(clamped)
      applyEffectiveHdrPipeline(
        passthrough = decoderPreferences.hdrPassthrough.get(),
        targetPeak = decoderPreferences.hdrTargetPeak.get(),
        contrastRecovery = clamped,
        computePeak = decoderPreferences.hdrComputePeak.get(),
      )
    }
  }

  private fun applyHdrComputePeak(enabled: Boolean) {
    asyncWriter.runOffMain {
      decoderPreferences.hdrComputePeak.set(enabled)
      applyEffectiveHdrPipeline(
        passthrough = decoderPreferences.hdrPassthrough.get(),
        targetPeak = decoderPreferences.hdrTargetPeak.get(),
        contrastRecovery = decoderPreferences.hdrContrastRecovery.get(),
        computePeak = enabled,
      )
    }
  }

  private fun applyFilter(filter: VideoFilters, value: Int) {
    val clamped = value.coerceIn(-100, 100)
    asyncWriter.setInt(filter.mpvProperty, clamped)
    asyncWriter.runOffMain { filter.preference(decoderPreferences).set(clamped) }
  }

  private fun applyDebanding(debanding: Debanding) {
    // only one may be on
    asyncWriter.setString("deband", if (debanding == Debanding.GPU) "yes" else "no")
    asyncWriter.runOffMain {
      decoderPreferences.debanding.set(debanding)
      if (debanding == Debanding.CPU) {
        mpv.command("vf", "add", "@deband:gradfun=radius=12")
      } else {
        mpv.command("vf", "remove", "@deband")
      }
    }
  }

  private fun markPresetModified() {
    asyncWriter.runOffMain { markPresetModifiedSync() }
  }

  private fun markPresetModifiedSync() {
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
}
