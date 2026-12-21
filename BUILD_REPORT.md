# FOG Build & Architecture Report

## 1. Base Fork Selection

| Repository | License | Size | Activity | Notes |
| --- | --- | --- | --- | --- |
| **`abdallahmehiz/mpvKt`** *(selected)* | Apache-2.0 | ~15 MB | Active (Nov 2026) | Cleanest Kotlin `2.4.21` / AGP `9.5.1` / `compileSdk 37` / Navigation 3 `1.2.1` / Metro DI base, service-based `libmpv` (`MediaPlaybackService`), real-time seeking previews (`Thumbnailer`), Maven Central `mpv-android-lib:0.2.2`, no known A/V sync regressions. |
| `marlboro-advance/mpvEx` | Apache-2.0 | ~340 MB | Active (Oct 2026) | Adapted metadata/MediaInfo concepts (`io.github.marlboro-advance:mediainfo-android:1.0.2`, BSD-2-Clause) with attribution in `NOTICE`. Avoided as base due to repo size and reported A/V desync issue #533. |
| `mpvRex/REX-Player` | Apache-2.0 | ~437 MB | Active (Dec 2026) | Heavy fork of `mpvEx`; avoided as base due to repo size and custom `mpvRex-libmpv` fork. |
| `Riteshp2001/mpvRx` | AGPL-3.0 | ~93 MB | Active (Dec 2026) | Excluded as base fork due to AGPL-3.0 vs Apache-2.0 requirement; inspected README/feature concepts only. |

- **Application ID**: `app.fog.player` (namespace kept as `live.mehiz.mpvkt` for clean upstream alignment)
- **Toolchain**: AGP `9.5.1`, Gradle `9.9.1`, Kotlin `2.4.21`, `compileSdk 37.1`, `minSdk 24`, `targetSdk 36`
- **Core Dependencies**:
  - `androidx.compose:compose-bom:2026.12.00` (Compose `1.13.1`)
  - `androidx.compose.material3:material3-android:1.5.0` (stable)
  - `io.github.abdallahmehiz:mpv-android-lib:0.2.2`
  - `io.github.marlboro-advance:mediainfo-android:1.0.2`

## 2. CI/CD Pipeline

- Workflow: [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml)
- Runner: `ubuntu-latest`, **JDK 17 (Temurin)**, `android-actions/setup-android@v4`, `sdkmanager "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"`, `gradle/actions/setup-gradle@v4` caching.
- Command: `./gradlew assembleArm64Debug --stacktrace --no-daemon`
- Product flavor: `arm64` (`abiFilters += "arm64-v8a"`), producing `app/build/outputs/apk/arm64/debug/app-arm64-debug.apk`.
- Artifact upload: `fog-arm64-v8a-debug-<SHORT_SHA>` (30-day retention).

## 3. Implemented Features by Lane

### Lane A — HDR Engine, IINA-Style Calibration & Full Codecs (`7476cd0` → `a987b2b`)
- **Defaults**: `vo=gpu-next`, `gpu-api=vulkan,opengl`, `gpu-context=androidvk,android`, `hwdec=auto-copy` (MediaCodec copy-back with automatic SW fallback) + `hwdec-codecs=all`, `useYUV420P=false` (preserves 10-bit HDR).
- **Audio**: Full FFmpeg software decoding (`audio-spdif=""` when passthrough disabled), `audio-normalize-downmix=yes`, `ad-lavc-downmix=yes`, `ad-lavc-threads=0`, `volume-max=200` (default `volumeBoostCap = 100` for up to 200% boost), A/V sync offset (`audio-delay`), pitch correction.
- **Live HDR Calibration Panel** (`HdrCalibrationPanel.kt`): Accessible live during playback without pausing via `Panels.HdrCalibration`.
  - Live signal badge (`HDR10 / PQ · BT.2020`, `Dolby Vision`, `HLG`, `SDR · BT.709`).
  - Native HDR passthrough toggle (`target-colorspace-hint=yes|no`) vs Vulkan tone-mapping.
  - Peak brightness slider (`target-peak`: `Auto` or `100–2000` nits + quick chips).
  - Tone-mapping curves (`bt.2446a`, `spline`, `reinhard`, `hable`, `clip`, `auto`) + `tone-mapping-param` + `hdr-contrast-recovery` + `hdr-compute-peak`.
  - 5-band video equalizer (`brightness`, `contrast`, `gamma`, `saturation`, `hue`, `-100..100`), deband selector (`None`/`GPU`/`CPU`), presets (`Default`, `Cinema HDR`, `Vivid`, `Night Dim`), JSON-persisted `Custom` preset, and one-tap reset.
- **Preferences**: Updated `DecoderPreferencesScreen.kt` and `AudioPreferencesScreen.kt`.

### Lane B — Material 3 Expressive 1.5.0 / Compose 1.13 UI & Gestures (`cfc5346`)
- **`MaterialExpressiveTheme`** with `MotionScheme.expressive()`, Material You dynamic color, and **AMOLED Pure Black Mode** (`toAmoled()`).
- **Compose 1.13 Progressive Blur** (`ExpressiveBlur.kt`): `Modifier.blur { blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops); edgeTreatment = BlurredEdgeTreatment.Rectangle }` on dedicated scrim layers (API 33+), automatically falling back to translucent gradient scrims during native HDR passthrough, API < 33, or when disabled.
- **Wavy Scrubber** (`Seekbar.kt`): M3 `1.5.0` `LinearWavyProgressIndicator` (animated wave while playing, flattens smoothly when paused or dragging) + read-ahead buffer bar, chapter ticks, vertical pill thumb, and thumbnail preview.
- **Floating Toolbar & Shape Morphing**: `HorizontalFloatingToolbar` (`ExpressiveFloatingToolbar.kt`, fixed to `toolbarContainerColor`/`toolbarContentColor`), `ExpressiveMorphToggleButton` / `ExpressiveChip` (spring-morphed corners `24.dp` → `10.dp`).
- **MX / IINA Gestures** (`GestureHandler.kt`): Left swipe brightness, right swipe volume + boost zone (`>100%` to `200%` highlighted in `tertiary`), horizontal precision scrub with live `+delta (timestamp)`, cumulative double-tap seek with infinite-transition chevron pulse, 2-finger pinch-to-zoom/pan (`video-zoom`, `video-pan-x`, `video-pan-y`), long-press dynamic speed (`1.5x` / `2.0x` / `3.0x` horizontal tier slide), and screen lock with `BackHandler` hint + double-tap unlock.

### Lane C — Complete Media Library & Pro Metadata Engine (`9085174`)
- **Hybrid Metadata Engine** (`MediaMetadataEngine.kt`): `MediaMetadataRetriever` + `MediaExtractor` (resolution, FPS, video/audio bitrates, codecs, channels, sample rate, HDR transfer/profile, subtitle count) + safe reflective `net.mediaarea.mediainfo.lib.MediaInfo` enhancement for local files + filename fallback + `LiveMediaSnapshot` integration from `libmpv` inside `PlayerActivity` (works for both local files and network streams).
- **Caching**: `ConcurrentHashMap` metadata cache validated against size & modified time + 24 MB `LruCache` frame thumbnails (~15% seek position).
- **Library Browser** (`MediaLibraryScreen.kt` + `HomeScreen.kt` hub): `Folders`, recursive expandable `Tree`, and flat `List` views; multi-term search; sort (Name, Date Modified, Size, Duration, Resolution, asc/desc); `PullToRefreshBox`; resume-playback progress merged from Room `PlaybackStateRepository`; sibling subtitle auto-load; runtime permissions (`READ_MEDIA_VIDEO` / `READ_EXTERNAL_STORAGE`) with SAF fallback.
- **Video Cards & Media Info Sheet**: `VideoCard`, `VideoCardCompact`, color-coded `CodecBadgeRow` (`DV`, `HDR10+`, `HDR10`, `HLG`, `10-bit`/`12-bit`, `HEVC`, `AV1`, `VP9`, `H.264`, `Atmos`, `TrueHD`, `DTS-HD`, `DTS`, `EAC3`, `AC3`, `FLAC`, `Opus`, `AAC`), and expandable `MediaInfoSheet` with copyable full file path.

### Lane D — Power-User Playback & Network Streaming (`9141de0`, `04a5410`, `fb88f3b`)
- Frame-by-frame stepping (`frame-step` / `frame-back-step`).
- A-B loop state machine (`ab-loop-a` / `ab-loop-b`) with live status chip and clear action.
- Quick speed presets (`0.25x–4.0x`) + custom preset add/remove + pitch correction.
- Sleep timer quick presets (`Off`, `15m`, `30m`, `45m`, `60m`, `90m`, `End of video`, custom `TimePickerDialog`).
- Explicit Primary (`1st`) / Secondary (`2nd`) dual subtitle selectors, disable-all button, external subtitle/audio pickers, rich audio track codec/channel/sample-rate metadata.
- Full `libass` subtitle styling, PiP (fixed `handlePipClick` routing from `MoreSheet`), background playback foreground service.
- `NetworkStreamsScreen.kt`: HTTP/HTTPS/HLS/DASH/RTSP/RTMP/WebDAV/SMB URL streaming, custom HTTP headers (`User-Agent`, `Referer`, `Authorization`), and persisted JSON stream bookmarks.

## 4. Wired `libmpv` HDR & Codec Options

| Option / Property | Default / Range | Purpose |
| --- | --- | --- |
| `vo` | `gpu-next` (or `gpu`) | `libplacebo` next-gen renderer |
| `gpu-api` | `vulkan,opengl` (or `opengl`) | Vulkan-first rendering with OpenGL fallback |
| `gpu-context` | `androidvk,android` (or `android`) | Android Vulkan window surface context |
| `hwdec` | `auto-copy` (`mediacodec-copy` / `mediacodec` / `no`) | Copy-back HW decode with SW fallback |
| `hwdec-codecs` | `all` | Enable HW decoding attempts across codecs |
| `target-colorspace-hint` | `yes` / `no` | Native HDR passthrough toggle |
| `target-peak` | `auto` or `100..2000` | Peak display luminance (nits) / HDR intensity |
| `tone-mapping` | `bt.2446a` (`auto`, `spline`, `reinhard`, `hable`, `clip`) | Tone-mapping curve |
| `tone-mapping-param` | `default` or `0.00..4.00` | Curve shaping parameter |
| `hdr-contrast-recovery` | `0.30` (`0.00..2.00`) | Post tone-map local contrast recovery |
| `hdr-compute-peak` | `yes` / `no` | Dynamic per-frame HDR peak detection |
| `brightness`/`contrast`/`gamma`/`saturation`/`hue` | `-100..100` | Video equalizer |
| `deband` / `vf=@deband:gradfun=radius=12` | `None` / `GPU` / `CPU` | Debanding filter |
| `audio-spdif` | `""` (passthrough off) | Full FFmpeg SW decode for EAC3/AC3/DTS/DTS-HD/TrueHD/Atmos/FLAC/Opus/AAC |
| `audio-normalize-downmix` / `ad-lavc-downmix` | `yes` | Normalized multichannel/Atmos downmix |
| `volume-max` | `200` (default boost cap `100`) | Audio boost up to 200% |
| `audio-delay` / `sub-delay` / `secondary-sub-delay` | live ms offset | A/V and dual-subtitle sync |
| `video-zoom` / `video-pan-x` / `video-pan-y` | `-0.5..3.0` / `-1.0..1.0` | Pinch-to-zoom and pan |
| `ab-loop-a` / `ab-loop-b` / `frame-step` / `frame-back-step` | live commands/props | A-B loop and frame stepping |

## 5. Additional Upstream Bugs Fixed

- Fixed swapped `KEYCODE_DPAD_RIGHT` / `KEYCODE_DPAD_LEFT` actions and `ReverseLandscape` mapping to `REVERSE_PORTRAIT` in `PlayerActivity.kt`.
- Fixed `Decoder.getDecoderFromValue` crash (`first` → safe `firstOrNull` fallback) in `PlayerEnums.kt`.
- Fixed `HomeScreen.kt` inverted URL validation (`uri.text.isNotEmpty() || ...` → `value.isEmpty() || ...`).
- Fixed `TintedSliderItem.kt` `lighten()` channel clamp (`255f` → `1f`).
- Fixed `ExpressiveFloatingToolbar.kt` Material 3 `1.5.0` color parameter names (`containerColor`/`contentColor` → `toolbarContainerColor`/`toolbarContentColor`).
- Fixed `PlayerControls.kt` `MoreSheet` PiP callback passing sentinel `EnterPipFallback` instead of resolved `handlePipClick`.

## 6. Verification Status & Blocker

- **Local builds**: Per instructions, no `./gradlew`, `javac`, or `kotlinc` builds were run locally in Termux.
- **Static verification**: Passed `verify_android_project.py` with **0 errors** across 125 Kotlin files, 449 default strings, 12 drawables, XML resources, `AndroidManifest.xml`, `libs.versions.toml`, and `.github/workflows/android-build.yml`.
- **GitHub Actions CI Status**: **PENDING / BLOCKED ON AUTH & REMOTE** — `gh auth status` reports not logged in, `GH_TOKEN`/`GITHUB_TOKEN` are unset, no `~/.ssh` or `~/.git-credentials` exist, and `git remote -v` is empty. Once a GitHub remote and authentication are provided, push `main`, run `gh run list` / `gh run watch`, and self-heal any compiler/Gradle error reported by `gh run view --log-failed` until the `arm64-v8a` debug APK artifact uploads green.

## 7. Remaining TODOs

1. Authenticate GitHub CLI (`gh auth login` or set remote + PAT), push `main`, run `gh run watch`, and fix any first-build Gradle/Kotlin diagnostics against the real `compileSdk 37.1` / Compose `1.13.1` / M3 `1.5.0` compiler.
2. Replace reflective `MediaInfo` enhancement in `MediaMetadataEngine.kt` with direct `net.mediaarea.mediainfo.lib.MediaInfo` calls (`MediaInfo.Stream.*`, `mi.Open(fd, name)`, `mi.Get(...)`) once verified on CI.
3. Optional: add full SMB2/WebDAV directory browsing via `smbj` + `sardine-android` + local `nanohttpd` range proxy (avoided in baseline to prevent `bcprov`/`simple-xml` transitive conflicts before the first CI build).
4. Optional: migrate `PlayerSheet.kt`'s `AnchoredDraggableState` constructor and `LocalClipboardManager` references in `AboutScreen.kt` / `AdvancedPreferencesScreen.kt` to clear deprecation warnings.
5. Update `AboutScreen.kt` URLs (`github_repo_url`, `privacy_policy_url`) once the final FOG GitHub repository URL is set.
