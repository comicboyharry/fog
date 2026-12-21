package live.mehiz.mpvkt.ui.player.controls.components.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotInterested
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.ExpandableCard
import live.mehiz.mpvkt.ui.player.CUSTOM_PRESET_KEY
import live.mehiz.mpvkt.ui.player.CustomHdrPreset
import live.mehiz.mpvkt.ui.player.Debanding
import live.mehiz.mpvkt.ui.player.HDR_CONTRAST_RECOVERY_MAX
import live.mehiz.mpvkt.ui.player.HDR_CONTRAST_RECOVERY_MIN
import live.mehiz.mpvkt.ui.player.HDR_PEAK_MAX
import live.mehiz.mpvkt.ui.player.HDR_PEAK_MIN
import live.mehiz.mpvkt.ui.player.HDR_PEAK_PRESETS
import live.mehiz.mpvkt.ui.player.TONE_MAPPING_PARAM_MAX
import live.mehiz.mpvkt.ui.player.TONE_MAPPING_PARAM_MIN
import live.mehiz.mpvkt.ui.player.ToneMappingAlgorithm
import live.mehiz.mpvkt.ui.player.VideoFilters
import live.mehiz.mpvkt.ui.player.VideoPreset
import live.mehiz.mpvkt.ui.player.controls.CARDS_MAX_WIDTH
import live.mehiz.mpvkt.ui.player.controls.components.panels.components.MultiCardPanel
import live.mehiz.mpvkt.ui.player.controls.panelCardsColors
import live.mehiz.mpvkt.ui.player.formatVideoSignalBadge
import live.mehiz.mpvkt.ui.player.manager.VideoSettings
import live.mehiz.mpvkt.ui.theme.spacing
import java.util.Locale
import kotlin.math.roundToInt

private const val PEAK_STEP_NITS = 50f
private const val PEAK_SNAP_TO_AUTO_THRESHOLD = 75f
private const val FLOAT_SLIDER_PRECISION = 100f

private val EQUALIZER_FILTER_ORDER = listOf(
  VideoFilters.BRIGHTNESS,
  VideoFilters.CONTRAST,
  VideoFilters.GAMMA,
  VideoFilters.SATURATION,
  VideoFilters.HUE,
)

private val DEBAND_DISPLAY_ORDER = listOf(
  Debanding.None,
  Debanding.GPU,
  Debanding.CPU,
)

@Composable
fun HdrCalibrationPanel(
  videoSettings: VideoSettings,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isHdrContent by videoSettings.isHdrContent.collectAsState()
  val videoPrimaries by videoSettings.videoPrimaries.collectAsState()
  val videoTransfer by videoSettings.videoTransfer.collectAsState()
  val videoColormatrix by videoSettings.videoColormatrix.collectAsState()
  val hdrPassthrough by videoSettings.hdrPassthrough.collectAsState()
  val targetPeak by videoSettings.targetPeak.collectAsState()
  val toneMapping by videoSettings.toneMapping.collectAsState()
  val toneMappingParam by videoSettings.toneMappingParam.collectAsState()
  val hdrContrastRecovery by videoSettings.hdrContrastRecovery.collectAsState()
  val hdrComputePeak by videoSettings.hdrComputePeak.collectAsState()
  val activePreset by videoSettings.activePreset.collectAsState()
  val customPreset by videoSettings.customHdrPreset.collectAsState()
  val deband by videoSettings.debanding.collectAsState()
  val isGpuNextEnabled by videoSettings.isGpuNext.collectAsState()

  val brightness by videoSettings.filters.getValue(VideoFilters.BRIGHTNESS).collectAsState()
  val contrast by videoSettings.filters.getValue(VideoFilters.CONTRAST).collectAsState()
  val gamma by videoSettings.filters.getValue(VideoFilters.GAMMA).collectAsState()
  val saturation by videoSettings.filters.getValue(VideoFilters.SATURATION).collectAsState()
  val hue by videoSettings.filters.getValue(VideoFilters.HUE).collectAsState()

  HdrCalibrationPanel(
    onDismissRequest = onDismissRequest,
    isHdrContent = isHdrContent,
    videoPrimaries = videoPrimaries,
    videoTransfer = videoTransfer,
    videoColormatrix = videoColormatrix,
    hdrPassthrough = hdrPassthrough,
    targetPeak = targetPeak,
    toneMapping = toneMapping,
    toneMappingParam = toneMappingParam,
    hdrContrastRecovery = hdrContrastRecovery,
    hdrComputePeak = hdrComputePeak,
    activePreset = activePreset,
    customPreset = customPreset,
    filterValue = { filter ->
      when (filter) {
        VideoFilters.BRIGHTNESS -> brightness
        VideoFilters.CONTRAST -> contrast
        VideoFilters.GAMMA -> gamma
        VideoFilters.SATURATION -> saturation
        VideoFilters.HUE -> hue
      }
    },
    deband = deband,
    isGpuNextEnabled = isGpuNextEnabled,
    onHdrPassthroughChange = videoSettings::setHdrPassthrough,
    onTargetPeakChange = videoSettings::setTargetPeak,
    onToneMappingChange = videoSettings::setToneMapping,
    onToneMappingParamChange = videoSettings::setToneMappingParam,
    onHdrContrastRecoveryChange = videoSettings::setHdrContrastRecovery,
    onHdrComputePeakChange = videoSettings::setHdrComputePeak,
    onApplyPreset = videoSettings::applyPreset,
    onApplyCustomPreset = videoSettings::applyCustomPreset,
    onSaveCustomPreset = videoSettings::saveCustomPreset,
    onVideoFilterChange = videoSettings::setFilter,
    onDebandChange = videoSettings::setDebanding,
    onResetHdr = videoSettings::resetHdrCalibration,
    onResetAll = videoSettings::resetAllVideoCalibration,
    modifier = modifier,
  )
}

@Composable
fun HdrCalibrationPanel(
  onDismissRequest: () -> Unit,
  isHdrContent: Boolean,
  videoPrimaries: String,
  videoTransfer: String,
  videoColormatrix: String,
  hdrPassthrough: Boolean,
  targetPeak: Int,
  toneMapping: ToneMappingAlgorithm,
  toneMappingParam: Float,
  hdrContrastRecovery: Float,
  hdrComputePeak: Boolean,
  activePreset: String,
  customPreset: CustomHdrPreset?,
  filterValue: (VideoFilters) -> Int,
  deband: Debanding,
  isGpuNextEnabled: Boolean,
  onHdrPassthroughChange: (Boolean) -> Unit,
  onTargetPeakChange: (Int) -> Unit,
  onToneMappingChange: (ToneMappingAlgorithm) -> Unit,
  onToneMappingParamChange: (Float) -> Unit,
  onHdrContrastRecoveryChange: (Float) -> Unit,
  onHdrComputePeakChange: (Boolean) -> Unit,
  onApplyPreset: (VideoPreset) -> Unit,
  onApplyCustomPreset: () -> Unit,
  onSaveCustomPreset: (String) -> Unit,
  onVideoFilterChange: (VideoFilters, Int) -> Unit,
  onDebandChange: (Debanding) -> Unit,
  onResetHdr: () -> Unit,
  onResetAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSaveCustomDialog by remember { mutableStateOf(false) }

  if (showSaveCustomDialog) {
    val fallbackCustomName = stringResource(R.string.hdr_preset_custom_default_name)
    val defaultName = customPreset?.name?.takeIf { it.isNotBlank() } ?: fallbackCustomName
    SaveCustomPresetDialog(
      initialName = defaultName,
      onDismiss = { showSaveCustomDialog = false },
      onSave = { name ->
        onSaveCustomPreset(name)
        showSaveCustomDialog = false
      },
    )
  }

  MultiCardPanel(
    onDismissRequest = onDismissRequest,
    titleRes = R.string.hdr_panel_title,
    cardCount = 3,
    modifier = modifier,
  ) { index, cardModifier ->
    when (index) {
      0 -> HdrSignalPresetsCard(
        isHdrContent = isHdrContent,
        videoPrimaries = videoPrimaries,
        videoTransfer = videoTransfer,
        videoColormatrix = videoColormatrix,
        hdrPassthrough = hdrPassthrough,
        activePreset = activePreset,
        customPreset = customPreset,
        onHdrPassthroughChange = onHdrPassthroughChange,
        onApplyPreset = onApplyPreset,
        onApplyCustomPreset = onApplyCustomPreset,
        onRequestSaveCustom = { showSaveCustomDialog = true },
        onResetHdr = onResetHdr,
        modifier = cardModifier,
      )

      1 -> HdrToneMappingCard(
        hdrPassthrough = hdrPassthrough,
        targetPeak = targetPeak,
        toneMapping = toneMapping,
        toneMappingParam = toneMappingParam,
        hdrContrastRecovery = hdrContrastRecovery,
        hdrComputePeak = hdrComputePeak,
        onTargetPeakChange = onTargetPeakChange,
        onToneMappingChange = onToneMappingChange,
        onToneMappingParamChange = onToneMappingParamChange,
        onHdrContrastRecoveryChange = onHdrContrastRecoveryChange,
        onHdrComputePeakChange = onHdrComputePeakChange,
        modifier = cardModifier,
      )

      2 -> HdrEqualizerCard(
        filterValue = filterValue,
        deband = deband,
        isGpuNextEnabled = isGpuNextEnabled,
        onVideoFilterChange = onVideoFilterChange,
        onDebandChange = onDebandChange,
        onResetAll = onResetAll,
        modifier = cardModifier,
      )

      else -> {}
    }
  }
}

@Composable
private fun HdrSignalPresetsCard(
  isHdrContent: Boolean,
  videoPrimaries: String,
  videoTransfer: String,
  videoColormatrix: String,
  hdrPassthrough: Boolean,
  activePreset: String,
  customPreset: CustomHdrPreset?,
  onHdrPassthroughChange: (Boolean) -> Unit,
  onApplyPreset: (VideoPreset) -> Unit,
  onApplyCustomPreset: () -> Unit,
  onRequestSaveCustom: () -> Unit,
  onResetHdr: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isExpanded by remember { mutableStateOf(true) }
  val signalBadgeText = remember(videoPrimaries, videoTransfer, videoColormatrix) {
    formatVideoSignalBadge(
      primaries = videoPrimaries,
      transfer = videoTransfer,
      colormatrix = videoColormatrix,
    )
  }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Default.HdrOn, contentDescription = null)
        Text(stringResource(R.string.hdr_card_signal_presets))
      }
    },
    colors = panelCardsColors(),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = MaterialTheme.spacing.medium,
          end = MaterialTheme.spacing.medium,
          bottom = MaterialTheme.spacing.medium,
        ),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      VideoSignalBadge(
        text = signalBadgeText,
        isHdr = isHdrContent,
      )

      CalibrationSwitchRow(
        title = stringResource(R.string.hdr_passthrough_title),
        summary = stringResource(
          if (hdrPassthrough) {
            R.string.hdr_passthrough_on_summary
          } else {
            R.string.hdr_passthrough_off_summary
          },
        ),
        checked = hdrPassthrough,
        onCheckedChange = onHdrPassthroughChange,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.hdr_presets_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
          TextButton(onClick = onRequestSaveCustom) {
            Icon(
              Icons.Default.BookmarkAdd,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(MaterialTheme.spacing.extraSmall))
            Text(stringResource(R.string.hdr_preset_save_custom))
          }
          TextButton(onClick = onResetHdr) {
            Icon(
              Icons.Default.RestartAlt,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(MaterialTheme.spacing.extraSmall))
            Text(stringResource(R.string.hdr_reset_hdr))
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        VideoPreset.entries.forEach { preset ->
          val selected = activePreset == preset.name
          FilterChip(
            selected = selected,
            onClick = { onApplyPreset(preset) },
            label = { Text(preset.title) },
            leadingIcon = if (selected) {
              {
                Icon(
                  Icons.Default.Check,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            } else {
              null
            },
          )
        }
        if (customPreset != null) {
          val selected = activePreset == CUSTOM_PRESET_KEY
          FilterChip(
            selected = selected,
            onClick = onApplyCustomPreset,
            label = { Text(customPreset.name) },
            leadingIcon = {
              Icon(
                if (selected) Icons.Default.Check else Icons.Default.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun HdrToneMappingCard(
  hdrPassthrough: Boolean,
  targetPeak: Int,
  toneMapping: ToneMappingAlgorithm,
  toneMappingParam: Float,
  hdrContrastRecovery: Float,
  hdrComputePeak: Boolean,
  onTargetPeakChange: (Int) -> Unit,
  onToneMappingChange: (ToneMappingAlgorithm) -> Unit,
  onToneMappingParamChange: (Float) -> Unit,
  onHdrContrastRecoveryChange: (Float) -> Unit,
  onHdrComputePeakChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isExpanded by remember { mutableStateOf(true) }
  val haptic = LocalHapticFeedback.current

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null)
        Text(stringResource(R.string.hdr_card_tone_mapping))
      }
    },
    colors = panelCardsColors(),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = MaterialTheme.spacing.medium,
          end = MaterialTheme.spacing.medium,
          bottom = MaterialTheme.spacing.medium,
        ),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      if (hdrPassthrough) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.hdr_passthrough_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(
              horizontal = MaterialTheme.spacing.small,
              vertical = MaterialTheme.spacing.smaller,
            ),
          )
        }
      }

      // Target peak brightness slider + quick step chips
      Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
        SliderHeader(
          label = stringResource(R.string.hdr_target_peak_label),
          valueText = if (targetPeak <= 0) {
            stringResource(R.string.hdr_peak_auto)
          } else {
            stringResource(R.string.hdr_peak_nits, targetPeak)
          },
        )
        Slider(
          value = targetPeak.toFloat(),
          onValueChange = { raw ->
            val snapped = if (raw < PEAK_SNAP_TO_AUTO_THRESHOLD) {
              0
            } else {
              ((raw / PEAK_STEP_NITS).roundToInt() * PEAK_STEP_NITS.toInt())
                .coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
            }
            if (snapped != targetPeak) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onTargetPeakChange(snapped)
            }
          },
          valueRange = 0f..HDR_PEAK_MAX.toFloat(),
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
        ) {
          HDR_PEAK_PRESETS.forEach { presetNits ->
            FilterChip(
              selected = targetPeak == presetNits,
              onClick = { onTargetPeakChange(presetNits) },
              label = {
                Text(
                  text = if (presetNits == 0) {
                    stringResource(R.string.hdr_peak_auto)
                  } else {
                    presetNits.toString()
                  },
                )
              },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Tone-mapping algorithm selector
      Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
        Text(
          text = stringResource(R.string.hdr_tone_mapping_curve_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          ToneMappingAlgorithm.entries.forEach { algorithm ->
            val selected = toneMapping == algorithm
            FilterChip(
              selected = selected,
              onClick = { onToneMappingChange(algorithm) },
              label = { Text(algorithm.label) },
              leadingIcon = if (selected) {
                {
                  Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                  )
                }
              } else {
                null
              },
            )
          }
        }
        Text(
          text = toneMapping.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      CalibrationFloatSlider(
        label = stringResource(R.string.hdr_tone_mapping_param_label),
        value = toneMappingParam,
        valueText = if (toneMappingParam <= 0f) {
          stringResource(R.string.hdr_tone_mapping_param_default)
        } else {
          String.format(Locale.US, "%.2f", toneMappingParam)
        },
        valueRange = TONE_MAPPING_PARAM_MIN..TONE_MAPPING_PARAM_MAX,
        onValueChange = onToneMappingParamChange,
      )

      CalibrationFloatSlider(
        label = stringResource(R.string.hdr_contrast_recovery_label),
        value = hdrContrastRecovery,
        valueText = String.format(Locale.US, "%.2f", hdrContrastRecovery),
        valueRange = HDR_CONTRAST_RECOVERY_MIN..HDR_CONTRAST_RECOVERY_MAX,
        onValueChange = onHdrContrastRecoveryChange,
      )

      CalibrationSwitchRow(
        title = stringResource(R.string.hdr_compute_peak_title),
        summary = stringResource(R.string.hdr_compute_peak_summary),
        checked = hdrComputePeak,
        onCheckedChange = onHdrComputePeakChange,
      )
    }
  }
}

@Composable
private fun HdrEqualizerCard(
  filterValue: (VideoFilters) -> Int,
  deband: Debanding,
  isGpuNextEnabled: Boolean,
  onVideoFilterChange: (VideoFilters, Int) -> Unit,
  onDebandChange: (Debanding) -> Unit,
  onResetAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isExpanded by remember { mutableStateOf(true) }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Default.Tune, contentDescription = null)
        Text(stringResource(R.string.hdr_card_equalizer))
      }
    },
    colors = panelCardsColors(),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = MaterialTheme.spacing.medium,
          end = MaterialTheme.spacing.medium,
          bottom = MaterialTheme.spacing.medium,
        ),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    ) {
      EQUALIZER_FILTER_ORDER.forEach { filter ->
        val current = filterValue(filter)
        val labelRes = if (filter == VideoFilters.HUE) {
          R.string.hdr_filter_hue_warmth
        } else {
          filter.titleRes
        }
        CalibrationIntSlider(
          label = stringResource(labelRes),
          value = current,
          valueRange = -100..100,
          onValueChange = { onVideoFilterChange(filter, it) },
        )
      }

      if (!isGpuNextEnabled) {
        Text(
          text = stringResource(R.string.player_sheets_filters_warning),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = MaterialTheme.spacing.extraSmall),
        )
      }

      HorizontalDivider(
        modifier = Modifier.padding(vertical = MaterialTheme.spacing.smaller),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        Icon(
          Icons.Default.Gradient,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(R.string.hdr_deband_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        DEBAND_DISPLAY_ORDER.forEach { mode ->
          FilterChip(
            selected = deband == mode,
            onClick = { onDebandChange(mode) },
            label = { Text(stringResource(mode.titleRes)) },
            leadingIcon = {
              when (mode) {
                Debanding.None -> Icon(
                  Icons.Default.NotInterested,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )

                Debanding.GPU -> Icon(
                  painterResource(R.drawable.expansion_card),
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )

                Debanding.CPU -> Icon(
                  Icons.Default.Memory,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            },
          )
        }
      }

      Spacer(Modifier.size(MaterialTheme.spacing.extraSmall))

      FilledTonalButton(
        onClick = onResetAll,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          painterResource(R.drawable.reset_iso_24px),
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(MaterialTheme.spacing.smaller))
        Text(stringResource(R.string.hdr_reset_all))
      }
    }
  }
}

@Composable
private fun VideoSignalBadge(text: String, isHdr: Boolean, modifier: Modifier = Modifier) {
  val containerColor = if (isHdr) {
    MaterialTheme.colorScheme.primaryContainer
  } else {
    MaterialTheme.colorScheme.surfaceVariant
  }
  val contentColor = if (isHdr) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  val dotColor = if (isHdr) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outline
  }

  Surface(
    color = containerColor,
    contentColor = contentColor,
    shape = CircleShape,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(
        horizontal = MaterialTheme.spacing.small,
        vertical = 6.dp,
      ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dotColor),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CalibrationSwitchRow(
  title: String,
  summary: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
      )
      Text(
        text = summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
    )
  }
}

@Composable
private fun SliderHeader(label: String, valueText: String, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
    )
    Text(
      text = valueText,
      style = MaterialTheme.typography.labelLarge.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.SemiBold,
      ),
      color = MaterialTheme.colorScheme.primary,
    )
  }
}

@Composable
private fun CalibrationFloatSlider(
  label: String,
  value: Float,
  valueText: String,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  Column(modifier = modifier.fillMaxWidth()) {
    SliderHeader(label = label, valueText = valueText)
    Slider(
      value = value.coerceIn(valueRange),
      onValueChange = { raw ->
        val rounded = ((raw * FLOAT_SLIDER_PRECISION).roundToInt() / FLOAT_SLIDER_PRECISION)
          .coerceIn(valueRange)
        if (rounded != value) {
          if (rounded == 0f || rounded == valueRange.endInclusive) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          onValueChange(rounded)
        }
      },
      valueRange = valueRange,
    )
  }
}

@Composable
private fun CalibrationIntSlider(
  label: String,
  value: Int,
  valueRange: IntRange,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val displayText = if (value > 0) "+$value" else value.toString()
  Column(modifier = modifier.fillMaxWidth()) {
    SliderHeader(label = label, valueText = displayText)
    Slider(
      value = value.coerceIn(valueRange).toFloat(),
      onValueChange = { raw ->
        val rounded = raw.roundToInt().coerceIn(valueRange)
        if (rounded != value) {
          if (rounded == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          onValueChange(rounded)
        }
      },
      valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
    )
  }
}

@Composable
private fun SaveCustomPresetDialog(
  initialName: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.hdr_preset_custom_dialog_title)) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.hdr_preset_custom_dialog_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(onClick = { onSave(name) }) {
        Text(stringResource(R.string.hdr_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.generic_cancel))
      }
    },
  )
}
