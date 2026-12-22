package live.mehiz.mpvkt.ui.player.controls.components.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import live.mehiz.mpvkt.R
import live.mehiz.mpvkt.presentation.components.ExpandableCard
import live.mehiz.mpvkt.presentation.components.SliderValueHeader
import live.mehiz.mpvkt.ui.player.CUSTOM_PRESET_KEY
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
import live.mehiz.mpvkt.ui.player.formatVideoSignalBadge
import live.mehiz.mpvkt.ui.player.manager.VideoSettings
import live.mehiz.mpvkt.ui.theme.FogAlpha
import live.mehiz.mpvkt.ui.theme.FogColors
import live.mehiz.mpvkt.ui.theme.FogDimensions
import live.mehiz.mpvkt.ui.theme.FogShapes
import live.mehiz.mpvkt.ui.theme.FogSpacing
import live.mehiz.mpvkt.ui.theme.tabularNums
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PEAK_STEP_NITS = 50f
private const val PEAK_SNAP_TO_AUTO_THRESHOLD = 75f
private const val FLOAT_SLIDER_PRECISION = 100f
private const val PEAK_TYP_NITS = 600
private const val PEAK_HBM_NITS = 1200
private const val PEAK_MAX_PANEL_NITS = 1500

private val PEAK_QUICK_CHIPS: List<Int> = HDR_PEAK_PRESETS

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
 * Compact IINA-style recomposition-isolated HDR Calibration panel designed for a 36% width
 * landscape side sheet and a 38% height portrait bottom sheet.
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
private fun hdrCardColors() = CardDefaults.cardColors(
  containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = FogAlpha.PanelTranslucentAlpha),
)

@Composable
private fun CompactCardHeader(
  icon: @Composable () -> Unit,
  title: String,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    icon()
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun <T> TwoColumnChipGrid(
  items: List<T>,
  modifier: Modifier = Modifier,
  itemContent: @Composable (item: T, chipModifier: Modifier) -> Unit,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
  ) {
    items.chunked(2).forEach { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        itemContent(pair[0], Modifier.weight(1f))
        if (pair.size == 2) {
          itemContent(pair[1], Modifier.weight(1f))
        } else {
          Spacer(Modifier.weight(1f))
        }
      }
    }
  }
}

private data class PresetChipOption(
  val key: String,
  val label: String,
  val preset: VideoPreset?,
)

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
  var isExpanded by rememberSaveable { mutableStateOf(true) }

  val signalBadgeText = remember(videoPrimaries, videoTransfer, videoColormatrix) {
    formatVideoSignalBadge(
      primaries = videoPrimaries,
      transfer = videoTransfer,
      colormatrix = videoColormatrix,
    )
  }

  val presetOptions = remember(customPreset) {
    buildList {
      VideoPreset.entries.forEach { preset ->
        add(PresetChipOption(key = preset.name, label = preset.title, preset = preset))
      }
      customPreset?.let { custom ->
        add(PresetChipOption(key = CUSTOM_PRESET_KEY, label = custom.name, preset = null))
      }
    }
  }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      CompactCardHeader(
        icon = { Icon(Icons.Default.HdrOn, contentDescription = null, modifier = Modifier.size(FogDimensions.IconMedium)) },
        title = stringResource(R.string.hdr_card_signal_presets),
      )
    },
    colors = hdrCardColors(),
    shape = FogShapes.PanelCard,
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = FogSpacing.Medium,
          end = FogSpacing.Medium,
          bottom = FogSpacing.Medium,
        ),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        VideoSignalBadge(text = signalBadgeText, isHdr = isHdrContent)
        TextButton(
          onClick = videoSettings::resetHdrCalibration,
          contentPadding = PaddingValues(horizontal = FogSpacing.Small),
          modifier = Modifier.height(FogDimensions.CompactSliderHeight),
        ) {
          Icon(
            Icons.Default.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(FogDimensions.IconSmall),
          )
          Spacer(Modifier.size(FogSpacing.XSmall))
          Text(
            text = stringResource(R.string.hdr_reset_hdr),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
          )
        }
      }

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

      if (!isHdrContent) {
        Text(
          text = stringResource(R.string.hdr_sdr_content_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.hdr_presets_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = onRequestSaveCustom,
          contentPadding = PaddingValues(horizontal = FogSpacing.Small),
          modifier = Modifier.height(FogDimensions.CompactSliderHeight),
        ) {
          Icon(
            Icons.Default.BookmarkAdd,
            contentDescription = null,
            modifier = Modifier.size(FogDimensions.IconSmall),
          )
          Spacer(Modifier.size(FogSpacing.XSmall))
          Text(
            text = stringResource(R.string.hdr_preset_save_custom),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
          )
        }
      }

      TwoColumnChipGrid(items = presetOptions) { option, chipModifier ->
        val selected = activePreset == option.key
        FilterChip(
          selected = selected,
          onClick = {
            if (option.preset != null) {
              videoSettings.applyPreset(option.preset)
            } else {
              videoSettings.applyCustomPreset()
            }
          },
          label = {
            Text(
              text = option.label,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = when {
            selected -> {
              {
                Icon(
                  Icons.Default.Check,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            }

            option.preset == null -> {
              {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            }

            else -> null
          },
          shape = if (selected) FogShapes.ChipSelected else FogShapes.Chip,
          modifier = chipModifier.height(FogDimensions.CompactSliderHeight),
        )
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
  var isExpanded by rememberSaveable { mutableStateOf(true) }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      CompactCardHeader(
        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(FogDimensions.IconMedium)) },
        title = stringResource(R.string.hdr_card_tone_mapping),
      )
    },
    colors = hdrCardColors(),
    shape = FogShapes.PanelCard,
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = FogSpacing.Medium,
          end = FogSpacing.Medium,
          bottom = FogSpacing.Medium,
        ),
      verticalArrangement = Arrangement.spacedBy(FogSpacing.Small),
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
              horizontal = FogSpacing.Small,
              vertical = FogSpacing.XSmall,
            ),
          )
        }
      }

      // Isolated peak luminance slider (recomposes only itself while dragging)
      TargetPeakSliderSection(videoSettings = videoSettings)

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider))

      // 2-column Tone-mapping algorithm grid
      Column(verticalArrangement = Arrangement.spacedBy(FogSpacing.XSmall)) {
        Text(
          text = stringResource(R.string.hdr_tone_mapping_curve_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TwoColumnChipGrid(items = ToneMappingAlgorithm.entries) { algorithm, chipModifier ->
          val selected = toneMapping == algorithm
          FilterChip(
            selected = selected,
            onClick = { videoSettings.setToneMapping(algorithm) },
            label = {
              Text(
                text = algorithm.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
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
            shape = if (selected) FogShapes.ChipSelected else FogShapes.Chip,
            modifier = chipModifier.height(FogDimensions.CompactSliderHeight),
          )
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
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogDimensions.CompactSliderHeight),
      contentAlignment = Alignment.Center,
    ) {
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
    }

    val autoLabel = stringResource(R.string.hdr_peak_auto)
    TwoColumnChipGrid(items = PEAK_QUICK_CHIPS) { presetNits, chipModifier ->
      val selected = displayedPeak == presetNits
      val isPeak = presetNits == PEAK_MAX_PANEL_NITS
      val isHbm = presetNits == PEAK_HBM_NITS
      val isTyp = presetNits == PEAK_TYP_NITS
      val labelText = when (presetNits) {
        0 -> autoLabel
        PEAK_TYP_NITS -> stringResource(R.string.hdr_peak_nits_typ, presetNits)
        PEAK_HBM_NITS -> stringResource(R.string.hdr_peak_nits_hbm, presetNits)
        PEAK_MAX_PANEL_NITS -> stringResource(R.string.hdr_peak_nits_peak, presetNits)
        else -> stringResource(R.string.hdr_peak_nits, presetNits)
      }
      val border = when {
        selected -> null
        isPeak -> FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = false,
          borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f),
        )
        isHbm -> FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = false,
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.60f),
        )
        else -> FilterChipDefaults.filterChipBorder(enabled = true, selected = false)
      }
      FilterChip(
        selected = selected,
        onClick = { videoSettings.setTargetPeak(presetNits, persist = true) },
        label = {
          Text(
            text = labelText,
            style = MaterialTheme.typography.labelMedium.tabularNums().copy(
              fontWeight = if (isPeak || isHbm || isTyp || selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        border = border,
        shape = if (selected) FogShapes.ChipSelected else FogShapes.Chip,
        modifier = chipModifier.height(FogDimensions.CompactSliderHeight),
      )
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
    defaultValue = TONE_MAPPING_PARAM_MIN,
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
    defaultValue = 0.0f,
  )
}

@Composable
private fun IsolatedHdrEqualizerCard(
  videoSettings: VideoSettings,
  modifier: Modifier = Modifier,
) {
  val deband by videoSettings.debanding.collectAsState()
  val isGpuNextEnabled by videoSettings.isGpuNext.collectAsState()
  var isExpanded by rememberSaveable { mutableStateOf(true) }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      CompactCardHeader(
        icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(FogDimensions.IconMedium)) },
        title = stringResource(R.string.hdr_card_equalizer),
      )
    },
    colors = hdrCardColors(),
    shape = FogShapes.PanelCard,
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = FogSpacing.Medium,
          end = FogSpacing.Medium,
          bottom = FogSpacing.Medium,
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
        modifier = Modifier.padding(vertical = FogSpacing.XSmall),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FogAlpha.Divider),
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
      ) {
        Icon(
          Icons.Default.Gradient,
          contentDescription = null,
          modifier = Modifier.size(FogDimensions.IconSmall),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(R.string.hdr_deband_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      TwoColumnChipGrid(items = DEBAND_DISPLAY_ORDER) { mode, chipModifier ->
        val selected = deband == mode
        FilterChip(
          selected = selected,
          onClick = { videoSettings.setDebanding(mode) },
          label = {
            Text(
              text = stringResource(mode.titleRes),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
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
          shape = if (selected) FogShapes.ChipSelected else FogShapes.Chip,
          modifier = chipModifier.height(FogDimensions.CompactSliderHeight),
        )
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
  val isDefault = displayed == 0

  Column(modifier = Modifier.fillMaxWidth()) {
    IsolatedSliderHeader(
      label = stringResource(labelRes),
      valueText = displayText,
      isDefault = isDefault,
      onReset = {
        isDragging = false
        localFloat = 0f
        lastSent = 0f
        videoSettings.setFilter(filter, 0, persist = true)
      },
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogDimensions.CompactSliderHeight),
      contentAlignment = Alignment.Center,
    ) {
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
}

@Composable
private fun IsolatedCalibrationFloatSlider(
  label: String,
  upstreamValue: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  valueFormatter: (Float) -> String,
  onDragValue: (Float) -> Unit,
  onCommitValue: (Float) -> Unit,
  defaultValue: Float,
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

  val isDefault = abs(localValue - defaultValue) < 0.005f

  Column(modifier = modifier.fillMaxWidth()) {
    IsolatedSliderHeader(
      label = label,
      valueText = valueFormatter(localValue),
      isDefault = isDefault,
      onReset = {
        isDragging = false
        localValue = defaultValue
        lastSent = defaultValue
        onCommitValue(defaultValue)
      },
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(FogDimensions.CompactSliderHeight),
      contentAlignment = Alignment.Center,
    ) {
      Slider(
        value = localValue,
        onValueChange = { raw ->
          isDragging = true
          val rounded = ((raw * FLOAT_SLIDER_PRECISION).roundToInt() / FLOAT_SLIDER_PRECISION)
            .coerceIn(valueRange)
          localValue = rounded
          if (rounded != lastSent) {
            lastSent = rounded
            if (rounded == defaultValue || rounded == valueRange.endInclusive) {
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
}

@Composable
private fun IsolatedSliderHeader(
  label: String,
  valueText: String,
  isDefault: Boolean,
  onReset: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(FogDimensions.MinTouchTarget),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.XSmall),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = valueText,
      style = MaterialTheme.typography.labelLarge.tabularNums().copy(fontWeight = FontWeight.SemiBold),
      color = if (isDefault) {
        MaterialTheme.colorScheme.onSurfaceVariant
      } else {
        MaterialTheme.colorScheme.primary
      },
      textAlign = TextAlign.End,
      maxLines = 1,
      modifier = Modifier.widthIn(min = FogDimensions.SliderValueMinWidth),
    )
    Box(
      modifier = Modifier.size(FogDimensions.MinTouchTarget),
      contentAlignment = Alignment.Center,
    ) {
      if (!isDefault) {
        IconButton(
          onClick = onReset,
          modifier = Modifier.size(FogDimensions.MinTouchTarget),
        ) {
          Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = stringResource(R.string.generic_reset),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(FogDimensions.IconSmall),
          )
        }
      }
    }
  }
}

@Composable
private fun VideoSignalBadge(text: String, isHdr: Boolean, modifier: Modifier = Modifier) {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  val containerColor: Color
  val contentColor: Color
  val dotColor: Color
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
      modifier = Modifier.padding(horizontal = FogSpacing.Small, vertical = FogSpacing.XSmall),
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
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
    horizontalArrangement = Arrangement.spacedBy(FogSpacing.Small),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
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
