package live.mehiz.mpvkt.ui.player

import kotlinx.serialization.Serializable
import java.util.Locale

const val CUSTOM_PRESET_KEY = "Custom"
const val HDR_PEAK_MIN = 100
const val HDR_PEAK_MAX = 2000
const val TONE_MAPPING_PARAM_MIN = 0f
const val TONE_MAPPING_PARAM_MAX = 4f
const val HDR_CONTRAST_RECOVERY_MIN = 0f
const val HDR_CONTRAST_RECOVERY_MAX = 2f
const val DEFAULT_HDR_CONTRAST_RECOVERY = 0.3f

val HDR_PEAK_PRESETS = listOf(0, 200, 400, 600, 1000, 1200, 1500, 2000)

fun hdrPeakPresetLabel(nits: Int): String = when (nits) {
  0 -> "Auto"
  1500 -> "1500 Peak"
  1200 -> "1200 HBM"
  600 -> "600 Typ"
  else -> "$nits nits"
}

enum class ToneMappingAlgorithm(val mpvValue: String, val label: String, val description: String) {
  Auto(
    mpvValue = "auto",
    label = "Auto",
    description = "Uses spline on gpu-next and bt.2390 on gpu",
  ),
  Spline(
    mpvValue = "spline",
    label = "Spline",
    description = "Perceptual spline curve preserving bright HDR highlight detail",
  ),
  BT2390(
    mpvValue = "bt.2390",
    label = "BT.2390",
    description = "ITU-R perceptual EETF — bright, punchy midtones matching mpvEx",
  ),
  ST2094_40(
    mpvValue = "st2094-40",
    label = "ST2094-40",
    description = "Dynamic HDR10+ tone-mapping with adaptive spline fallback",
  ),
  BT2446A(
    mpvValue = "bt.2446a",
    label = "BT.2446a",
    description = "ITU-R BT.2446 Method A — darker reference roll-off",
  ),
  Hable(
    mpvValue = "hable",
    label = "Hable",
    description = "Filmic curve with punchy shadows and gradual shoulder",
  ),
  Reinhard(
    mpvValue = "reinhard",
    label = "Reinhard",
    description = "Soft highlight compression well suited for dim viewing",
  ),
  Clip(
    mpvValue = "clip",
    label = "Clip",
    description = "Hard clips luminance above target peak without compression",
  ),
  ;

  companion object {
    fun fromMpvValue(value: String): ToneMappingAlgorithm =
      entries.firstOrNull { it.mpvValue.equals(value, ignoreCase = true) } ?: Auto
  }
}

enum class GamutMappingMode(val mpvValue: String, val label: String, val description: String) {
  Auto(
    mpvValue = "auto",
    label = "Auto",
    description = "Perceptual gamut mapping on gpu-next, desaturate on gpu",
  ),
  Perceptual(
    mpvValue = "perceptual",
    label = "Perceptual",
    description = "Soft knee compression preserving hue balance (gpu-next)",
  ),
  Relative(
    mpvValue = "relative",
    label = "Relative",
    description = "Relative colorimetric mapping with vibrant saturation (gpu-next)",
  ),
  Desaturate(
    mpvValue = "desaturate",
    label = "Desaturate",
    description = "Keeps in-gamut colors untouched; matches vo=gpu / mpvEx",
  ),
  Saturation(
    mpvValue = "saturation",
    label = "Saturation",
    description = "Direct RGB gamut compression without clipping (gpu-next)",
  ),
  Clip(
    mpvValue = "clip",
    label = "Clip",
    description = "Hard-clips out-of-gamut colors for maximum raw punch",
  ),
  ;

  companion object {
    fun fromMpvValue(value: String): GamutMappingMode =
      entries.firstOrNull { it.mpvValue.equals(value, ignoreCase = true) } ?: Auto
  }
}

enum class VideoPreset(
  val title: String,
  val targetPeak: Int,
  val toneMapping: ToneMappingAlgorithm,
  val gamutMapping: GamutMappingMode,
  val toneMappingParam: Float,
  val contrastRecovery: Float,
  val hdrPassthrough: Boolean,
  val brightness: Int,
  val contrast: Int,
  val gamma: Int,
  val saturation: Int,
  val hue: Int,
  val debanding: Debanding,
) {
  Default(
    title = "Default",
    targetPeak = 0,
    toneMapping = ToneMappingAlgorithm.Auto,
    gamutMapping = GamutMappingMode.Auto,
    toneMappingParam = 0.0f,
    contrastRecovery = DEFAULT_HDR_CONTRAST_RECOVERY,
    hdrPassthrough = false,
    brightness = 0,
    contrast = 0,
    gamma = 0,
    saturation = 0,
    hue = 0,
    debanding = Debanding.None,
  ),
  CinemaHdr(
    title = "Cinema HDR",
    targetPeak = 1500,
    toneMapping = ToneMappingAlgorithm.Spline,
    gamutMapping = GamutMappingMode.Auto,
    toneMappingParam = 0.0f,
    contrastRecovery = DEFAULT_HDR_CONTRAST_RECOVERY,
    hdrPassthrough = true,
    brightness = 0,
    contrast = 4,
    gamma = 0,
    saturation = 4,
    hue = 0,
    debanding = Debanding.GPU,
  ),
  Vivid(
    title = "Vivid",
    targetPeak = 1200,
    toneMapping = ToneMappingAlgorithm.Spline,
    gamutMapping = GamutMappingMode.Relative,
    toneMappingParam = 0.0f,
    contrastRecovery = 0.6f,
    hdrPassthrough = false,
    brightness = 3,
    contrast = 10,
    gamma = -2,
    saturation = 18,
    hue = 0,
    debanding = Debanding.GPU,
  ),
  NightDim(
    title = "Night Dim",
    targetPeak = 200,
    toneMapping = ToneMappingAlgorithm.Reinhard,
    gamutMapping = GamutMappingMode.Auto,
    toneMappingParam = 0.5f,
    contrastRecovery = 0.1f,
    hdrPassthrough = false,
    brightness = -12,
    contrast = -6,
    gamma = 8,
    saturation = -8,
    hue = -4,
    debanding = Debanding.None,
  ),
}

@Serializable
data class CustomHdrPreset(
  val name: String = CUSTOM_PRESET_KEY,
  val targetPeak: Int = 0,
  val toneMapping: String = ToneMappingAlgorithm.Auto.mpvValue,
  val gamutMapping: String = GamutMappingMode.Auto.mpvValue,
  val toneMappingParam: Float = 0f,
  val contrastRecovery: Float = DEFAULT_HDR_CONTRAST_RECOVERY,
  val hdrPassthrough: Boolean = false,
  val hdrComputePeak: Boolean = true,
  val brightness: Int = 0,
  val contrast: Int = 0,
  val gamma: Int = 0,
  val saturation: Int = 0,
  val hue: Int = 0,
  val debanding: String = Debanding.None.name,
)

fun isHdrSignal(primaries: String, transfer: String, colormatrix: String): Boolean {
  val gamma = transfer.lowercase(Locale.US)
  val prim = primaries.lowercase(Locale.US)
  val matrix = colormatrix.lowercase(Locale.US)
  return gamma == "pq" ||
    gamma == "hlg" ||
    gamma == "st2084" ||
    matrix == "dolbyvision" ||
    matrix == "ictcp" ||
    prim == "bt.2020"
}

fun formatVideoSignalBadge(primaries: String, transfer: String, colormatrix: String): String {
  val gamma = transfer.lowercase(Locale.US)
  val prim = primaries.lowercase(Locale.US)
  val matrix = colormatrix.lowercase(Locale.US)

  val transferLabel = when {
    matrix == "dolbyvision" -> "Dolby Vision"
    gamma == "pq" || gamma == "st2084" -> "HDR10 / PQ"
    gamma == "hlg" -> "HLG"
    prim == "bt.2020" -> "BT.2020"
    else -> "SDR"
  }

  val primariesLabel = when (prim) {
    "bt.2020" -> "BT.2020"
    "bt.709" -> "BT.709"
    "bt.601-525", "bt.601-625" -> "BT.601"
    "display-p3" -> "Display P3"
    "dci-p3" -> "DCI-P3"
    "" -> null
    else -> primaries.uppercase(Locale.US)
  }

  return if (primariesLabel != null && !transferLabel.equals(primariesLabel, ignoreCase = true)) {
    "$transferLabel · $primariesLabel"
  } else {
    transferLabel
  }
}

internal fun formatMpvFloat(value: Float): String = String.format(Locale.US, "%.2f", value)
