<div align="center">

  <img src="./assets/NimbleTune.png" width="160" height="160" alt="NimbleTune Logo" style="border-radius: 22%">

  <h1>NimbleTune</h1>

  <p align="center">
    <strong>Redefining the YouTube Music &amp; Local Audio Experience on Android.</strong>
    <br />
    <em>High-performance, privacy-focused, and crafted with Fresnel Liquid Glass, Apple Music-inspired studio controls, and rich audio precision.</em>
  </p>

  <p align="center">
    <a href="#features"><b>Features</b></a> •
    <a href="#screenshots"><b>Showcase</b></a> •
    <a href="#download-now"><b>Download</b></a> •
    <a href="#building"><b>Build</b></a> •
    <a href="#faq"><b>FAQ</b></a> •
    <a href="https://github.com/gumlaybeg/NimbleTune/issues/new/choose"><b>Support</b></a>
  </p>

  <div align="center">
    <img src="https://img.shields.io/github/v/release/gumlaybeg/NimbleTune?style=for-the-badge&color=6366f1&labelColor=1e1e2e&logo=github" alt="Latest Version" />
    <img src="https://img.shields.io/github/downloads/gumlaybeg/NimbleTune/total?style=for-the-badge&color=6366f1&labelColor=1e1e2e&logo=github" alt="Downloads" />
    <img src="https://img.shields.io/github/stars/gumlaybeg/NimbleTune?style=for-the-badge&color=6366f1&labelColor=1e1e2e&logo=github" alt="Stars" />
    <img src="https://img.shields.io/github/license/gumlaybeg/NimbleTune?style=for-the-badge&color=6366f1&labelColor=1e1e2e" alt="License" />
    <img src="https://img.shields.io/badge/Architecture-MVVM-6366f1?style=for-the-badge&labelColor=1e1e2e&logo=kotlin" alt="MVVM Architecture" />
    <img src="https://img.shields.io/badge/Language-Kotlin-7f52ff?style=for-the-badge&logo=kotlin&color=6366f1&labelColor=1e1e2e" alt="Kotlin Language" />
    <img src="https://img.shields.io/badge/Toolkit-Jetpack_Compose-4285f4?style=for-the-badge&logo=jetpack-compose&color=6366f1&labelColor=1e1e2e" alt="Jetpack Compose Toolkit" />
    <img src="https://img.shields.io/badge/Design-Fresnel_Liquid_Glass-000000?style=for-the-badge&logo=material-design&color=6366f1&labelColor=1e1e2e" alt="Fresnel Liquid Glass Design" />
  </div>

</div>

<hr />

**NimbleTune** isn’t just another generic YouTube Music wrapper. It’s a fast, custom-engineered Apple Music-inspired music and video player built with Kotlin, Jetpack Compose, and **Fresnel** liquid glass—uniting ad-free YouTube Music streaming, fullscreen video playback, local lossless audio scanning, word-synced live lyrics, and a clean, distraction-free interface.

---

> [!IMPORTANT]  
> **Geographic Availability:** If YouTube Music is not supported in your region, a VPN or proxy set to a supported region is required for initial data fetching.

---

<a id="screenshots"></a>
## 📸 Showcase

<div align="center">

<img src="./assets/1.png" alt="Home &amp; Discovery" width="30%" />
<img src="./assets/2.png" alt="Now Playing" width="30%" />
<img src="./assets/3.png" alt="Live Synced Lyrics" width="30%" />
<img src="./assets/4.png" alt="Library &amp; Queues" width="30%" />
<img src="./assets/5.png" alt="Artist View" width="30%" />
<img src="./assets/6.png" alt="Album View" width="30%" />
<img src="./assets/7.png" alt="Appearance &amp; Theme Studio" width="30%" />
<img src="./assets/8.png" alt="Audio Settings" width="30%" />
<img src="./assets/9.png" alt="Music Recognition" width="30%" />
<img src="./assets/10.png" alt="Trending Charts" width="30%" />

</div>

---

<a id="features"></a>
## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🎵 Streaming &amp; Video Playback</h3>
      <ul>
        <li><b>YouTube Music Without Ads:</b> Stream songs, albums, mixes, playlists, and music videos in the background.</li>
        <li><b>Fullscreen Video Mode:</b> Seamlessly toggle between audio-only and video streams with landscape, fit/fill/zoom scaling, lock mode, speed controls, and gesture seeking.</li>
        <li><b>Multi-Client Engine:</b> Configurable YouTube playback clients with automatic fallback and live Nerd Stats telemetry.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎛️ Studio Player &amp; Fresnel Liquid Glass UI</h3>
      <ul>
        <li><b>Studio Now Playing &amp; Pill Mini-Player:</b> Unified full-bleed Studio player with expanding capsule scrubbers, inline lyrics &amp; reorderable queues, live audio output switching, and a floating glass pill mini-player.</li>
        <li><b>Fresnel Design System:</b> Apple Music-inspired liquid-glass surfaces, continuous-corner sheets, damped spring sliders, cascading menus, custom text selection loupe, and AMOLED pure-black mode.</li>
        <li><b>Landscape &amp; Tablet Ready:</b> Dedicated two-column landscape player layout.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎤 Live Word-Synced Lyrics</h3>
      <ul>
        <li><b>Multi-Provider Priority:</b> Fetch synchronized lyrics from Paxsenix (word-synced), YouLyPlus (syllable-synced), LrcLib, and Kugou with customizable provider priority.</li>
        <li><b>Expressive Animations &amp; Typography:</b> Apple-style word progress, 3-dot breathing instrumental interval indicators, selectable System/Roboto/Inter (SF Pro-matched tracking) fonts, romanization display, and tap-to-seek timing.</li>
        <li><b>Local LRC Support:</b> Read embedded or local <code>.lrc</code> files alongside online lyrics.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎧 Audiophile Playback &amp; Export</h3>
      <ul>
        <li><b>Gapless &amp; Crossfade:</b> Seamless pre-buffered transitions and configurable crossfade durations.</li>
        <li><b>Audio Fine-Tuning:</b> Loudness normalization, skip silence, tempo &amp; pitch shifting, and hardware audio offload.</li>
        <li><b>Background Audio Export:</b> Export songs directly to <code>Music/NimbleTune</code> as MP4/M4A/AAC/Opus at your chosen quality, plus offline caching.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📂 Local Library &amp; Account Sync</h3>
      <ul>
        <li><b>TagLib Local Scanner:</b> Fast, accurate metadata extraction with folder whitelists/exclusions and unified queues mixing local + streamed tracks.</li>
        <li><b>YouTube Music Sync:</b> Sign in securely to sync liked songs, albums, playlists, subscriptions, and history.</li>
        <li><b>Multiple Persistent Queues:</b> Switch between saved queues cleanly across restarts.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔎 Discovery &amp; Utilities</h3>
      <ul>
        <li><b>Music Recognition:</b> Identify nearby tracks, sung lyrics, or hummed melodies right from the app.</li>
        <li><b>Trending Charts:</b> Browse regional Apple Music top charting songs &amp; artists and resolve instant playback.</li>
        <li><b>Android Auto &amp; Diagnostics:</b> Full Android Auto media browsing and built-in runtime debug &amp; crash logs viewer.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a id="download-now"></a>
## 📥 Download Now

Get the latest signed builds (`arm64`, `armeabi-v7a`, `x86_64`, or `universal`) directly from GitHub Releases:

<div align="center">
  <a href="https://github.com/gumlaybeg/NimbleTune/releases/latest">
    <img src="./assets/badge_github.png" alt="Get it on GitHub" height="72" />
  </a>
</div>

- Browse version history and changelogs in [RELEASE_NOTES.md](./RELEASE_NOTES.md) or on the [Releases page](https://github.com/gumlaybeg/NimbleTune/releases).

---

<a id="building"></a>
## 🛠️ Building from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/gumlaybeg/NimbleTune.git
   cd NimbleTune
   ```
2. Open the project in Android Studio (JDK 17+ / Android SDK 35) or build via Gradle:
   ```bash
   ./gradlew assembleRelease
   ```
3. To support FFMpeg local metadata extraction, optional external codecs/extractors can be configured under **Settings → Local media**.

---

<a id="faq"></a>
## ❓ FAQ

### Q: How do I scrobble music to Last.fm, LibreFM, or ListenBrainz?
NimbleTune works with system media session scrobblers. [Pano Scrobbler](https://play.google.com/store/apps/details?id=com.arn.scrobble) is recommended.

### Q: Why isn't NimbleTune showing up in Android Auto?
1. Open **Android Auto** settings on your phone and tap the version number at the bottom multiple times to unlock developer mode.
2. Open the top-right overflow menu (`⋮`) → **Developer settings**.
3. Enable **Unknown sources**.

### Q: Where do exported audio files go?
Exported tracks are saved directly via MediaStore to `Music/NimbleTune` on your device with proper artist, album, and container metadata.

---

## 🙏 Attribution

- **[z-huang/InnerTune](https://github.com/z-huang/InnerTune)** — For providing the foundational open-source codebase.
- **[MetrolistGroup/innertubex](https://github.com/MetrolistGroup/innertubex)** — For the modern YouTube Music InnerTube extraction, SABR streaming, and cipher solving architecture.
- **[neoruaa/Glasmio](https://github.com/neoruaa/Glasmio)** — For the original Apple-style glass UI primitives, damped spring physics, text selection loupe, and cascading menus adapted into NimbleTune's **Fresnel** UI system.
- **[kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord)** — For UI design inspiration.
- **[OuterTune](https://github.com/OuterTune/OuterTune)** — For architectural inspiration on local media scanning, multi-queues, and player ergonomics.
- **[Musicolet](https://play.google.com/store/apps/details?id=in.krosbits.musicolet)** — For inspiration on getting local playback right.

---

## ⚖️ Disclaimer &amp; License

This project and its contents are not affiliated with, funded, authorized, endorsed by, or in any way associated with YouTube, Google LLC, Apple Inc., or any of their affiliates and subsidiaries. All trademarks and copyrights belong to their respective owners.

Licensed under the [GPL-3.0 License](./LICENSE).
