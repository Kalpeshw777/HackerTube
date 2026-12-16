<div align="center">

# HackerTube

### Watch What Founders, Co-Founders, CEOs, Engineers, Artists & the Top 1% Actually Recommend on YouTube

Skip clickbait and algorithmic noise. **HackerTube** surfaces the YouTube talks, deep dives, documentaries, and demos that successful builders, founders, CEOs, researchers, and creators repeatedly recommend to learn new disciplines and master your craft — across **coding, systems, AI, startups, design, science, arts, history, and more**.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![CI](https://img.shields.io/github/actions/workflow/status/Kalpeshw777/HackerTube/android-ci.yml?style=for-the-badge&label=CI%20Build)](https://github.com/Kalpeshw777/HackerTube/actions)
[![Release](https://img.shields.io/github/v/release/Kalpeshw777/HackerTube?style=for-the-badge&label=Download%20APK&color=FF6600)](https://github.com/Kalpeshw777/HackerTube/releases/latest)
[![Obtainium](https://img.shields.io/badge/Obtainium-1--Click%20Install-8B5CF6?style=for-the-badge)](https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://add/https://github.com/Kalpeshw777/HackerTube)
[![Stars](https://img.shields.io/github/stars/Kalpeshw777/HackerTube?style=for-the-badge&color=F59E0B)](https://github.com/Kalpeshw777/HackerTube/stargazers)
[![License: MIT](https://img.shields.io/badge/License-MIT-10B981?style=for-the-badge)](LICENSE)

<br/>

**Zero sign-in required · Picture-in-Picture · Lock-screen audio playback · Built-in auto-updater · 120Hz Liquid Glass UI**

[Download Latest APK](https://github.com/Kalpeshw777/HackerTube/releases/latest) · [Install via Obtainium](https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://add/https://github.com/Kalpeshw777/HackerTube) · [Features](#-features) · [Why HackerTube](#-why-hackertube) · [Tech Stack](#-tech-stack) · [Build & Install](#-build--install)

</div>

---

## 📲 Download & Install (30 Seconds)

1. **[Download `app-release.apk`](https://github.com/Kalpeshw777/HackerTube/releases/latest)** from the latest GitHub Release (or tap **[Install via Obtainium](https://apps.obtainium.imranr.dev/redirect.html?r=obtainium://add/https://github.com/Kalpeshw777/HackerTube)**).
2. Open the APK on your Android 8.0+ phone and allow install when prompted.
3. **Stay updated automatically**: HackerTube checks GitHub Releases on launch and lets you **Update & Install** in-app (or tap **Remind me later**).

---

## 💡 Why HackerTube?

YouTube's default feed optimizes for clicks, not mastery. Meanwhile, experienced founders, co-founders, CEOs, staff engineers, and world-class creatives consistently point to a small set of extraordinary talks, lectures, and walkthroughs buried across YouTube.

**HackerTube** brings those community-vetted recommendations (`hackertube.org` & Hacker News discussions) into a fast, distraction-free native Android app:

- **Learn from the best in every field** — software engineering, distributed systems, startups & leadership, math, physics, art, design, filmmaking, music, and timeless talks.
- **See *why* top builders recommend each video** — recommender counts, community stances (`Strongly recommends`, `Recommends`, `Cites`), and original discussion context right under the player.
- **Keep learning anywhere** — pop videos into **Picture-in-Picture (PiP)** while browsing or lock your phone to listen to **background audio** like YouTube Premium.
- **Own your data** — no Google/YouTube account or login needed. Your likes, Watch Later queue, watch history, and custom playlists live 100% on your device with JSON export/import.

---

## ✨ Features

### 🧊 iPhone-Inspired Liquid Glass UI (Dark & Light Modes)
- **Luminous Dark & Light Palettes**: Multi-stop specular meniscus sheen, cool-tinted glass bevel rims, and soft ambient backdrop lighting.
- **Live Optical Backdrop Refraction**: Real-time `0.20x` downsampled `RenderEffect` blur behind floating chrome on Android 12+ flagship GPUs.
- **120Hz Display & Spring Physics**: Automatically selects the highest supported screen refresh rate (`preferredDisplayModeId`), paired with GPU-only `graphicsLayer` spring animations and zero-layout-pass swipe transitions.
- **Adaptive Performance Modes**: Choose **Auto**, **Rich Glass**, or **Ultra Smooth** in Settings so both flagship phones (e.g., Galaxy S25 FE) and budget devices stay smooth.

### 🧭 Fluid Discovery & Swipe Navigation
- **Swipe Left/Right Across Sections**: Seamlessly glide between **Home**, **Explore**, **Playlists**, and **You** with an elastic Liquid Glass droplet pill.
- **Smart Feeds & Filters**: Switch between **For You**, **All Videos**, **Longs (>1h)**, **Hidden Gems (<100K views)**, **Recently Rec'd**, and **Evergreen** talks — or filter by topic area, category, duration, era, and sort order.
- **Curated Playlists**: Hand-ordered **Start Here** and **Deep Dives** collections with one-tap queue playback.
- **Anti-Clickbait Video Frames**: Optionally display real mid-video frames instead of clickbait YouTube thumbnails.

### 📺 YouTube Premium-Style Playback
- **Picture-in-Picture (PiP) & Floating Mini-Player**: Minimize any video to a floating Liquid Glass mini-player while browsing the app, or automatically enter system `16:9` PiP when leaving the app — powered by `movableContentOf` so the video never reloads or drops audio.
- **Lock-Screen & Background Audio**: Dedicated foreground `MediaSession` service (`BackgroundPlaybackService`) with `PARTIAL_WAKE_LOCK` and lock-screen / notification controls (**Play/Pause**, **Next**, **Close**) so audio continues seamlessly with the screen locked.

### 🔒 100% On-Device Privacy
- Zero sign-in, zero tracking accounts.
- Local **Watch History** (with pause toggle), **Watch Later**, **Liked/Disliked** (shapes your local feed), **Saved Videos**, **Followed Channels**, and **Custom Playlists**.
- Full **JSON Export & Restore** backup built right into Settings.

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin `2.3.20` (JVM 17) |
| **UI** | Jetpack Compose + Material 3 (`Compose BOM 2026.03.01`) |
| **Navigation** | AndroidX Navigation 3 (`navigation3-ui`, `navigation3-runtime`) |
| **Networking & Data** | OkHttp `4.12.0`, Kotlinx Serialization JSON `1.8.1` |
| **Image Loading** | Coil Compose `2.7.0` with tuned disk/memory caching |
| **Media & Background** | `MediaSession`, `ForegroundService` (`mediaPlayback`), Picture-in-Picture, `WebView` YouTube IFrame Bridge |
| **Graphics** | `GraphicsLayer`, `RenderEffect` (`BlurEffect`), pre-baked `ImageBitmap` backdrop |
| **Min / Target SDK** | `minSdk = 26` (Android 8.0) · `targetSdk = 36` |

---

## 🚀 Build & Install

### Prerequisites
- Android Studio (with AGP `9.0.1` support) or JDK 17 + Android SDK Platform 36
- Android device or emulator running Android 8.0+ (API 26+)

### Build from CLI

```bash
# Clone the repository
git clone https://github.com/Kalpeshw777/HackerTube.git
cd HackerTube

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build R8-minified Release APK
./gradlew assembleRelease
```

On Windows PowerShell:
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
```

Generated APKs are placed in:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

---

## 📁 Project Structure

```text
app/src/main/kotlin/org/hackertube/app/
├── HackerTubeApplication.kt      # OkHttp, Coil ImageLoader, GPU tier detection
├── MainActivity.kt               # 120Hz display mode selection, PiP, deep links
├── Navigation.kt                 # Navigation 3 routes, HorizontalPager, LiquidBottomNavBar
├── data/
│   ├── HackerTubeRepository.kt   # Feed, lists, playlists, and local state coordinator
│   ├── local/LocalLibraryStore.kt# On-device JSON persistence & backup/restore
│   ├── model/Models.kt           # Serializable models & app settings
│   └── network/HackerTubeApi.kt  # hackertube.org REST client
├── player/
│   ├── BackgroundPlaybackService.kt # Foreground MediaSession + lock-screen controls
│   └── PlayerController.kt       # Playback queue, PiP & lock-screen state machine
└── ui/
    ├── theme/LiquidGlass.kt      # iPhone Liquid Glass shaders, blur & spring modifiers
    ├── home/, explore/, playlists/, library/, browse/, search/, settings/
    ├── player/YouTubePlayerWebView.kt
    └── watch/PersistentPlayerOverlay.kt
```

---

## 🤝 Contributing

Contributions, bug reports, and feature ideas are welcome! Check out [CONTRIBUTING.md](CONTRIBUTING.md) and open an issue or pull request.

---

## ⭐ Support the Project

If **HackerTube** helps you discover great talks or learn faster, consider giving this repo a **Star ⭐** — it helps more builders, founders, engineers, and creators find it!

<div align="center">
  <sub>Built with Kotlin & Jetpack Compose · Licensed under <a href="LICENSE">MIT</a></sub>
</div>
