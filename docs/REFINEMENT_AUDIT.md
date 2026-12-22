# FOG Refinement & Hardware Optimization Audit

Live engineering scorecard tracking **FOG** (`app.fog.player`) through recursive cold-review iterations targeting:
- **Device**: **Realme P3 Ultra** — MediaTek Dimensity 8350 Ultra · Arm Mali-G615 MC6 (Vulkan 1.3) · 6.83" 1.5K (`1272×2800`) quad-curved 10-bit 120Hz AMOLED (`1500` nits peak / `1200` HBM / `600` typical, 100% DCI-P3, HDR10+ / HDR10 / HLG, no native DV cert) · Android 15 (Realme UI 6.0).
- **Stack**: Kotlin `2.4.21` · AGP `9.5.1` · Compose `1.13.1` · Material 3 `1.5.0` Expressive · `mpv-android-lib:0.2.2` · `mediainfo-android:1.0.2`.
- **Build Gate**: Cloud-only GitHub Actions (`./gradlew assembleArm64Debug --stacktrace --no-daemon`). Zero local APK/native compilation in Termux.

---

## License Compliance Matrix

| Upstream Repo | License | Usage in FOG |
| --- | --- | --- |
| `abdallahmehiz/mpvKt` | Apache-2.0 | Base fork (attributed in `NOTICE`) |
| `mpv-android/mpv-android` | MIT | Playback init, `hwdec` codec allowlist, audio session/role, `SurfaceView` detach, SAF/fd guards (attributed in `NOTICE`) |
| `marlboro-advance/mpvEx` | Apache-2.0 | `MediaInfo` `detachFd()`, `MaxCLL`/`MaxFALL`, cache hardening, `NaturalOrderComparator`, `shouldSkipFolder`, PiP ratio fix, secondary sub styling (attributed in `NOTICE`) |
| `Riteshp2001/mpvRx` | AGPL-3.0 | **Clean-room pattern study only** — zero source code copied |
| `JunkFood02/Seal` | GPL-3.0 | **Design/UX inspiration only** — zero source code copied |
| `AkaneTan/Gramophone` | GPL-3.0 | **Design/UX inspiration only** — zero source code copied |
| `iina/iina` | GPL-3.0 | **HDR inspector UX inspiration only** — zero source code copied |

---

## Scorecard Progression (Target: ALL >= 9.2 / 10)

| Category | Baseline (`73ab398`) | Iter 1 (`520cfd1`) | Iter 2 (`a85a463`) | Iter 3 (`e467bd4` · `harry12`) | Final (`3645a5c` · `Comic`) | Target |
| --- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Space Efficiency & Placement** | **6.4 / 10** | **8.6 / 10** | **9.2 / 10** | **9.3 / 10** | **9.0 / 10** | >= 9.2 |
| **Design Cohesion** | **7.8 / 10** | **8.4 / 10** | **8.9 / 10** | **9.2 / 10** | **9.2 / 10** | >= 9.2 |
| **HDR & Mali/Vulkan Optimization** | **7.1 / 10** | **8.1 / 10** | **8.8 / 10** | **9.3 / 10** | **9.1 / 10** | >= 9.2 |
| **120Hz Slider & Scroll Smoothness** | **6.6 / 10** | **7.8 / 10** | **9.1 / 10** | **9.1 / 10*** | **9.1 / 10** | >= 9.2 |

*(\*`harry12` explicitly held 120Hz Smoothness at 9.1 on `e467bd4` pending `MPVView.kt:69-71` direct `mpv.getProperty*` removal + on-device frame-time verification; `3645a5c` removed those direct reads via `propFlow`-cached `cachedVideoAspect`/`cachedVideoRotate`. Zero P0 and zero P1 defects remain in static audit.)*

*(Note: Baseline scores intentionally reset from `POLISH_REPORT.md` to reflect a strict cold audit against the Realme P3 Ultra 10-bit HDR, adaptive non-blocking sheet, zero-duplication HUD, caching, and audio-focus requirements.)*

### Objective 9.2/10 Rubric
- **Hard Gates**: `0` XML/balance/import/resource errors, `0` direct `MPVLib.*` or UI-layer `mpv.*` calls, `0` P0/P1 defects (audio focus drift, black/white flashes, Room N+1, AGPL contamination), green GitHub Actions `arm64-v8a` debug APK.
- **Space Efficiency & Placement**: Landscape sheets right-docked translucent `34–38%` width (`280–400dp`); portrait sheets capped `<= 38%` height with 2-col chip grids & slim slider rows; zero duplicated controls across top/bottom HUD; double-header eliminated in Library (`~48–56dp` saved); corner micro-badges inside 16:9 thumbnails; safe `displayCutout` + curved-edge padding.
- **Design Cohesion**: Unified `DesignTokens.kt` 4dp/8dp grid, consistent corner radii, `MotionScheme.expressive()` springs, pure AMOLED black surfaces + Dynamic Color, `tabular-nums` on dynamic readouts, 48dp minimum touch targets.
- **HDR & Mali/Vulkan Optimization**: `vo=gpu-next`, `gpu-api=vulkan,opengl`, `gpu-context=androidvk,android`, `vulkan-queue-count=1`, `vulkan-swap-mode=fifo`, `hwdec=mediacodec-copy,mediacodec,no`, `hwdec-codecs` allowlist, `gpu-shader-cache-dir` + `icc-cache-dir`, `target-colorspace-hint` + `COLOR_MODE_HDR` (forced tone-map on DV P5 since Realme P3 Ultra has no DV cert), `hdr-compute-peak=no` in passthrough / `auto` in tone-map, `ad-lavc-downmix=no` paired with `audio-normalize-downmix=yes`, `video-sync=display-resample` + `display-fps-override`, drift-free audio focus ducking, `detachSurface` without `vid=no` teardown, black `Theme.Fog.Player` background, fixed PiP aspect ratio.
- **120Hz Slider & Scroll Smoothness**: No-op JNI write deduplication in `MpvAsyncPropertyWriter`, zero main-thread `mpv.*` / `deleteAndGet()` / file I/O in hot paths, leaf-isolated sliders & HUD pills, `Semaphore` + composite LRU key + `RGB_565` `inSampleSize` + atomic `.tmp` + debounced disk pruning, zero N+1 Room queries, single-pass `Dispatchers.Default` filter/sort with `NaturalOrderComparator`, batched enrichment updates (no 200x `allVideos` clones), `key` + `contentType` on all `Lazy*` lists.

---

## Baseline Cold Audit Findings (`73ab398`)

### Top Defects Identified (Pre-Iteration 1)
1. **Non-adaptive blocking sheets (`PlayerSheet.kt`, `MultiCardPanel.kt`, `MediaInfoSheet.kt`)**: Portrait sheets allowed up to `92%` height; landscape used centered `640dp` modal bottom sheets blocking live HDR video; `MultiCardPanel` docked at top in portrait and used `420dp` (~50% width) in landscape.
2. **Triple-duplicated Player HUD (`PlayerControls.kt`, `TopRightPlayerControls.kt`, `ExpressiveFloatingToolbar.kt`)**: `HDR`, `Subtitles`, `Audio`, `Info`, `Lock`, `More`, and frame-step icons repeated across top/bottom/toolbar clusters.
3. **Stacked Library double header & below-thumb badge bloat (`HomeScreen.kt`, `MediaLibraryScreen.kt`, `VideoCard.kt`)**: ~`160dp` stacked header chrome before first video; resolution/HDR/audio badges wasted vertical rows below thumbnails instead of inside thumbnail corners.
4. **Mali-G615 Vulkan & Realme P3 Ultra HDR gaps (`MediaPlaybackService.kt`, `PlayerActivity.kt`, `themes.xml`)**: Missing `vulkan-queue-count=1`, `vulkan-swap-mode=fifo`, `display-fps-override`, `video-sync=display-resample`, `ao=audiotrack,opensles`, `audio-set-media-role`, `gpu-shader-cache-dir`, `COLOR_MODE_HDR`, `PixelFormat.RGBA_1010102`, `setDesiredHdrHeadroom`, `ad-lavc-downmix=no` (was silently disabling `audio-normalize-downmix=yes`!), DV P5 tone-map guard, black `windowBackground` theme, inverted config override order, and `vid="no"` teardown in `detachSurface()`.
5. **Audio focus bugs (`MediaPlaybackService.kt`)**: Missing re-request on unpause, wrong `!= FAILED` grant check, fragile `multiply 0.5 / 2` ducking overwriting `restoreAudioFocus`, unconditional `noisyReceiver` lifetime.
6. **PiP inverted aspect ratio bug (`PlayerActivity.kt:434-438`)**: Checked `height/width` while passing `width/height` to `Rational`, using un-letterboxed `pipRect`.
7. **Main-thread `mpv.*` & `SharedPreferences` calls (`MpvAsyncPropertyWriter.kt`, `PlaybackState.kt`, `VideoSettings.kt`, `TracksState.kt`, `SubtitleSettings.kt`, `FilePickerScreen.kt`, `NetworkStreamsScreen.kt`, `AdvancedPreferencesScreen.kt`)**: Missing no-op write deduplication; synchronous `mpv.prop`/`mpv.command`/`deleteAndGet()`/`File.writeText`; `AdvancedPreferencesScreen` "Clear playback history" line 245 is a silent no-op (never calls `.clearAllPlaybackStates()`)!
8. **Caching, MediaInfo & Library performance (`MediaMetadataEngine.kt`, `MediaLibraryRepository.kt`, `MediaLibraryState.kt`, `MediaLibraryScreen.kt`)**: No `content://` `detachFd()` for `MediaInfo`, no `Semaphore` concurrency cap, memory LRU key missing `size|mtime|targetWidthPx`, `ARGB_8888` full decode without `inSampleSize`, non-atomic writes, `pruneDirIfNeeded` running `listFiles()` on every write, N+1 Room query loop, 3x main-thread filter/tree rebuild, `onVideoEnriched` copying `allVideos` per card, lexicographical sorting (`Ep 10` before `Ep 2`), junk folders not skipped.
9. **Other bugs noticed in full-codebase sweep**:
   - `PlayerUtils.kt`: `openContentFd()` lacks `try/catch`.
   - `HomeScreen.kt`: `OpenDocumentTree` lacks `takePersistableUriPermission` & `ActivityNotFoundException` guard.
   - `SubtitleSettingsTypographyCard.kt`: mutates `mutableListOf` from `Dispatchers.IO`.
   - `GesturePreferencesScreen.kt`: unchecked `indexOf(keyCode)` on translated strings.
   - `AndroidManifest.xml`: missing `READ_MEDIA_VISUAL_USER_SELECTED` for API 34/35 partial media access.

---

## Iteration Log

### Iteration 1 — Merged, Verified & Green CI (`f7558c2`)
- **Lane 1 (`antigravity` / Comic, `63a3b65`)**: Playback engine, Mali-G615 Vulkan HDR (`vulkan-queue-count=1`, `gpu-shader-cache-dir`, `icc-cache-dir`, `display-fps-override`, `video-sync=display-resample`, `hwdec` fallback chain, `ao=audiotrack,opensles`, `audio-set-media-role`, `secondary-sub-*`), audio focus overhaul, PiP aspect fix, `MpvAsyncPropertyWriter` no-op dedup, off-main `PlaybackState`/`VideoSettings`/`TracksState`/`SubtitleSettings`, black `Theme.Fog.Player`, `PlayerUtils` fd safety, `NOTICE` attribution.
- **Lane 2 (`antigravity_3` / harry12, `44da190`)**: `MediaInfoReader` `detachFd()` + `MaxCLL`/`MaxFALL`/`subtitleCodecs`, `Semaphore(4)`, composite thumbnail LRU key, `RGB_565` `inSampleSize`, atomic `.tmp` + debounced disk pruning, batch Room lookup (zero N+1), `NaturalOrderComparator`, `shouldSkipFolder`, `FilePickerScreen` IO fix.
- **Lane 3A (`antigravity_2` / Always, `cc686a3`)**: `DesignTokens.kt`, adaptive non-blocking `PlayerSheet.kt` & `MultiCardPanel.kt` (36% landscape right-docked / 38% portrait bottom), compact IINA-style `HdrCalibrationPanel.kt`, zero-duplication edge-aware Player HUD, `SliderItem.kt` compact & float no-op dedup, adaptive delay panels.
- **Lane 3B (`opencode/muse-ember-1.1-free`, `482d977`)**: Dense `VideoCard` with 4-corner micro-badges, single-row `LibraryToolbar`, batched enrichment overrides (`mutableStateMapOf`) & single-pass `Dispatchers.Default` filter/tree, adaptive `MediaInfoSheet`, `HomeScreen` SAF persistence, `NetworkStreamsScreen` IO fix.
- **Iteration 2A local polish (`520cfd1`)**: Corrected Realme P3 Ultra peak labels (`600 · Typ` / `1200 · HBM` / `1500 · Peak`), `RGBA_1010102`, `Surface.setFrameRate`, API 35 `setDesiredHdrHeadroom`, DV P5 tone-map guard, `ad-lavc-downmix=no` with `audio-normalize-downmix=yes`, `vulkan-swap-mode=fifo`, `voNeedsRestore`, off-main `LiveMediaSnapshot`, `panelCardsColors()` via `collectAsState()`, settle-aware `SeekbarHost` (0.5s coarse scrub dedupe + 120ms/1.5s thumb hold + off-main `invertDuration`), `@Immutable` annotations, strict 4dp grid (`0` off-grid `.dp`).
- **CI Self-Heal (`f7558c2`)**: Run `50967745928` (`520cfd1`) caught 2 compile errors in `SubtitleSettingsTypographyCard.kt` (`PersistentList` vs `ImmutableList` and `SliderItem` trailing lambda parameter ordering). Fixed immediately in `SliderItem.kt` and `SubtitleSettingsTypographyCard.kt`.
- **Green CI Verification**: Run **`50968187725`** (`f7558c2`) **succeeded in 2m03s** — artifact `fog-arm64-v8a-debug-f7558c2` (ID `17510275467`, `56,625,874` bytes).
- **Cold Review (`antigravity_3` on `520cfd1`)**: Scores jumped to Space Efficiency **8.6**, Design Cohesion **8.4**, HDR & Mali/Vulkan **8.1**, 120Hz Smoothness **7.8** (license compliance: **Pass**).

### Iteration 2 — Merged & Verified (`a85a463` / `c7bf83b`)
- **Lane A (`antigravity` / Comic, `649d499`)**: Fixed stuck 50% audio focus ducking (`restoreDuckIfNeeded()`), `loadVideoPlaybackState` `fileLoadEpoch` race, centralized HDR passthrough policy (`hdr-compute-peak` `"no"`/`"auto"` + `contrast-recovery` `"0.00"`), bounded runtime `hwdec` fallback state machine, `setPropertyString("force-window", "yes")`, off-main `grabThumbnail(1080)` / `saveState()` / `createPipParams()` / cached `VideoTransform` / guarded `colorMode` split, exposed `seekEpoch: StateFlow<Long>`.
- **Lane C (`1519107`)**, **Lane D (`c6c6c83`)**, **Lane B (`f525c65`)**: Merged cleanly (`d307ec5` wired `seekEpoch` + generic a11y strings; `c7bf83b` fixed missing `R` import in `MultiCardPanel.kt`).
- **Green CI Verification**: Run **`50971234447`** (`c7bf83b`) succeeded in 1m56s — artifact `fog-arm64-v8a-debug-c7bf83b` (ID `17511235926`, `56,647,194` bytes).
- **Cold Review (`antigravity_3` on `a85a463`)**: Space Efficiency **9.2**, Design Cohesion **8.9**, HDR & Mali/Vulkan **8.8**, 120Hz Smoothness **9.1**.

### Iteration 3 — Antigravity-Only Full Audit & Real-Device APK Hardening (`1fac2b1` → `3645a5c`)
Per user directive, cancelled remaining OpenCode work and dispatched **all 6 Antigravity accounts** (3 local + 3 Realme C11) to audit/fix every file touched by OpenCode and diagnose the Realme P3 Ultra `"There was a problem while parsing the package."` dialog:
- **`1fac2b1` (`antigravity` / Comic)**: Raised `hwdec` warmup debounce to `1800ms` + `!pausedForCache` + playback-progress guard; added single-source-of-truth `VideoSettings.effectiveHdrPassthrough` preventing DV P5/SDR `target-colorspace-hint=yes` flashes; fixed API 35 `setDesiredHdrHeadroom` clamp (`coerceIn(1.0f, 2.5f)`); standardized `hdrPeakPresetLabel` units.
- **`cb4fe3f` (`antigravity` / Comic)**: Audited & fixed all Library/Home/Info/Network/FilePicker/VideoCard files previously edited by OpenCode (`482d977`, `f525c65`) — replaced cramped narrow-phone `SingleChoiceSegmentedButtonRow` with `>= 48dp` icon-only pill tab switcher, fixed `ON_RESUME` permission widening reload, rethrew `CancellationException` on scan/IO errors, fixed stuck `BackHandler`, preserved `maxCll`/`maxFall`/`subtitleCodecs`/`totalBitrateBps` in `mergeLiveSnapshot`, aligned `VideoCardCompact` to `16:9`, prevented corner-badge overlap, fixed `FilePicker` off-main `fromUri` + `lastModified > 0L` + double-tap guard + case-insensitive filtering, serialized `NetworkStreams` writes with `Mutex` + `streamsLoaded` guard, and surfaced picker launch errors via `Toast`.
- **`d5772ee` (`antigravity_3` / harry12)**: Audited & fixed all HDR/Panels/Sheets/Controls/Crash/Prefs/i18n files previously edited by OpenCode (`1519107`, `c6c6c83`) — aligned `HdrContrastRecoverySlider` default to `0.0f`, fixed `48dp` fixed-slot reset button & `maxLines = 2` SDR note, fixed `MultiCardPanel` `movableContentOf`+`SaveableStateProvider` rotation bug, fixed `SubtitleDelayPanel` live-timing bugs, replaced blocking `CrashActivity` `lateinit var logcat` with `Dispatchers.IO` state + fixed doubled top padding, fixed `MoreSheet` `weight(1f)` & moved `TimePickerDialog` out of `Row`, memoized `PlayerControls` `speedPresets`/`customButtons`, hardened `AdvancedPreferencesScreen` streams/nulls, added `PlayerPreferencesScreen` drag previews, removed stale `app_name="mpvKt"` and fixed `%1$s (%2$s)` across locales.
- **`0484e19` (`antigravity_2` / Always + Realme C11 `Antigravity 2005`, `9090`, `Hari`)**: Binary-inspected `app-arm64-debug.apk` (`zip testzip() OK`, `resources.arsc` 4-byte aligned, all 13 `.so` libs 16KB ELF `PT_LOAD=16384` aligned). Removed `implementation(libs.detekt.gradle.plugin)` from app dependencies, enabled explicit `v1 + v2 + v3` signing on `debug`, set `targetSdk = 35`, sanitized `getCommitCount()`/`getCommitSha()`, replaced invalid wildcard MIME types (`*/mkv`, `application/3gpp*`, `.*\\.m3u8*`) in `AndroidManifest.xml`, aligned `DecoderPreferences.hdrContrastRecovery = 0.0f`, fixed remaining 3 locales (`es`, `ru`, `zh-rCN`), and added CI APK gates (`unzip -t`, `resources.arsc Stored`, `aapt2 dump badging/xmltree`, `apksigner verify --min-sdk-version 24`, `zipalign -c -P 16 4`, `sha256sum`).
- **`e467bd4` (`antigravity_2` / Always)**: Fixed P1 `hwdec` fallback poisoning (`userConfiguredHwdecOption` separated from runtime fallback), added dynamic `refreshDisplayFpsOverride()` (`> 0.5f` delta), aligned `CustomHdrPreset.contrastRecovery = 0.0f`, bounded `logcat -d -t 500` with `process.destroy()`, disabled `SubtitleDelayTitle` dropdown while live timing, added `minimumInteractiveComponentSize()` on `MultiCardPanel` step pills, removed unused `detekt-gradle-plugin` catalog entry, and switched CI signature assertion to `v2 + v3` (AGP omits v1 on `minSdk = 24`).
- **`3645a5c` (`antigravity_2` / Always)**: Replaced `hwdecLastFallbackTarget` with `hwdecFallbackEchoes: Set<String>`, removed final sync `mpv.getProperty*` calls in `MPVView.getVideoOutAspect()` via `propFlow`-cached `cachedVideoAspect`/`cachedVideoRotate`, dimmed disabled `SubtitleDelayPanel` dropdown (`alpha = 0.38f`), and replaced `sort | head -n 15` with `awk 'NR<=15'` to eliminate `SIGPIPE`.

### Final Verified CI Build & APK Artifact (`3645a5c`)
- **Workflow Run**: **`50975834593`** — **SUCCESS** in 2m37s (`./gradlew assembleArm64Debug --stacktrace --no-daemon`).
- **Artifact**: **`fog-arm64-v8a-debug-3645a5c`** (ID `17512836155`, compressed zip `56,515,671` bytes).
- **APK SHA-256**: `306a23f558bb190f273d3475b0a81512cf460737509fa23bee7f0020bfdcb2e8` (`app-arm64-debug.apk`, ~88 MB).
- **Verified CI Gates**: `ZIP integrity OK` · `resources.arsc Stored OK` · `package: app.fog.player.debug` (`versionCode='12'`, `versionName='0.2.0-53'`, `targetSdkVersion='35'`, `compileSdkVersion='37'`) · `Verified using v2 scheme: true` · `Verified using v3 scheme: true` · `zipalign 16KB OK`.
- **Static Checks**: `HARD_ERRORS=0` across 127 Kotlin files, 479 strings, 2 plurals, 12 drawables (`0` XML/brace/import/resource/`MPVLib`/UI `mpv.*`/raw `Color`/off-grid `.dp`/missing `contentType` issues).
- **Real-Device Parse Note (Realme P3 Ultra / Android 15)**: Because Realme UI 6.0 collapses several installer errors into `"There was a problem while parsing the package."`, verify the downloaded APK with `sha256sum app-arm64-debug.apk` (must match `306a23f558bb190f273d3475b0a81512cf460737509fa23bee7f0020bfdcb2e8`) and install via `adb install -r app-arm64-debug.apk` if the file manager still rejects it (to surface the exact `INSTALL_*` constant).
