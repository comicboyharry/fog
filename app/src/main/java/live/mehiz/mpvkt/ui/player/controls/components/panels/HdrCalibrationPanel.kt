package live.mehiz.mpvkt.ui.player.controls.components.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.ExpandableCard
import live.mehiz.mpvkt.presentation.components.SliderValueHeader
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
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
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

/**
 * Recomposition-isolated HDR Calibration panel.
 *
 * Every slider subscribes solely to its own [kotlinx.coroutines.flow.StateFlow] inside a leaf
 * composable and maintains local drag state (`mutableFloatStateOf`) so dragging any slider never
 * recomposes sibling sliders, parent cards, or the video surface, and never touches `libmpv` JNI
 * on the Main thread.
 */
@Composable
fun HdrCalibrationPanel(
  videoSettings: VideoSettings,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSaveCustomDialog by remember { mutableStateOf(false) }

  if (showSaveCustomDialog) {
    val customPreset by videoSettings.customHdrPreset.collectAsState()
    val fallbackCustomName = stringResource(R.string.hdr_preset_custom_default_name)
    val defaultName = customPreset?.name?.takeIf { it.isNotBlank() } ?: fallbackCustomName
    SaveCustomPresetDialog(
      initialName = defaultName,
      onDismiss = { showSaveCustomDialog = false },
      onSave = { name ->
        videoSettings.saveCustomPreset(name)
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
      0 -> IsolatedHdrSignalPresetsCard(
        videoSettings = videoSettings,
        onRequestSaveCustom = { showSaveCustomDialog = true },
        modifier = cardModifier,
      )

      1 -> IsolatedHdrToneMappingCard(
        videoSettings = videoSettings,
        modifier = cardModifier,
      )

      2 -> IsolatedHdrEqualizerCard(
        videoSettings = videoSettings,
        modifier = cardModifier,
      )

      else -> Unit
    }
  }
}

@Composable
private fun IsolatedHdrSignalPresetsCard(
  videoSettings: VideoSettings,
  onRequestSaveCustom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isHdrContent by videoSettings.isHdrContent.collectAsState()
  val videoPrimaries by videoSettings.videoPrimaries.collectAsState()
  val videoTransfer by videoSettings.videoTransfer.collectAsState()
  val videoColormatrix by videoSettings.videoColormatrix.collectAsState()
  val hdrPassthrough by videoSettings.hdrPassthrough.collectAsState()
  val activePreset by videoSettings.activePreset.collectAsState()
  val customPreset by videoSettings.customHdrPreset.collectAsState()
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
    shape = FogShapes.PanelCard,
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
      VideoSignalBadge(text = signalBadgeText, isHdr = isHdrContent)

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
        onCheckedChange = videoSettings::setHdrPassthrough,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
        ) {
          TextButton(
            onClick = onRequestSaveCustom,
            modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
          ) {
            Icon(
              Icons.Default.BookmarkAdd,
              contentDescription = null,
              modifier = Modifier.size(FogDimensions.IconMedium),
            )
            Spacer(Modifier.size(FogSpacing.XSmall))
            Text(stringResource(R.string.hdr_preset_save_custom))
          }
          TextButton(
            onClick = videoSettings::resetHdrCalibration,
            modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
          ) {
            Icon(
              Icons.Default.RestartAlt,
              contentDescription = null,
              modifier = Modifier.size(FogDimensions.IconMedium),
            )
            Spacer(Modifier.size(FogSpacing.XSmall))
            Text(stringResource(R.string.hdr_reset_hdr))
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        VideoPreset.entries.forEach { preset ->
          val selected = activePreset == preset.name
          FilterChip(
            selected = selected,
            onClick = { videoSettings.applyPreset(preset) },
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
        val custom = customPreset
        if (custom != null) {
          val selected = activePreset == CUSTOM_PRESET_KEY
          FilterChip(
            selected = selected,
            onClick = videoSettings::applyCustomPreset,
            label = { Text(custom.name) },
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
private fun IsolatedHdrToneMappingCard(
  videoSettings: VideoSettings,
  modifier: Modifier = Modifier,
) {
  val hdrPassthrough by videoSettings.hdrPassthrough.collectAsState()
  val toneMapping by videoSettings.toneMapping.collectAsState()
  val hdrComputePeak by videoSettings.hdrComputePeak.collectAsState()
  var isExpanded by remember { mutableStateOf(true) }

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
    shape = FogShapes.PanelCard,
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
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
          shape = FogShapes.Chip,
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

      // Isolated peak luminance slider (recomposes only itself while dragging)
      TargetPeakSliderSection(videoSettings = videoSettings)

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

      // Tone-mapping algorithm selector
      Column(verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall)) {
        Text(
          text = stringResource(R.string.hdr_tone_mapping_curve_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
        ) {
          ToneMappingAlgorithm.entries.forEach { algorithm ->
            val selected = toneMapping == algorithm
            FilterChip(
              selected = selected,
              onClick = { videoSettings.setToneMapping(algorithm) },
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

      ToneMappingParamSlider(videoSettings = videoSettings)
      HdrContrastRecoverySlider(videoSettings = videoSettings)

      CalibrationSwitchRow(
        title = stringResource(R.string.hdr_compute_peak_title),
        summary = stringResource(R.string.hdr_compute_peak_summary),
        checked = hdrComputePeak,
        onCheckedChange = videoSettings::setHdrComputePeak,
      )
    }
  }
}

@Composable
private fun TargetPeakSliderSection(videoSettings: VideoSettings) {
  val upstreamPeak by videoSettings.targetPeak.collectAsState()
  val haptic = LocalHapticFeedback.current
  var isDragging by remember { mutableStateOf(false) }
  var localPeakFloat by remember { mutableFloatStateOf(upstreamPeak.toFloat()) }
  var lastSentPeak by remember { mutableFloatStateOf(upstreamPeak.toFloat()) }

  LaunchedEffect(upstreamPeak, isDragging) {
    if (!isDragging) {
      localPeakFloat = upstreamPeak.toFloat()
      lastSentPeak = upstreamPeak.toFloat()
    }
  }

  val displayedPeak = if (isDragging) {
    snapTargetPeak(localPeakFloat)
  } else {
    upstreamPeak
  }

  Column(verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall)) {
    SliderValueHeader(
      label = stringResource(R.string.hdr_target_peak_label),
      valueText = if (displayedPeak <= 0) {
        stringResource(R.string.hdr_peak_auto)
      } else {
        stringResource(R.string.hdr_peak_nits, displayedPeak)
      },
    )
    Slider(
      value = localPeakFloat.coerceIn(0f, HDR_PEAK_MAX.toFloat()),
      onValueChange = { raw ->
        isDragging = true
        localPeakFloat = raw.coerceIn(0f, HDR_PEAK_MAX.toFloat())
        val snapped = snapTargetPeak(localPeakFloat)
        if (snapped != lastSentPeak.roundToInt()) {
          lastSentPeak = snapped.toFloat()
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          videoSettings.setTargetPeak(snapped, persist = false)
        }
      },
      onValueChangeFinished = {
        isDragging = false
        val finalPeak = snapTargetPeak(localPeakFloat)
        localPeakFloat = finalPeak.toFloat()
        lastSentPeak = finalPeak.toFloat()
        videoSettings.setTargetPeak(finalPeak, persist = true)
      },
      valueRange = 0f..HDR_PEAK_MAX.toFloat(),
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      HDR_PEAK_PRESETS.forEach { presetNits ->
        FilterChip(
          selected = displayedPeak == presetNits,
          onClick = { videoSettings.setTargetPeak(presetNits, persist = true) },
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
}

@Composable
private fun ToneMappingParamSlider(videoSettings: VideoSettings) {
  val upstream by videoSettings.toneMappingParam.collectAsState()
  val defaultLabel = stringResource(R.string.hdr_tone_mapping_param_default)
  IsolatedCalibrationFloatSlider(
    label = stringResource(R.string.hdr_tone_mapping_param_label),
    upstreamValue = upstream,
    valueRange = TONE_MAPPING_PARAM_MIN..TONE_MAPPING_PARAM_MAX,
    valueFormatter = { v -> if (v <= 0f) defaultLabel else String.format(Locale.US, "%.2f", v) },
    onDragValue = { videoSettings.setToneMappingParam(it, persist = false) },
    onCommitValue = { videoSettings.setToneMappingParam(it, persist = true) },
  )
}

@Composable
private fun HdrContrastRecoverySlider(videoSettings: VideoSettings) {
  val upstream by videoSettings.hdrContrastRecovery.collectAsState()
  IsolatedCalibrationFloatSlider(
    label = stringResource(R.string.hdr_contrast_recovery_label),
    upstreamValue = upstream,
    valueRange = HDR_CONTRAST_RECOVERY_MIN..HDR_CONTRAST_RECOVERY_MAX,
    valueFormatter = { v -> String.format(Locale.US, "%.2f", v) },
    onDragValue = { videoSettings.setHdrContrastRecovery(it, persist = false) },
    onCommitValue = { videoSettings.setHdrContrastRecovery(it, persist = true) },
  )
}

@Composable
private fun IsolatedHdrEqualizerCard(
  videoSettings: VideoSettings,
  modifier: Modifier = Modifier,
) {
  val deband by videoSettings.debanding.collectAsState()
  val isGpuNextEnabled by videoSettings.isGpuNext.collectAsState()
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
    shape = FogShapes.PanelCard,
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
      verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
    ) {
      // Each equalizer slider collects only its own StateFlow so dragging one never recomposes siblings.
      EQUALIZER_FILTER_ORDER.forEach { filter ->
        IsolatedEqualizerFilterSlider(
          videoSettings = videoSettings,
          filter = filter,
        )
      }

      if (!isGpuNextEnabled) {
        Text(
          text = stringResource(R.string.player_sheets_filters_warning),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = FogSpacing.XSmall),
        )
      }

      HorizontalDivider(
        modifier = Modifier.padding(vertical = FogSpacing.Small),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider),
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        Icon(
          Icons.Default.Gradient,
          contentDescription = null,
          modifier = Modifier.size(FogDimensions.IconMedium),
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        DEBAND_DISPLAY_ORDER.forEach { mode ->
          FilterChip(
            selected = deband == mode,
            onClick = { videoSettings.setDebanding(mode) },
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

      Spacer(Modifier.size(FogSpacing.XSmall))

      FilledTonalButton(
        onClick = videoSettings::resetAllVideoCalibration,
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
      ) {
        Icon(
          painterResource(R.drawable.reset_iso_24px),
          contentDescription = null,
          modifier = Modifier.size(FogDimensions.IconMedium),
        )
        Spacer(Modifier.size(FogSpacing.Small))
        Text(stringResource(R.string.hdr_reset_all))
      }
    }
  }
}

@Composable
private fun IsolatedEqualizerFilterSlider(
  videoSettings: VideoSettings,
  filter: VideoFilters,
) {
  val upstream by videoSettings.filters.getValue(filter).collectAsState()
  val labelRes = if (filter == VideoFilters.HUE) R.string.hdr_filter_hue_warmth else filter.titleRes
  val haptic = LocalHapticFeedback.current
  var isDragging by remember { mutableStateOf(false) }
  var localFloat by remember { mutableFloatStateOf(upstream.coerceIn(-100, 100).toFloat()) }
  var lastSent by remember { mutableFloatStateOf(upstream.coerceIn(-100, 100).toFloat()) }

  LaunchedEffect(upstream, isDragging) {
    if (!isDragging) {
      localFloat = upstream.coerceIn(-100, 100).toFloat()
      lastSent = localFloat
    }
  }

  val displayed = localFloat.roundToInt().coerceIn(-100, 100)
  val displayText = if (displayed > 0) "+$displayed" else displayed.toString()

  Column(modifier = Modifier.fillMaxWidth()) {
    SliderValueHeader(label = stringResource(labelRes), valueText = displayText)
    Slider(
      value = localFloat,
      onValueChange = { raw ->
        isDragging = true
        localFloat = raw.coerceIn(-100f, 100f)
        val rounded = localFloat.roundToInt().coerceIn(-100, 100)
        if (rounded != lastSent.roundToInt()) {
          lastSent = rounded.toFloat()
          if (rounded == 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          videoSettings.setFilter(filter, rounded, persist = false)
        }
      },
      onValueChangeFinished = {
        isDragging = false
        val finalVal = localFloat.roundToInt().coerceIn(-100, 100)
        localFloat = finalVal.toFloat()
        lastSent = finalVal.toFloat()
        videoSettings.setFilter(filter, finalVal, persist = true)
      },
      valueRange = -100f..100f,
    )
  }
}

@Composable
private fun IsolatedCalibrationFloatSlider(
  label: String,
  upstreamValue: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  valueFormatter: (Float) -> String,
  onDragValue: (Float) -> Unit,
  onCommitValue: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var isDragging by remember { mutableStateOf(false) }
  var localValue by remember { mutableFloatStateOf(upstreamValue.coerceIn(valueRange)) }
  var lastSent by remember { mutableFloatStateOf(upstreamValue.coerceIn(valueRange)) }

  LaunchedEffect(upstreamValue, isDragging) {
    if (!isDragging) {
      localValue = upstreamValue.coerceIn(valueRange)
      lastSent = localValue
    }
  }

  Column(modifier = modifier.fillMaxWidth()) {
    SliderValueHeader(label = label, valueText = valueFormatter(localValue))
    Slider(
      value = localValue,
      onValueChange = { raw ->
        isDragging = true
        val rounded = ((raw * FLOAT_SLIDER_PRECISION).roundToInt() / FLOAT_SLIDER_PRECISION)
          .coerceIn(valueRange)
        localValue = rounded
        if (rounded != lastSent) {
          lastSent = rounded
          if (rounded == 0f || rounded == valueRange.endInclusive) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          onDragValue(rounded)
        }
      },
      onValueChangeFinished = {
        isDragging = false
        onCommitValue(localValue)
      },
      valueRange = valueRange,
    )
  }
}

@Composable
private fun VideoSignalBadge(text: String, isHdr: Boolean, modifier: Modifier = Modifier) {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val containerColor: androidx.compose.ui.graphics.Color
  val contentColor: androidx.compose.ui.graphics.Color
  val dotColor: androidx.compose.ui.graphics.Color
  val border: BorderStroke?

  if (isHdr) {
    if (isDark) {
      containerColor = FogColors.HdrDarkContainer
      contentColor = FogColors.HdrDarkContent
      dotColor = FogColors.HdrDarkContent
      border = BorderStroke(FogDimensions.HairlineBorder, FogColors.HdrDarkBorder)
    } else {
      containerColor = FogColors.HdrLightContainer
      contentColor = FogColors.HdrLightContent
      dotColor = FogColors.HdrLightContent
      border = BorderStroke(FogDimensions.HairlineBorder, FogColors.HdrLightBorder)
    }
  } else {
    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    dotColor = MaterialTheme.colorScheme.outline
    border = null
  }

  Surface(
    color = containerColor,
    contentColor = contentColor,
    shape = FogShapes.Badge,
    border = border,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = FogSpacing.Medium, vertical = FogSpacing.XSmall),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
    ) {
      Box(
        modifier = Modifier
          .size(FogSpacing.Small)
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
    modifier = modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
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
private fun SaveCustomPresetDialog(
  initialName: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = FogShapes.Dialog,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
      TextButton(
        onClick = { onSave(name) },
        modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
      ) {
        Text(stringResource(R.string.hdr_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.defaultMinSize(minHeight = FogDimensions.MinTouchTarget),
      ) {
        Text(stringResource(R.string.generic_cancel))
      }
    },
  )
}

private fun snapTargetPeak(raw: Float): Int = if (raw < PEAK_SNAP_TO_AUTO_THRESHOLD) {
  0
} else {
  ((raw / PEAK_STEP_NITS).roundToInt() * PEAK_STEP_NITS.toInt())
    .coerceIn(HDR_PEAK_MIN, HDR_PEAK_MAX)
}
