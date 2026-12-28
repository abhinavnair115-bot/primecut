# PrimeCut

**100% free, open-source (MIT), zero-watermark, offline-first Android video & motion editor.**

Built with Kotlin and Jetpack Compose for creators who want professional color grading, custom `.cube` 3D LUTs, reusable JSON templates, keyframes & cubic-bezier motion curves, SRT captions, and up to 4K 60fps export support — with zero subscriptions, zero ads, zero tracking, and **no `INTERNET` permission**.

## Features

- **Interactive Animated Launch Screen** — 60fps cinema-aperture & razor-prism Compose Canvas animation with drifting bokeh dust, touch-reactive light rays, spark bursts, and 1-tap `Skip`.
- **Multi-Track Studio Timeline** — Video, image, text/caption, and external audio tracks with aspect ratios (`9:16`, `16:9`, `1:1`, `4:5`, `21:9`), Undo/Redo, Split, Duplicate, Delete, Trim, and Speed Ramp (`0.25x–4x`).
- **Filters, Color Grading & Adjustment Layer** — 14 built-in presets, Exposure, Contrast, Saturation, Temperature, Tint, Vignette, Film Grain, interactive Tone Curve (`Shadows`, `Midtones`, `Highlights`), and global Adjustment Layer toggle.
- **Custom `.cube` 3D LUT Upload** — Spec-compliant parser supporting `LUT_3D_SIZE` 2–65, `DOMAIN_MIN`/`DOMAIN_MAX`, comments, `TITLE`, trilinear interpolation, live preview application, intensity slider, and a 16 MB safety ceiling.
- **Open JSON Templates (Upload & Export)** — 6 clean built-in templates plus local SAF import/export of portable `primecut-template` JSON files (2 MB cap, strict numeric clamping). Zero cloud feed.
- **Motion / Keyframes & Bezier Graph Editor** — Animate `Scale`, `Position X`, `Position Y`, `Rotation`, and `Opacity` with easing presets and an interactive draggable `cubic-bezier(x1, y1, x2, y2)` graph editor (Newton-Raphson solver).
- **Compositing & Transitions** — 12 clip exit transitions with duration control, 8 Blend Mode labels, 5 Shape Masks, and Chroma Key controls.
- **Kinetic Text & Open `.srt` Captions** — 7 text animation styles (`Static`, `Pop`, `Bounce`, `Slide Up`, `Typewriter`, `Fade`, `Glow Pulse`), font size, vertical positioning, background toggle, plus `.srt` import & export (compatible with Whisper and external caption tools).
- **Audio & Lossless Extract Audio** — Track volume/mute controls and on-device lossless `MediaExtractor` + `MediaMuxer` extraction to `.m4a` — free forever.
- **Export Studio (4K 60fps Probe & Lossless Remux)** — Live `MediaCodecList` hardware 4K/HEVC capability probe, resolution presets (`720p`, `1080p`, `2K`, `4K UHD`), FPS selector (`24`, `30`, `60`), codec toggle (`H.264`/`HEVC`), bitrate slider, progress bar with cancel, and `MediaStore` saving to `Movies/PrimeCut/`.

## Honest Export & Scope Notes (v1.0.0)

PrimeCut aims for transparency over hype:
- **What `VideoExporter` exports today:** Fast, lossless multi-clip trim & sequential concatenation via Android `MediaExtractor` + `MediaMuxer`, preserving source quality up to **4K 60fps** with zero watermark, plus live hardware encoder capability probing and `Movies/PrimeCut/` saving. Note that concatenating clips with mismatched codecs/resolutions requires matching source tracks.
- **Planned next (not yet burned into exported MP4):** Full per-frame OpenGL/EGL shader compositing (or Media3 Transformer pass) to burn `.cube` LUTs, color grades, transitions, keyframe transforms, masks, chroma key, and captions directly onto encoded output frames. Right now, those edits render in the live preview and save into portable template JSON.
- **Out of scope:** Proprietary desktop plugin hosts, Cinema4D 3D engines, ML Rotobrush, cloud template marketplaces, and licensed music libraries.

## Privacy & Security

- **Zero `INTERNET` permission** in `AndroidManifest.xml` — nothing ever leaves your device.
- **Zero ads, analytics, billing, or accounts.**
- `allowBackup="false"` and strict `dataExtractionRules` excluding cloud backup and device transfer.
- Path-traversal protection (`canonicalPath` verification) in `ProjectStore` and bounded streaming reads for SAF `.cube`, `.json`, and `.srt` imports.
- `WRITE_EXTERNAL_STORAGE` capped to `maxSdkVersion="28"`; modern Android uses scoped `MediaStore` (`Movies/PrimeCut/`).

## Build from Source

Requires JDK 17–21, Gradle 8.8, and Android SDK 35 (`compileSdk = 35`, `minSdk = 26`).

```bash
gradle testDebugUnitTest lintDebug assembleRelease --no-daemon
```

Installable APK output: `app/build/outputs/apk/release/app-release.apk` (signed with the standard debug keystore for immediate sideloading).

## License & Name Notice

Licensed under the [MIT License](LICENSE).

PrimeCut is an independent open-source project not affiliated with, endorsed by, or derived from any commercial video editing or streaming product. If you fork or redistribute this app publicly on app stores, please verify trademark availability for your chosen name in your target regions.
