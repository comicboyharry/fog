<img src="assets/icon.svg" width="64" height="64" alt="FOG icon">

# FOG

A modern Android video player built on **libmpv**, **Jetpack Compose 1.13**, and **Material 3 Expressive 1.5.0**, focused on HDR calibration, expressive Pixel-grade UI, pro metadata inspection, and power-user playback controls.

Based on the Apache-2.0 [abdallahmehiz/mpvKt](https://github.com/abdallahmehiz/mpvKt) foundation, upgraded with `mpv-android-lib` 0.2.2 and `mediainfo-android` 1.0.2.

## Building

All APKs are built via GitHub Actions (`.github/workflows/android-build.yml`):

```bash
./gradlew assembleArm64Debug
```

Output artifact: `app/build/outputs/apk/arm64/debug/app-arm64-debug.apk`.

## License

Apache License 2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
