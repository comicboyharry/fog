package live.mehiz.mpvkt.ui.preferences

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.preferences.preference.collectAsState
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.player.Debanding
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.GamutMappingMode
import live.mehiz.mpvkt.ui.player.HDR_PEAK_PRESETS
import live.mehiz.mpvkt.ui.player.ToneMappingAlgorithm
import live.mehiz.mpvkt.ui.player.hdrPeakPresetLabel
import live.mehiz.mpvkt.ui.utils.LocalBackStack
import me.zhanghai.compose.preference.ListPreference
import me.zhanghai.compose.preference.PreferenceCategory
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference

private val DEFAULT_DECODER_OPTIONS = listOf(
  Decoder.AutoCopy,
  Decoder.HW,
  Decoder.HWPlus,
  Decoder.SW,
)

private fun decoderLabelRes(decoder: Decoder): Int = when (decoder) {
  Decoder.AutoCopy, Decoder.Auto -> R.string.pref_decoder_option_auto_copy
  Decoder.HW -> R.string.pref_decoder_option_hw
  Decoder.HWPlus -> R.string.pref_decoder_option_hw_plus
  Decoder.SW -> R.string.pref_decoder_option_sw
}

@Serializable
object DecoderPreferencesScreen : Screen {
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val preferences = App.graph.decoderPreferences
    val backstack = LocalBackStack.current
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(stringResource(R.string.pref_decoder))
          },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = stringResource(R.string.generic_back),
              )
            }
          },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding),
        ) {
          val tryHWDecoding by preferences.tryHWDecoding.collectAsState()
          val defaultDecoder by preferences.defaultDecoder.collectAsState()
          SwitchPreference(
            value = tryHWDecoding,
            onValueChange = { enabled ->
              preferences.tryHWDecoding.set(enabled)
              if (!enabled) {
                preferences.defaultDecoder.set(Decoder.SW)
              } else if (defaultDecoder == Decoder.SW) {
                preferences.defaultDecoder.set(Decoder.AutoCopy)
              }
            },
            title = { Text(stringResource(R.string.pref_decoder_try_hw_dec_title)) },
          )
          ListPreference(
            value = if (defaultDecoder == Decoder.Auto) Decoder.AutoCopy else defaultDecoder,
            onValueChange = { selected ->
              preferences.defaultDecoder.set(selected)
              preferences.tryHWDecoding.set(selected != Decoder.SW)
            },
            values = DEFAULT_DECODER_OPTIONS,
            valueToText = { AnnotatedString(context.getString(decoderLabelRes(it))) },
            title = { Text(stringResource(R.string.pref_decoder_default_decoder_title)) },
            summary = { Text(stringResource(decoderLabelRes(defaultDecoder))) },
          )
          val gpuNext by preferences.gpuNext.collectAsState()
          SwitchPreference(
            value = gpuNext,
            onValueChange = {
              preferences.gpuNext.set(it)
            },
            title = { Text(stringResource(R.string.pref_decoder_gpu_next_title)) },
            summary = { Text(stringResource(R.string.pref_decoder_gpu_next_summary)) },
          )
          val useVulkan by preferences.useVulkan.collectAsState()
          SwitchPreference(
            value = useVulkan,
            onValueChange = preferences.useVulkan::set,
            title = { Text(stringResource(R.string.pref_decoder_vulkan_title)) },
            summary = { Text(stringResource(R.string.pref_decoder_vulkan_summary)) },
          )
          val debanding by preferences.debanding.collectAsState()
          ListPreference(
            value = debanding,
            onValueChange = { preferences.debanding.set(it) },
            values = Debanding.entries,
            valueToText = { AnnotatedString(context.getString(it.titleRes)) },
            title = { Text(stringResource(R.string.pref_decoder_debanding_title)) },
            summary = { Text(stringResource(debanding.titleRes)) },
          )
          val useYUV420p by preferences.useYUV420P.collectAsState()
          SwitchPreference(
            value = useYUV420p,
            onValueChange = {
              preferences.useYUV420P.set(it)
            },
            title = { Text(stringResource(R.string.pref_decoder_yuv420p_title)) },
            summary = { Text(stringResource(R.string.pref_decoder_yuv420p_hdr_warning)) },
          )

          PreferenceCategory(
            title = { Text(stringResource(R.string.pref_decoder_hdr_category)) },
          )
          val hdrPassthrough by preferences.hdrPassthrough.collectAsState()
          SwitchPreference(
            value = hdrPassthrough,
            onValueChange = preferences.hdrPassthrough::set,
            title = { Text(stringResource(R.string.pref_decoder_hdr_passthrough_title)) },
            summary = { Text(stringResource(R.string.pref_decoder_hdr_passthrough_summary)) },
          )
          val toneMapping by preferences.toneMapping.collectAsState()
          ListPreference(
            value = toneMapping,
            onValueChange = preferences.toneMapping::set,
            values = ToneMappingAlgorithm.entries,
            valueToText = {
              AnnotatedString(
                context.getString(R.string.pref_decoder_tone_mapping_summary, it.label, it.description),
              )
            },
            title = { Text(stringResource(R.string.pref_decoder_tone_mapping_title)) },
            summary = {
              Text(stringResource(R.string.pref_decoder_tone_mapping_summary, toneMapping.label, toneMapping.description))
            },
          )
          val gamutMapping by preferences.gamutMapping.collectAsState()
          ListPreference(
            value = gamutMapping,
            onValueChange = preferences.gamutMapping::set,
            values = GamutMappingMode.entries,
            valueToText = {
              AnnotatedString(
                context.getString(R.string.pref_decoder_tone_mapping_summary, it.label, it.description),
              )
            },
            title = { Text(stringResource(R.string.pref_decoder_gamut_mapping_title)) },
            summary = {
              Text(stringResource(R.string.pref_decoder_tone_mapping_summary, gamutMapping.label, gamutMapping.description))
            },
          )
          val targetPeak by preferences.hdrTargetPeak.collectAsState()
          ListPreference(
            value = targetPeak,
            onValueChange = preferences.hdrTargetPeak::set,
            values = HDR_PEAK_PRESETS,
            valueToText = { peak -> AnnotatedString(hdrPeakPresetLabel(peak)) },
            title = { Text(stringResource(R.string.pref_decoder_target_peak_title)) },
            summary = { Text(hdrPeakPresetLabel(targetPeak)) },
          )
          val hdrComputePeak by preferences.hdrComputePeak.collectAsState()
          SwitchPreference(
            value = hdrComputePeak,
            onValueChange = preferences.hdrComputePeak::set,
            title = { Text(stringResource(R.string.pref_decoder_hdr_compute_peak_title)) },
            summary = { Text(stringResource(R.string.pref_decoder_hdr_compute_peak_summary)) },
          )
        }
      }
    }
  }
}
