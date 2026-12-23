package live.mehiz.mpvkt.ui.player.controls

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.vivvvek.seeker.Segment
import kotlinx.collections.immutable.ImmutableList
import live.mehiz.mpvkt.database.entities.CustomButtonEntity
import live.mehiz.mpvkt.preferences.AudioChannels
import live.mehiz.mpvkt.ui.player.Decoder
import live.mehiz.mpvkt.ui.player.Panels
import live.mehiz.mpvkt.ui.player.Sheets
import live.mehiz.mpvkt.ui.player.TrackNode
import live.mehiz.mpvkt.ui.player.controls.components.sheets.AudioTracksSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.ChaptersSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.DecodersSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.MoreSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.PlaybackSpeedSheet
import live.mehiz.mpvkt.ui.player.controls.components.sheets.SubtitlesSheet

@Composable
fun PlayerSheets(
  sheetShown: Sheets,

  // subtitles sheet
  subtitles: ImmutableList<TrackNode>,
  onAddSubtitle: (Uri) -> Unit,
  onSelectSubtitle: (Int) -> Unit,
  // audio sheet
  audioTracks: ImmutableList<TrackNode>,
  onAddAudio: (Uri) -> Unit,
  onSelectAudio: (TrackNode) -> Unit,
  // chapters sheet
  chapter: Segment?,
  chapters: ImmutableList<Segment>,
  onSeekToChapter: (Int) -> Unit,
  // Decoders sheet
  decoder: Decoder,
  onUpdateDecoder: (Decoder) -> Unit,
  // Speed sheet
  speed: Float,
  pitchCorrection: Boolean,
  speedPresets: ImmutableList<Float>,
  onSpeedChange: (Float) -> Unit,
  onPitchCorrectionChange: (Boolean) -> Unit,
  onAddSpeedPreset: (Float) -> Unit,
  onRemoveSpeedPreset: (Float) -> Unit,
  onResetSpeedPresets: () -> Unit,
  onMakeDefaultSpeed: (Float) -> Unit,
  onResetDefaultSpeed: () -> Unit,
  // More sheet
  backgroundPlayback: Boolean,
  statisticsPage: Int,
  audioChannels: AudioChannels,
  sleepTimerTimeRemaining: Int,
  onStartSleepTimer: (Int) -> Unit,
  onBackgroundPlaybackChange: (Boolean) -> Unit,
  onStatisticsPageChange: (Int) -> Unit,
  onAudioChannelsChange: (AudioChannels) -> Unit,
  onCustomButtonClick: (CustomButtonEntity) -> Unit,
  onCustomButtonLongClick: (CustomButtonEntity) -> Unit,
  buttons: ImmutableList<CustomButtonEntity>,

  onOpenPanel: (Panels) -> Unit,
  onDismissRequest: () -> Unit,
  primarySubId: Int? = null,
  secondarySubId: Int? = null,
  onSelectPrimarySubtitle: ((Int?) -> Unit)? = null,
  onSelectSecondarySubtitle: ((Int?) -> Unit)? = null,
  onClearSubtitles: (() -> Unit)? = null,
  onFrameBackStep: (() -> Unit)? = null,
  onFrameStep: (() -> Unit)? = null,
  abLoopLabel: String? = null,
  onCycleAbLoop: (() -> Unit)? = null,
  onClearAbLoop: (() -> Unit)? = null,
  sleepTimerEndOfVideo: Boolean = false,
  onStartSleepTimerEndOfVideo: (() -> Unit)? = null,
  onOpenHdrCalibration: (() -> Unit)? = null,
  onOpenMediaInfo: (() -> Unit)? = null,
  onEnterPip: (() -> Unit)? = null,
  isHdrActive: Boolean = false,
) {
  when (sheetShown) {
    Sheets.None -> {}

    Sheets.SubtitleTracks -> {
      val subtitlesPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
      ) {
        if (it == null) return@rememberLauncherForActivityResult
        onAddSubtitle(it)
      }
      SubtitlesSheet(
        tracks = subtitles,
        onSelect = onSelectSubtitle,
        onAddSubtitle = { subtitlesPicker.launch(arrayOf("*/*")) },
        onOpenSubtitleSettings = { onOpenPanel(Panels.SubtitleSettings) },
        onOpenSubtitleDelay = { onOpenPanel(Panels.SubtitleDelay) },
        onDismissRequest = onDismissRequest,
        primarySubId = primarySubId,
        secondarySubId = secondarySubId,
        onSelectPrimary = onSelectPrimarySubtitle,
        onSelectSecondary = onSelectSecondarySubtitle,
        onClearSubtitles = onClearSubtitles,
      )
    }

    Sheets.AudioTracks -> {
      val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
      ) {
        if (it == null) return@rememberLauncherForActivityResult
        onAddAudio(it)
      }
      AudioTracksSheet(
        tracks = audioTracks,
        onSelect = onSelectAudio,
        onAddAudioTrack = { audioPicker.launch(arrayOf("*/*")) },
        onOpenDelayPanel = { onOpenPanel(Panels.AudioDelay) },
        onDismissRequest,
      )
    }

    Sheets.Chapters -> {
      val activeChapter = chapter ?: chapters.firstOrNull()
      if (activeChapter == null) {
        LaunchedEffect(Unit) { onDismissRequest() }
      } else {
        ChaptersSheet(
          chapters,
          currentChapter = activeChapter,
          onClick = { onSeekToChapter(chapters.indexOf(it)) },
          onDismissRequest,
        )
      }
    }

    Sheets.Decoders -> {
      DecodersSheet(
        selectedDecoder = decoder,
        onSelect = onUpdateDecoder,
        onDismissRequest,
      )
    }

    Sheets.More -> {
      MoreSheet(
        backgroundPlayback = backgroundPlayback,
        statisticsPage = statisticsPage,
        audioChannels = audioChannels,
        remainingTime = sleepTimerTimeRemaining,
        onStartTimer = onStartSleepTimer,
        onBackgroundPlaybackChange = onBackgroundPlaybackChange,
        onStatisticsPageChange = onStatisticsPageChange,
        onCustomButtonClick = onCustomButtonClick,
        onCustomButtonLongClick = onCustomButtonLongClick,
        onAudioChannelsChange = onAudioChannelsChange,
        onDismissRequest = onDismissRequest,
        onEnterFiltersPanel = { onOpenPanel(Panels.VideoFilters) },
        customButtons = buttons,
        onFrameBackStep = onFrameBackStep,
        onFrameStep = onFrameStep,
        abLoopLabel = abLoopLabel,
        onCycleAbLoop = onCycleAbLoop,
        onClearAbLoop = onClearAbLoop,
        sleepTimerEndOfVideo = sleepTimerEndOfVideo,
        onStartSleepTimerEndOfVideo = onStartSleepTimerEndOfVideo,
        onOpenHdrCalibration = onOpenHdrCalibration ?: { onOpenPanel(Panels.HdrCalibration) },
        onOpenMediaInfo = onOpenMediaInfo,
        onEnterPip = onEnterPip,
        isHdrActive = isHdrActive,
      )
    }

    Sheets.PlaybackSpeed -> {
      PlaybackSpeedSheet(
        speed,
        pitchCorrection = pitchCorrection,
        onPitchCorrectionChange = onPitchCorrectionChange,
        onSpeedChange = onSpeedChange,
        speedPresets = speedPresets,
        onAddSpeedPreset = onAddSpeedPreset,
        onRemoveSpeedPreset = onRemoveSpeedPreset,
        onResetPresets = onResetSpeedPresets,
        onMakeDefault = onMakeDefaultSpeed,
        onResetDefault = onResetDefaultSpeed,
        onDismissRequest = onDismissRequest,
      )
    }
  }
}
