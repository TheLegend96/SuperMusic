<div align="center">

<img src="Banner.png" alt="Vibe banner" width="100%" />

<br/><br/>

<img src="Logo.png" alt="Vibe app icon" width="112" />

# Vibe

**Fast, private, deeply customizable Android music player.**  
Stream YouTube Music, local libraries, NAS shares, and lossless sources inside a clean neon-tinted Liquid Glass interface.

<br/>

[![Latest release](https://img.shields.io/github/v/release/TheLegend96/SuperMusic?style=for-the-badge&labelColor=0d1117&color=8B5CF6)](https://github.com/TheLegend96/SuperMusic/releases)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0d1117?style=for-the-badge&logo=android&logoColor=white)](https://github.com/TheLegend96/SuperMusic/releases)
[![License: GPLv3](https://img.shields.io/github/license/TheLegend96/SuperMusic?style=for-the-badge&labelColor=0d1117&color=6D28D9)](LICENSE)

[**Download APK**](#download) · [**Highlights**](#highlights) · [**Best Parts & Loop**](#best-parts) · [**Custom Fonts**](#custom-fonts) · [**Screenshots**](#screenshots) · [**Trust & Privacy**](#trust-and-privacy) · [**Credits**](#credits)

</div>

---

## <a id="highlights"></a>Why Vibe

Vibe pairs an expressive dark-studio aesthetic with serious audiophile and player controls — without clutter, paywalls, or tracking.

<table>
  <tr>
    <td width="50%" valign="top">

#### Streaming, Local & Audiophile Playback
- **YouTube Music streaming** — Search, browse personalized mixes, library playlists, and account feeds.
- **Offline cache & tagged downloads** — Save tracks with embedded metadata and artwork.
- **Local files & NAS (`SMB` / `WebDAV`)** — Browse device storage or self-hosted music shares.
- **Bit-perfect USB DAC & AAudio Exclusive** — Direct USB-C DAC transfer and native `Oboe` exclusive audio bypassing Android’s resampler.
- **AI Automix `[Beta]`** — On-device beat and vocal analysis (`ONNX Runtime` + `Signalsmith Stretch`) for seamless DJ-style transitions.
- **ExoPlayer + FFmpeg fallback** — Plays `Opus`, `FLAC`, `ALAC`, `AC-4`, `E-AC-3 Atmos`, `TrueHD`, `DTS`, and `DST/DSD`.

    </td>
    <td width="50%" valign="top">

#### Design, Lyrics & Companions
- **iOS-style Liquid Glass UI** — Hardware `RenderEffect` blur and AGSL `RuntimeShader` lens refraction on floating bars and controls.
- **Word-synced & translated lyrics** — Multi-provider lyrics engine with syllable timing and on-demand translation.
- **Best Parts & section looping** — Bookmark favorite hooks, edit precise start/end bounds, and loop any section seamlessly.
- **Typography customization** — Bundled `Geist`, `Satoshi`, `Anek Latin`, and `SF Pro` cuts plus any system font on your phone.
- **Companion apps** — Dedicated **Android TV**, **Android Auto**, and **Wear OS** modules included in the repo.
- **Integrations** — Last.fm & ListenBrainz scrobbling, Discord Rich Presence, Google Drive backup, and Listen Together party sync.

    </td>
  </tr>
</table>

---

## <a id="screenshots"></a>Screenshots

> *Screenshots will be showcased here from the latest Vibe release build (`docs/screenshots/`).*

| Home & Liquid Glass | Now Playing & Best Parts | Best Part Editor & Loop | Custom Typography |
| :---: | :---: | :---: | :---: |
| *Home feed with Vibe neon emblem* | *Live player, lyrics & saved hooks* | *Range editor & active loop span* | *Bundled & phone system fonts* |

---

## <a id="best-parts"></a>Best Parts: Save, Edit & Loop Any Hook

Most music apps treat song highlights as a single static timestamp—or let you only repeat a whole track from `0:00`. **Vibe** separates app-detected peaks from your own bookmarks so you can capture multiple hooks per track and loop any section cleanly.

### How It Works
- **Independent Data Model:** Auto-detected highlights (`HEATMAP` YouTube Most Replayed or `LYRICS` repeated chorus) remain read-only (`AutoBestPart`), while every bookmark you save is stored with its own UUID (`UserBestPart`) in atomic local JSON (`user_best_parts.json`) with **no limit per song**—so your markers can sit right inside or beside auto suggestions without overwriting anything.
- **Save From Anywhere:**
  1. **One-tap on the player pill** (`BestPartPill`) to capture the moment you are hearing right now.
  2. Inside the **Best Parts drawer** (`BestPartsDrawer`) while browsing saved sections.
  3. From any track's **`⋯` menu** (*Save moment*).
  4. Directly from **Synced Lyrics** by selecting a lyric line range.
- **Edit Every Detail:**
  - Add custom labels (up to 48 characters) or tap quick preset chips: `Chorus`, `Drop`, `Bridge`, `Verse`, `Solo`, `Outro`.
  - Fine-tune start and end timestamps using `-1s`, `-.5`, `Here`, `+.5`, `+1s`, drag the track scrubber directly, hit **`Set end here`** while listening, or **`Clear end`** to keep it a single-point bookmark.
- **Loop a Best Part vs. Full Song:**
  - Tap **Loop** on any `[start, end]` section to highlight that span right on the seekbar and repeat cleanly (`180ms` internal loop watcher automatically wraps back to `startMs` at `endMs`, and automatically disengages if you switch songs, remove the marker, or seek away).
  - Use the standard **Repeat** toggle (`Off / One / All`) for full-song or queue repeat.

---

## <a id="custom-fonts"></a>Custom Fonts & Typography

Under **Settings -> Appearance -> Font**, Vibe gives full control over how every headline, track title, and label feels on screen:

- **Modern Built-In Typefaces:** Choose between **`Geist`**, **`Satoshi`**, **`Anek Latin`** (including **`Anek Latin Wide`** for wide display headers), **`SF Pro Balanced`**, and **`SF Pro Legacy`**, alongside Android's built-in **System**, **Serif**, and **Monospace** fonts.
- **Independent Header & Body Fonts:** Mix an expressive display typeface for headings (`Anek Latin Wide` or `Satoshi`) with crisp geometric UI copy (`Geist`), or match everything to one family.
- **One-Tap Quick Pairings:** Try curated studio combinations (**Vibe Studio**, **Soft Minimal**, **Editorial**, **Classic**) with live instant preview.
- **Use Your Phone's Own Fonts:** Built-in device font scanner searches TTF/OTF font files installed by your OEM/device so you can apply system-installed fonts separately for body or headers.
- **Micro-Tuning Controls:** Adjust global **Text scale** (`85%`–`115%`), **Letter spacing** (`Tight`, `Balanced`, `Airy`), and **Header weight** (`Light`, `Balanced`, `Punchy`) with one-tap **Reset typography**.

---

## <a id="trust-and-privacy"></a>Trust, Security & Open Source Transparency

Downloading third-party APKs requires trust. Vibe is built in the open so anyone can inspect what runs on their device:

- **Full Auditable Source (GPLv3):** Every line of Kotlin, Compose UI, native C++ DSP/USB DAC code, and companion server code is published here.
- **No Ads, No Hidden Trackers:** No ad SDKs, no crash-dump third-party trackers, and non-essential presence pings are disabled by default (`AndroidPresence` `enabled = false`).
- **Local Keystore Protection:** Account cookies, scrobble sessions, and SMB/WebDAV credentials are encrypted locally via Android Keystore (`AuthStore`). Backups stay local or inside your own Google Drive app folder.
- **Reproducible Self-Builds:** Signing keys (`keystore.properties`, `*.jks`) and personal API keys (`local.properties`) stay out of git. Anyone can inspect the diffs and compile a clean release APK straight from source.

<details>
<summary><strong>Build Vibe yourself from source</strong></summary>

1. Install **JDK 17**, Android SDK (`compileSdk = android-37.0`, `targetSdk = 36`, `minSdk = 26`), and NDK/CMake (`3.22.1+`).
2. Clone the repository and build debug or release APKs:

```bash
git clone https://github.com/TheLegend96/SuperMusic.git
cd SuperMusic

# Run unit tests
./gradlew :shared:jvmTest :app:testProdDebugUnitTest

# Assemble release APKs (arm64-v8a, armeabi-v7a, x86_64, universal)
./gradlew :app:assembleProdRelease
```

For architecture deep-dives, see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

</details>

---

## <a id="download"></a>Download

Grab the latest Android APK from [**Releases**](https://github.com/TheLegend96/SuperMusic/releases):
- **`arm64-v8a`** — Recommended for modern Android phones.
- **`universal`** — Works across all supported CPU architectures (`arm64-v8a`, `armeabi-v7a`, `x86_64`).

> **Note:** Android requires enabling *Install unknown apps* for your browser or file manager when sideloading APKs outside an app store.

---

## <a id="credits"></a>Credits & Open Source

Vibe is a **GPLv3** fork built on top of **[BitChord](https://github.com/kushagrasinghx/BitChord)** by [@kushagrasinghx](https://github.com/kushagrasinghx) and its [open-source contributors](MAINTAINERS.md). Key downstream changes in this fork include **Vibe** visual identity, simplified single-icon launcher packaging, customizable multi-font typography & device font discovery, and documented Best Parts workflows.

<details>
<summary>Open-source libraries, models & community projects powering Vibe</summary>

| Component | Project |
| :--- | :--- |
| **Upstream Base (GPLv3)** | [BitChord](https://github.com/kushagrasinghx/BitChord) |
| **UI & Multiplatform** | [Jetpack Compose](https://developer.android.com/jetpack/compose), [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform), [Haze](https://github.com/chrisbanes/haze), [Coil 3](https://github.com/coil-kt/coil) |
| **Liquid Glass & Motion** | [Kyant0/backdrop](https://github.com/Kyant0/backdrop), [Echo Music](https://github.com/EchoMusicApp/Echo-Music), [compose-floating-tab-bar](https://github.com/elyesmansour/compose-floating-tab-bar), [Convx](https://github.com/cosmictaserdev-creator/Convx), [Jetpack SF Symbols](https://github.com/cosmictaserdev-creator/Jetpack_SF_Symbols) |
| **YouTube & Media Extraction** | [InnerTubeX](https://github.com/MetrolistGroup/innertubex), [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), [quickjs-kt](https://github.com/dokar3/quickjs-kt), [Mozilla Rhino](https://github.com/mozilla/rhino), [Ktor](https://github.com/ktorio/ktor), [OkHttp](https://github.com/square/okhttp) |
| **Audio Engine, DAC & Automix** | [AndroidX Media3](https://github.com/androidx/media), [LibreMpeg (FFmpeg)](https://github.com/librempeg/librempeg), [Orchard](https://github.com/SFG5453/Orchard), [Mornye](https://github.com/mornyeapp/Mornye), [ONNX Runtime](https://github.com/microsoft/onnxruntime), [Beat This!](https://github.com/CPJKU/beat_this), [Open-Unmix](https://github.com/sigsep/open-unmix-pytorch), [Signalsmith Stretch](https://github.com/Signalsmith-Audio/signalsmith-stretch), [Google Oboe](https://github.com/google/oboe), [libusb](https://github.com/libusb/libusb) |
| **Lyrics Providers** | [am-lyrics](https://github.com/binimum/am-lyrics), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [YouLyPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [LRCLIB](https://lrclib.net), [lrc.red](https://lrc.red), [Unison](https://unison.boidu.dev) |
| **Fonts** | [Geist](https://github.com/vercel/geist-font), [Satoshi](https://fontshare.com/fonts/satoshi), [Anek Latin](https://github.com/googlefonts/anek), [Vazirmatn](https://github.com/rastikerdar/vazirmatn) |
| **Networking & Companions** | [SMBJ](https://github.com/hierynomus/smbj), [libadb-android](https://github.com/MuntashirAkon/libadb-android), [ZXing](https://github.com/zxing/zxing), [gorilla/websocket](https://github.com/gorilla/websocket) |

</details>

---

## Disclaimer & License

- Vibe is an independent open-source audio client and is **not** affiliated with, endorsed by, or connected to Google LLC, YouTube Music, or any third-party platform.
- It does not host or distribute copyrighted audio; users remain responsible for compliance with applicable laws and platform terms.
- Licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE).
