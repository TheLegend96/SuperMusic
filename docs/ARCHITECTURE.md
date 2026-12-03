# Vibe (`SuperMusic`) — Architecture & Open-Source Guide

> **Vibe** is an Android / Compose Multiplatform YouTube Music, lossless addon, NAS, and local audio player (`applicationId = "com.super.music"`).  
> Forked from [BitChord](https://github.com/kushagrasinghx/BitChord) under **GPLv3**.

---

## 1. Quick "This Is Done By That" Overview

| Feature | Implementation / Technology |
| :--- | :--- |
| **UI & Multiplatform Screens** | **Jetpack Compose** & **Compose Multiplatform** (`:sharedUi` + `:app` + `:tv` + `:wearos`) |
| **Browsing, Search & Library Sync** | YouTube's internal **InnerTube API** (`/youtubei/v1/*`) via **Ktor** + **OkHttp** |
| **Audio Stream Extraction** | **`InnerTubeX`** (rotated client spoofing + **QuickJS** cipher decryption) with **`NewPipeExtractor` + Mozilla Rhino** failsafe |
| **Anti-Bot / `403` Prevention** | Hidden WebView **`PoToken`** BotGuard minter (`PoTokenWebView`), exact per-URL client headers (`PlayerClient`), and real HTTP byte probing |
| **Lazy Queue & Chunked Streaming** | Virtual `bitchord://` URIs resolved just-in-time by **`ResolvingDataSource`** + bounded reads via **`ChunkedDataSource`** |
| **Playback & Exotic Decoding** | **AndroidX Media3 (`ExoPlayer`)** + vendored **FFmpeg (`librempeg` -> `libffmpegJNI.so`)** |
| **DSP, USB DAC & AI Automix** | **`PrecisionAudioSink`** (`Spatial`, `EQ`, `TransitionFilter`, `Loudness`), C++ **`Oboe`** / **`libusb`** bit-perfect DAC output, **ONNX Runtime** + **Signalsmith Stretch** |
| **iOS-Style Liquid Glass** | Vendored **`Kyant0/backdrop`** (`LayerBackdrop` capture + Android 12 `RenderEffect` blur + Android 13 AGSL `RuntimeShader` lens/highlight) with **`Haze`** fallback |
| **Best Parts (Save, Edit & Loop)** | Read-only `AutoBestPart` + UUID-keyed **`UserBestPart`** JSON (`user_best_parts.json`) + 180 ms `BestPartLoopController` |

---

## 2. Repository Module Architecture

Configured in [settings.gradle.kts](../settings.gradle.kts):

- **`:shared`** — Platform-independent models (`Song`, `UserBestPart`, `BestPartMath`), HTTP client (`Ktor` + `OkHttp`), `Innertube` API client, `InnerTubeX` / `NewPipe` / `PoToken` resolvers, 8 lyrics providers, DSP math, Listen Together clock & protocol.
- **`:sharedUi`** — Compose Multiplatform player UI (`NowPlayingScreen`, `PlayerControls`, `BestPartsDrawer`, `ThinSlider`, `HomeScreen`, `VibeTokens`, mesh shaders).
- **`:app`** — Phone Android app: `PlaybackService`, native C++ USB DAC & audio analyzer JNI (`app/src/main/cpp/`), ONNX Automix, QuickJS plugin VM sandbox, SMB/WebDAV, downloads/tagger, `LiquidGlass`, `FontSettingsPage` / `DeviceSystemFonts`, Wear OS ADB installer.
- **`:tv`** — Android TV / Leanback UI sharing `:app`'s playback & source engine.
- **`:wearos`** — Companion Wear OS watch remote & standalone audio player, bundled inside `:app`.
- **`backend/`** — Self-hostable Go WebSocket server (`gorilla/websocket`) for Listen Together parties.

---

## 3. How Songs Come From YouTube & Play

YouTube provides **no official third-party audio-streaming API**, so Vibe uses YouTube's internal endpoints (`https://music.youtube.com/youtubei/v1/*` and `https://www.youtube.com/youtubei/v1/next`).

```mermaid
flowchart TD
    Tap["User Taps Track"] --> Queue["ExoPlayer queues lazy URI: bitchord://watch?v=ID"]
    Queue --> Resolver["PlaybackService ResolvingDataSource resolves at play time"]
    Resolver --> Cache{"Local Download or AudioCache?"}
    Cache -- Yes --> File["Stream local file"]
    Cache -- No --> Source{"Lossless Quality + External Addon?"}
    Source -- Matched --> URL["Playable Stream URL + Headers"]
    Source -- Fallback --> ITX["1. InnerTubeX (ANDROID_MUSIC, IOS, WEB_REMIX, etc.)\n+ QuickJS cipher + PoTokenWebView"]
    ITX -- Miss --> NP["2. NewPipeExtractor + Mozilla Rhino\n(watch HTML + player.js deobfuscation)"]
    ITX --> Verify["Match User-Agent/Origin/Referer + Byte Probe"]
    NP --> Verify
    Verify --> Chunk["ChunkedDataSource + OkHttp fetches bounded byte chunks"]
    Chunk --> Decode["Media3 ExoPlayer (MediaCodec or vendored FFmpeg)"]
    Decode --> Out["PrecisionAudioSink DSP -> AudioTrack OR C++ USB Bit-Perfect DAC"]
```

### Key Pipeline Mechanics
- **InnerTube Browsing & Account Sync ([Innertube.kt](../shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/Innertube.kt)):** Handles `browse`, `search`, `music/get_search_suggestions`, `next`, `player`, `get_transcript`, `account/*`, `feedback`, and `playlist/*` over Ktor, including WebView cookie + `dataSyncId` account delegation.
- **Client Identity & BotGuard Token ([InnerTubeXResolver.kt](../shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/InnerTubeXResolver.kt), [PlayerClient.kt](../shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/PlayerClient.kt), [PoTokenGenerator.kt](../shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/potoken/PoTokenGenerator.kt)):** Rotates YouTube client profiles, solves ciphers in **QuickJS**, mints BotGuard Proof-of-Origin tokens inside a hidden Android `WebView` (`PoTokenWebView`), matches request headers to `googlevideo.com` URL `c=`/`cver=` tags, and probes bytes in [StreamResolver.kt](../shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/StreamResolver.kt).
- **Audio Studio & Output ([PlaybackService.kt](../app/src/main/java/com/music/bitchord/playback/PlaybackService.kt)):** Combines dual `A`/`B` ExoPlayers, `FfmpegFallbackRenderersFactory`, custom `PrecisionAudioSink` (`SpatialAudioProcessor` -> `EqualizerProcessor` -> `TransitionFilterProcessor` -> `LoudnessProcessor`), on-device ONNX **Automix**, and C++ **Oboe** / **libusb** direct USB DAC output.

---

## 4. iOS-Style Liquid Glass Implementation

Built in [LiquidGlass.kt](../app/src/main/java/com/music/bitchord/ui/components/LiquidGlass.kt) using vendored **`Kyant0/backdrop`** (`v2.0.0`):

1. **Backdrop Recording:** [MainActivity.kt](../app/src/main/java/com/music/bitchord/MainActivity.kt) captures opaque window background + scrolling UI into `LocalAppBackdrop`.
2. **Downscaled Sampling:** `drawBackdrop` renders the backdrop at `0.33f` resolution (`0.25f` in frost/performance mode) for smooth 60/120fps scrolling.
3. **Vibrancy + Blur ([Blur.kt](../app/src/main/java/com/music/bitchord/ui/components/backdrop/effects/Blur.kt)):** Boosts background saturation (`colorControls`) and applies hardware `BlurEffect` via Android 12+ (`API 31+`) GPU `RenderEffect`.
4. **Curved Lens Refraction ([Lens.kt](../app/src/main/java/com/music/bitchord/ui/components/backdrop/effects/Lens.kt)):** On Android 13+ (`API 33+`), runs an **AGSL `RuntimeShader`** (`RoundedRectRefractionWithDispersionShaderString`) with `depthEffect = true` and `chromaticAberration = true` to bend edges and split RGB slightly like physical glass.
5. **Specular Rim Highlight ([HighlightModifier.kt](../app/src/main/java/com/music/bitchord/ui/components/backdrop/highlight/HighlightModifier.kt)):** Adds a directional AGSL `RuntimeShader` border sheen (`Highlight.Default`) and shadow (`Shadow.Default`).
6. **Fallbacks ([FloatingBottomBar.kt](../app/src/main/java/com/music/bitchord/ui/components/FloatingBottomBar.kt)):** Automatically falls back to **Haze (`1.3.1`)** or flat/solid surfaces on older Android versions or when *Reduce dynamic blur* is active.

---

## 5. Best Parts: Saving, Editing & Section Looping

- **Independent Data Model ([BestPartModels.kt](../shared/src/commonMain/kotlin/com/music/bitchord/data/bestpart/BestPartModels.kt)):** App-detected `AutoBestPart` (from YouTube's **"Most replayed"** heatmap or repeated synced lyrics in [BestPart.kt](../app/src/main/java/com/music/bitchord/ui/replay/year/BestPart.kt)) stays read-only and separate from UUID-keyed `UserBestPart` bookmarks — so multiple custom highlights can live right next to or inside the auto section without overwriting anything.
- **Saving & Atomic Persistence ([UserBestPartsStore.kt](../app/src/main/java/com/music/bitchord/data/bestpart/UserBestPartsStore.kt)):** One-tap capture on `BestPartPill` ([PlayerControls.kt](../sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/PlayerControls.kt)), drawer/menu capture ([BestPartsDrawer.kt](../sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/BestPartsDrawer.kt), [SongActionsMenu.kt](../app/src/main/java/com/music/bitchord/ui/components/SongActionsMenu.kt)), or synced lyric range selection ([LyricsShare.kt](../sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/LyricsShare.kt)). Written atomically to `filesDir/user_best_parts.json` with no eviction cap, and backed up via [Backup.kt](../app/src/main/java/com/music/bitchord/data/stats/Backup.kt) & [ReplaySync.kt](../app/src/main/java/com/music/bitchord/data/backup/ReplaySync.kt).
- **Rich In-Player Editor:** `UserBestPartEditor` supports custom labels (`<= 48` chars) + preset tags (`Chorus`, `Drop`, `Bridge`, `Verse`, `Solo`, `Outro`), `±0.5s` / `±1s` / `Here` timestamp nudging, range scrubbing, `"Set end here"`, and `"Clear end"`, all validated via `BestPartMath.sanitizeBounds`.
- **Section Looping ([BestPartLoopController.kt](../app/src/main/java/com/music/bitchord/playback/BestPartLoopController.kt)) & Song Repeat:**
  - `syncSectionLoopWatcher()` in `PlaybackService.kt` polls every `180ms` during local playback and executes an internal wrap seek (`markInternalWrapSeek`) back to `startMs` at `endMs`. Automatically clears on track change, marker deletion, playback end, or manual seeks outside `[startMs - 1000ms, endMs + 500ms]`. [ThinSlider.kt](../sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/ThinSlider.kt) draws accented pips & active loop underlines on the progress bar.
  - Full-song & queue repeat use native ExoPlayer `repeatMode` (`REPEAT_MODE_OFF`, `REPEAT_MODE_ONE`, `REPEAT_MODE_ALL`).

---

## 6. Independence From BitChord

- **What runs 100% independently of BitChord:** All core music playback, YouTube Music APIs, stream extraction, local/SMB/WebDAV files, FFmpeg, DSP, USB DAC, lyrics racing, Best Parts, Liquid Glass, Font Settings (`FontSettingsPage`), Wear OS ADB/sync, Google Cast, Discord RPC, Last.fm/ListenBrainz, and Google Drive backups. (`AppUpdateChecker.check()` also skips upstream BitChord updates.)
- **Upstream BitChord links kept intact in this build:**
  1. `AutomixModels.kt` -> downloads ONNX models on demand from `kushagrasinghx/BitChord` releases (`ignoreAssetsPattern` keeps `:!*.onnx` excluded from the APK to save ~32 MB).
  2. `LISTEN_TOGETHER_SERVER` & `JamInvite` -> defaults to BitChord's Render server / `bitchord.kushagrasingh.in` (overridable anytime with `backend/` + `LISTEN_TOGETHER_SERVER`).
  3. `Presence.kt` -> optional endpoint (`api.bitchord.kushagrasingh.in`, disabled by default via `enabled = false` in `AndroidPresence`).
  4. `AddonAuth` -> defaults to `https://bitchord-auth.kushagrasingh.in` for hardware-attested BitChord addons.
  5. Package namespace `com.music.bitchord` & GPLv3 upstream attribution.

---

## 7. Open-Source Projects Ranked (Most Heavily Used -> Least Used)

### Tier 1 — Core Skeleton (Runs Constantly / App Cannot Function Without These)
1. **[BitChord](https://github.com/kushagrasinghx/BitChord)** (GPLv3) — Upstream codebase ([Vibe / SuperMusic fork](https://github.com/TheLegend96/SuperMusic))
2. **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform)** — Every UI screen, animation, Canvas & dialog
3. **[AndroidX Media3 (`ExoPlayer`)](https://github.com/androidx/media)** — Core playback, `MediaSession`, HLS/DASH, chunked streaming, caching, video cards
4. **[OkHttp](https://github.com/square/okhttp)** — All audio byte chunks, images, lyrics, and Drive REST transport
5. **[Kotlinx Coroutines](https://github.com/Kotlin/kotlinx.coroutines)** — Async execution, state flows & background tasks everywhere
6. **[Ktor](https://github.com/ktorio/ktor)** — Multiplatform async HTTP & WebSocket client for InnerTube & Discord RPC
7. **[Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization)** — JSON parsing/persistence for YouTube APIs, Best Parts & settings

### Tier 2 — Core YouTube Extraction, Imagery & Visual Glass
8. **[InnerTubeX](https://github.com/MetrolistGroup/innertubex)** — YouTube client profiles & cipher stream extraction
9. **[Coil 3](https://github.com/coil-kt/coil)** — Artwork, thumbnails & SVG artist signature loading
10. **[quickjs-kt](https://github.com/dokar3/quickjs-kt)** — On-device QuickJS VM for InnerTubeX ciphers & JS addon plugins
11. **[Haze](https://github.com/chrisbanes/haze)** — Frosted blur for drawers, menus, sheets & pre-API-31 bars
12. **[Kyant0/backdrop](https://github.com/Kyant0/backdrop)** (Apache-2.0) — Liquid Glass capture, Android 12 `RenderEffect` blur & Android 13 AGSL refraction shader
13. **[Echo Music](https://github.com/EchoMusicApp/Echo-Music)** (GPLv3) — Liquid Glass preset config & floating capsule nav bar structure

### Tier 3 — Failsafe Extractors, Micro-Interactions & Typography
14. **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** (GPLv3+) — Failsafe YouTube stream extraction, with **[nanojson](https://github.com/TeamNewPipe/nanojson)**, **[jsoup](https://github.com/jhy/jsoup)**, **[Mozilla Rhino](https://github.com/mozilla/rhino)**, and **[Protobuf](https://github.com/protocolbuffers/protobuf)**
15. **[compose-floating-tab-bar](https://github.com/elyesmansour/compose-floating-tab-bar)** (Apache-2.0) — Capsule navigation tab bar layout
16. **[liquid_glass_easy](https://pub.dev/packages/liquid_glass_easy)** (MIT) — Ported pill spring/squash motion constants
17. **[Jetpack SF Symbols](https://github.com/cosmictaserdev-creator/Jetpack_SF_Symbols)** — Apple-style vector icons across settings & Best Parts
18. **[Convx](https://github.com/cosmictaserdev-creator/Convx)** (GPLv3) — iOS-style overscroll physics
19. **Open-Source Fonts** — **[Geist](https://github.com/vercel/geist-font)**, **[Satoshi](https://fontshare.com/fonts/satoshi)**, **[Anek Latin](https://github.com/googlefonts/anek)**, and **[Vazirmatn](https://github.com/rastikerdar/vazirmatn)**

### Tier 4 — Lyrics Ecosystem & Exotic Decoding
20. **Lyrics Projects & Providers** — **[am-lyrics](https://github.com/binimum/am-lyrics)**, **[BiniLyrics](https://github.com/binimum)**, **[BetterLyrics](https://github.com/better-lyrics/better-lyrics)**, **[YouLyPlus](https://github.com/ibratabian17/YouLyPlus)**, **[SimpMusic](https://github.com/maxrave-dev/SimpMusic)**, **[LRCLIB](https://lrclib.net)**, **[lrc.red](https://lrc.red)**, and **[Unison](https://unison.boidu.dev)**
21. **[LibreMpeg (FFmpeg)](https://github.com/librempeg/librempeg)** (GPLv3) — Native software decoder fallback (`ALAC`, `AC-4`, `Atmos`, `TrueHD`, `DTS`)

### Tier 5 — Specialized / Audiophile Features (AI Automix & Bit-Perfect USB DAC)
22. **[Orchard](https://github.com/SFG5453/Orchard)** (AGPLv3+) — Automix audio analyzer & beat/vocal tracking pipeline
23. **[ONNX Runtime](https://github.com/microsoft/onnxruntime)** (MIT) — Operator-trimmed ML inference runtime
24. **[Beat This!](https://github.com/CPJKU/beat_this)** (MIT) — Transformer beat & downbeat tracking ONNX model
25. **[Open-Unmix (`umxhq`)](https://github.com/sigsep/open-unmix-pytorch)** (MIT) — Vocal stem separation ONNX model
26. **[Signalsmith Stretch](https://github.com/Signalsmith-Audio/signalsmith-stretch)** & **[Signalsmith Linear](https://github.com/Signalsmith-Audio/linear)** (MIT) — C++ Automix tempo-stretching & FFT math
27. **[Mornye](https://github.com/mornyeapp/Mornye)** (LGPL-3.0-only) — Bit-perfect USB DAC & exclusive AAudio output architecture
28. **[Google Oboe](https://github.com/google/oboe)** (Apache-2.0) — Native AAudio exclusive output
29. **[libusb](https://github.com/libusb/libusb)** (LGPL-2.1+) — Direct USB-C DAC transfer bypassing Android's mixer
30. **[libdst (`dsd-nexus`)](https://github.com/wichers/dsd-nexus/tree/b3f443d4c42ccf52806eb57def3b3a34805714bd/libs/libdst)** — Lossless DST decompression for DSD audio

### Tier 6 — Niche Utilities, Companions & Companion Servers
31. **[SMBJ](https://github.com/hierynomus/smbj)** — Pure-Java SMB2/3 client for NAS music shares
32. **[compose-richtext](https://github.com/halilibo/compose-richtext)** — Compose Markdown rendering in dialogs
33. **[ZXing (`core`)](https://github.com/zxing/zxing)** — QR code bit matrix for Listen Together invites
34. **[libadb-android](https://github.com/MuntashirAkon/libadb-android)**, **[Conscrypt](https://github.com/google/conscrypt)**, & **[Bouncy Castle (`bc-java`)](https://github.com/bcgit/bc-java)** — Phone-to-Wear-OS wireless ADB sideloading
35. **Companion Backend/Web** — **[gorilla/websocket](https://github.com/gorilla/websocket)** (`backend/`), **[YouTube.js](https://github.com/LuanRT/YouTube.js)** & **[Essentia.js](https://github.com/MTG/essentia.js)** (`web/`)
