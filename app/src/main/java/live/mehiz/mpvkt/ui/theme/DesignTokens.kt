package live.mehiz.mpvkt.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for FOG's Material 3 Expressive design system.
 *
 * All spacing adheres strictly to a 4dp/8dp grid (`4`, `8`, `12`, `16`, `24`, `32`, `48`, `64`),
 * corner radii stay consistent across cards/sheets/pills/chips, and translucent scrim/overlay
 * colors are centralized here to eliminate visual drift across Library, Media Info, Player HUD,
 * and HDR Calibration surfaces.
 */
object FogSpacing {
  val None: Dp = 0.dp
  val Micro: Dp = 2.dp
  val XSmall: Dp = 4.dp
  val Small: Dp = 8.dp
  val Medium: Dp = 12.dp
  val Large: Dp = 16.dp
  val XLarge: Dp = 24.dp
  val XXLarge: Dp = 32.dp
  val TouchTarget: Dp = 48.dp
  val Hero: Dp = 64.dp
}

object FogRadii {
  val SegmentInner: Dp = 8.dp
  val Badge: Dp = 8.dp
  val ThumbnailOverlay: Dp = 8.dp
  val ChipSelected: Dp = 8.dp
  val Chip: Dp = 12.dp
  val Thumbnail: Dp = 12.dp
  val ActionPressed: Dp = 16.dp
  val CardCompact: Dp = 16.dp
  val PlayPlaying: Dp = 20.dp
  val PanelCard: Dp = 20.dp
  val Card: Dp = 20.dp
  val CardIncreased: Dp = 20.dp
  val Pill: Dp = 24.dp
  val Sheet: Dp = 28.dp
  val Dialog: Dp = 28.dp
  val HeroContainer: Dp = 32.dp
  val ExtraExtraLarge: Dp = 48.dp
}

object FogShapes {
  val Badge = RoundedCornerShape(FogRadii.Badge)
  val ThumbnailOverlay = RoundedCornerShape(FogRadii.ThumbnailOverlay)
  val Thumbnail = RoundedCornerShape(FogRadii.Thumbnail)
  val Chip = RoundedCornerShape(FogRadii.Chip)
  val ChipSelected = RoundedCornerShape(FogRadii.ChipSelected)
  val CardCompact = RoundedCornerShape(FogRadii.CardCompact)
  val PanelCard = RoundedCornerShape(FogRadii.PanelCard)
  val Card = RoundedCornerShape(FogRadii.Card)
  val CardIncreased = RoundedCornerShape(FogRadii.CardIncreased)
  val HeroContainer = RoundedCornerShape(FogRadii.HeroContainer)
  val Pill = RoundedCornerShape(FogRadii.Pill)
  val PillFull = CircleShape
  val SheetTop = RoundedCornerShape(topStart = FogRadii.Sheet, topEnd = FogRadii.Sheet)
  val SideSheetStart = RoundedCornerShape(topStart = FogRadii.Sheet, bottomStart = FogRadii.Sheet)
  val Dialog = RoundedCornerShape(FogRadii.Dialog)

  val MaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(FogRadii.Badge),
    small = RoundedCornerShape(FogRadii.Chip),
    medium = RoundedCornerShape(FogRadii.CardCompact),
    large = RoundedCornerShape(FogRadii.Card),
    extraLarge = RoundedCornerShape(FogRadii.Sheet),
    largeIncreased = RoundedCornerShape(FogRadii.CardIncreased),
    extraLargeIncreased = RoundedCornerShape(FogRadii.HeroContainer),
    extraExtraLarge = RoundedCornerShape(FogRadii.ExtraExtraLarge),
  )
}

object FogDimensions {
  val MinTouchTarget: Dp = 48.dp
  val IconSmall: Dp = 16.dp
  val IconMedium: Dp = 20.dp
  val IconDefault: Dp = 24.dp
  val IconLarge: Dp = 32.dp
  val IconHero: Dp = 48.dp
  val HairlineBorder: Dp = 1.dp
  // Structural M3 1.5.0 Expressive connected ButtonGroup micro-gap
  val SegmentGap: Dp = 2.dp
  val PanelMaxWidth: Dp = 420.dp
  const val SideSheetWidthFraction: Float = 0.36f
  val SideSheetMinWidth: Dp = 280.dp
  val SideSheetMaxWidth: Dp = 400.dp
  const val BottomSheetMaxHeightFraction: Float = 0.38f
  val SheetMaxWidthLandscape: Dp = 640.dp
  val SheetMaxWidthPortrait: Dp = 440.dp
  val HudPillHeight: Dp = 48.dp
  val CompactSliderHeight: Dp = 32.dp
  val CurvedEdgeSafety: Dp = 8.dp
  val DragHandleWidth: Dp = 32.dp
  val DragHandleHeight: Dp = 4.dp
  val SeekbarTimerWidth: Dp = 64.dp
  val SeekbarRowHeight: Dp = 48.dp
  val PlayerTopScrimHeight: Dp = 128.dp
  val PlayerBottomScrimHeight: Dp = 168.dp
  val SliderValueMinWidth: Dp = 56.dp
  val GesturePillWidth: Dp = 56.dp
  val VerticalSliderHeight: Dp = 136.dp
  val VerticalSliderWidth: Dp = 24.dp
  val PlayButtonWidth: Dp = 56.dp
  val PlayButtonHeight: Dp = 48.dp
  val HeroPlaySizeLandscape: Dp = 68.dp
  val HeroPlaySizePortrait: Dp = 64.dp
  val RoundActionSize: Dp = 52.dp
  val FrameStepSize: Dp = 48.dp
  val ChapterPillMinWidth: Dp = 120.dp
  val ChapterPillMaxWidth: Dp = 260.dp
  val ButtonElevation: Dp = 4.dp
  val HeroPlayElevation: Dp = 8.dp
  val FolderThumbWidth: Dp = 104.dp
  val CompactThumbWidth: Dp = 128.dp
  val PreviewThumbWidth: Dp = 160.dp
  val MaxScrimBlurRadius: Dp = 24.dp
}

object FogAlpha {
  const val ScrimBlurEdge = 0.78f
  const val ScrimBlurMid = 0.38f
  const val ScrimSolidEdge = 0.86f
  const val ScrimSolidMid = 0.44f
  const val SheetBackdrop = 0.56f
  const val SheetScrimLandscape = 0.08f
  const val SheetScrimPortrait = 0.24f
  const val PanelTranslucentAlpha = 0.84f
  const val HudPill = 0.64f
  const val OverlayBadge = 0.72f
  const val PanelDefault = 0.90f
  const val FloatingToolbar = 0.92f
  const val CenterVignette = 0.18f
  const val SegmentContainer = 0.72f
  const val RoundActionContainer = 0.78f
  const val TonalGlassBlend = 0.28f
  const val SheenBorder = 0.14f
  const val SubtleBorder = 0.16f
  const val InactiveTrack = 0.24f
  const val ChapterTick = 0.84f
  const val ChapterNotchDark = 0.72f
  const val ChapterDotActive = 0.55f
  const val ScrubChip = 0.84f
  const val Divider = 0.50f
  const val MutedContent = 0.74f
  const val DisabledContent = 0.44f
}

object FogColors {
  // Always-dark surfaces over video frames (independent of light/dark app theme)
  val PlayerScrimBase = Color.Black
  val PlayerContent = Color.White
  val PlayerContentMuted = Color.White.copy(alpha = FogAlpha.MutedContent)
  val PlayerBorder = Color.White.copy(alpha = FogAlpha.SubtleBorder)
  val PlayerSheenBorder = Color.White.copy(alpha = FogAlpha.SheenBorder)
  val PlayerInactiveTrack = Color.White.copy(alpha = FogAlpha.InactiveTrack)
  val PlayerChapterTick = Color.White.copy(alpha = FogAlpha.ChapterTick)
  val PlayerChapterNotchDark = Color.Black.copy(alpha = FogAlpha.ChapterNotchDark)
  val PlayerChapterDotActive = Color.White.copy(alpha = FogAlpha.ChapterDotActive)
  val PlayerCenterVignette = Color.Black.copy(alpha = FogAlpha.CenterVignette)
  val PlayerScrubChipContainer = Color.Black.copy(alpha = FogAlpha.ScrubChip)
  val PlayerGlassBase = Color.Black
  val PlayerHudPillContainer = Color.Black.copy(alpha = FogAlpha.HudPill)
  val PlayerChipContainer = Color.Black.copy(alpha = 0.52f)
  val PlayerButtonContainer = Color.White.copy(alpha = 0.14f)

  fun playerTonalGlass(
    surfaceTone: Color,
    alpha: Float = FogAlpha.SegmentContainer,
  ): Color = lerp(PlayerGlassBase, surfaceTone, FogAlpha.TonalGlassBlend).copy(alpha = alpha)
  val OverlayBadgeContainer = Color.Black.copy(alpha = FogAlpha.OverlayBadge)
  val OverlayBadgeContent = Color.White
  val OverlayGradientEnd = Color.Black.copy(alpha = 0.68f)
  val SheetBackdrop = Color.Black.copy(alpha = FogAlpha.SheetBackdrop)
  val PlayerSheetBackdropLandscape = Color.Black.copy(alpha = FogAlpha.SheetScrimLandscape)
  val PlayerSheetBackdropPortrait = Color.Black.copy(alpha = FogAlpha.SheetScrimPortrait)
  val TitleShadow = Color.Black.copy(alpha = 0.68f)

  // AMOLED pure black container ramp
  val AmoledBackground = Color.Black
  val AmoledContainerLow = Color(0xFF0A0A0A)
  const val AmoledContainerHex = 0xFF101010
  val AmoledContainer = Color(0xFF101010)
  val AmoledContainerHigh = Color(0xFF181818)
  val AmoledContainerHighest = Color(0xFF222222)

  // Semantic HDR badge palette (shared across CodecBadgeRow & VideoSignalBadge)
  val HdrDarkContainer = Color(0xFF3A2A08)
  val HdrDarkContent = Color(0xFFFFD56B)
  val HdrDarkBorder = Color(0xFF7A5A12)

  val HdrLightContainer = Color(0xFFFFF0C2)
  val HdrLightContent = Color(0xFF6B4700)
  val HdrLightBorder = Color(0xFFE0B44C)

  // Semantic star/accent token for custom buttons
  val FavoriteAccent = Color(0xFFFDD835)
}

@Immutable
data class FogSliderDefaults(
  val debounceMs: Long = 18L,
  val seekThrottleMs: Long = 24L,
  val transformThrottleMs: Long = 16L,
)

val DefaultFogSliderConfig = FogSliderDefaults()

fun computeAdaptiveSideSheetWidth(screenWidthDp: Dp): Dp =
  (screenWidthDp * FogDimensions.SideSheetWidthFraction).coerceIn(
    FogDimensions.SideSheetMinWidth,
    FogDimensions.SideSheetMaxWidth,
  )

fun TextStyle.tabularNums(): TextStyle = copy(fontFeatureSettings = "tnum")

fun TextStyle.tabularSemiBold(): TextStyle = copy(
  fontFeatureSettings = "tnum",
  fontWeight = FontWeight.SemiBold,
)
