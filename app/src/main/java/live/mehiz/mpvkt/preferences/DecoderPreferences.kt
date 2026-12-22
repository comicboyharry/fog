package live.mehiz.mpvkt.preferences

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import live.mehiz.mpvkt.preferences.preference.PreferenceStore
import live.mehiz.mpvkt.preferences.preference.getEnum
import live.mehiz.mpvkt.ui.player.DEFAULT_HDR_CONTRAST_RECOVERY
import live.mehiz.mpvkt.ui.player.Debanding
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.GamutMappingMode
import live.mehiz.mpvkt.ui.player.ToneMappingAlgorithm
import live.mehiz.mpvkt.ui.player.VideoPreset

@Inject
@SingleIn(AppScope::class)
class DecoderPreferences(preferenceStore: PreferenceStore) {
  companion object {
    const val COLOR_PIPELINE_MIGRATION_VERSION = 2
  }

  val tryHWDecoding = preferenceStore.getBoolean("try_hw_dec", true)
  val gpuNext = preferenceStore.getBoolean("gpu_next", true)
  // Default to OpenGL ES (android) so upstream hwdec_aimagereader runs true zero-copy HW+ (mediacodec).
  // Vulkan (androidvk) remains available as an opt-in experimental toggle (see mpv-player/mpv#18278).
  val useVulkan = preferenceStore.getBoolean("use_vulkan", false)
  val defaultDecoder = preferenceStore.getEnum("default_decoder", Decoder.AutoCopy)
  // Disabled by default: forcing yuv420p destroys 10-bit HDR color pipelines
  val useYUV420P = preferenceStore.getBoolean("use_yuv420p", false)

  val hdrPassthrough = preferenceStore.getBoolean("hdr_passthrough", false)
  val hdrTargetPeak = preferenceStore.getInt("hdr_target_peak", 0)
  // Default to "auto" (spline on gpu-next, bt.2390 on gpu) instead of bt.2446a, which crushes HDR midtones 2.1x-4.9x darker.
  val toneMapping = preferenceStore.getEnum("hdr_tone_mapping", ToneMappingAlgorithm.Auto)
  val gamutMapping = preferenceStore.getEnum("hdr_gamut_mapping", GamutMappingMode.Auto)
  val toneMappingParam = preferenceStore.getFloat("hdr_tone_mapping_param", 0f)
  // Match mpv profile=high-quality / libplacebo PL_COLOR_MAP_HQ_DEFAULTS so tone-mapping retains local contrast.
  val hdrContrastRecovery = preferenceStore.getFloat("hdr_contrast_recovery", DEFAULT_HDR_CONTRAST_RECOVERY)
  val hdrComputePeak = preferenceStore.getBoolean("hdr_compute_peak", true)
  val activeVideoPreset = preferenceStore.getString("active_video_preset", VideoPreset.Default.name)
  val customHdrPresetJson = preferenceStore.getString("custom_hdr_preset_json", "")
  val colorPipelineMigrationVersion = preferenceStore.getInt("color_pipeline_migration_version", 0)

  fun migrateColorPipelineIfNeeded() {
    if (colorPipelineMigrationVersion.get() >= COLOR_PIPELINE_MIGRATION_VERSION) return
    if (activeVideoPreset.get() == VideoPreset.Default.name) {
      if (toneMapping.get() == ToneMappingAlgorithm.BT2446A) {
        toneMapping.set(ToneMappingAlgorithm.Auto)
      }
      if (hdrContrastRecovery.get() == 0.0f) {
        hdrContrastRecovery.set(DEFAULT_HDR_CONTRAST_RECOVERY)
      }
    }
    colorPipelineMigrationVersion.set(COLOR_PIPELINE_MIGRATION_VERSION)
  }

  val debanding = preferenceStore.getEnum("debanding", Debanding.None)
  val debandIterations = preferenceStore.getInt("deband_iterations", 1)
  val debandThreshold = preferenceStore.getInt("deband_threshold", 48)
  val debandRange = preferenceStore.getInt("deband_range", 16)
  val debandGrain = preferenceStore.getInt("deband_grain", 32)

  val brightnessFilter = preferenceStore.getInt("filter_brightness")
  val saturationFilter = preferenceStore.getInt("filter_saturation")
  val gammaFilter = preferenceStore.getInt("filter_gamma")
  val contrastFilter = preferenceStore.getInt("filter_contrast")
  val hueFilter = preferenceStore.getInt("filter_hue")
}
