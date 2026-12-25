<div align="center">

<br/>

<img src="assets/logo.png?v=1.2.0" alt="SurByte app icon" width="160" />

# SurByte

### Aesthetic Open-Source Music Player

<br/>

[![Latest release](https://img.shields.io/github/v/release/princedev4/SurByte?style=for-the-badge&labelColor=0d1117)](https://github.com/princedev4/SurByte/releases)
[![License](https://img.shields.io/github/license/princedev4/SurByte?style=for-the-badge&labelColor=0d1117)](https://github.com/princedev4/SurByte/blob/main/LICENSE)
[![CI](https://img.shields.io/github/actions/workflow/status/princedev4/SurByte/ci.yml?style=for-the-badge&label=build&labelColor=0d1117)](https://github.com/princedev4/SurByte/actions)
[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20iOS%20(Mobile--First)-38bdf8?style=for-the-badge&labelColor=0d1117)](#download)

<br/>

[**Download**](#download) · [**Features**](#features) · [**Run Locally**](#run-locally) · [**Roadmap**](#roadmap) · [**Contributing**](#contributing)

<br/>

</div>

> [!IMPORTANT]
> **SurByte** is distributed exclusively from **[github.com/princedev4/SurByte](https://github.com/princedev4/SurByte)**. It respects artist rights and only uses free, open public APIs (**Audius** & **LRCLIB**) plus your own local audio files.

---

<div align="center">

<img src="assets/surbyte-banner.svg?v=1.2.0" alt="SurByte banner" width="100%" />

<h1><a id="features"></a>Features</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback
- **Online Music Catalog** — Stream trending, **Phonk**, **Brazilian Phonk**, **Hindi**, **Bollywood**, **Punjabi**, and **All-Time Legends** via the free, open **Audius API**, with **27 genres**, **12 mood cards**, and **Load More** pagination.
- **Official YouTube Music Shortcut** — One-tap **"Open in YouTube Music"** buttons from Search and Now Playing (ToS-compliant, launches the official YouTube Music app/web).
- **Smooth Crossfade** — Adjustable **0–12s** fade between tracks.
- **Background Playback** — Foreground media session & lock-screen metadata support (`expo-audio`).
- **Smart Queue Manager** — Jump to any track, move upcoming tracks up/down, remove items, or clear Up Next.
- **Persistent Library** — Favorites, custom playlists, local imports, recent searches, and listening history saved via `AsyncStorage`.

    </td>
    <td width="50%" valign="top">

#### Experience
- **Dynamic Artwork-Driven Theming** — Accent highlights, ambient gradients, and glowing orbs adapt to every track.
- **Frosted-Glass UI** — Translucent mini-player and bottom tab dock with smooth bottom fade scrim.
- **Motion Canvas** — Subtle breathing ambient color canvas behind the album artwork while playing.
- **Apple-Style Synced Lyrics** — Smooth animated active line highlight, depth dimming, auto-scroll, and tap-to-seek powered by **LRCLIB**.

    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">

#### Controls & Tweaks
- **Volume & Mute Controls** — Compact Now Playing volume slider + dedicated Audio panel volume card.
- **Playback Speed (0.5×–2.0×)** — With optional vocal pitch preservation.
- **Sleep Timer** — Fixed presets (`10m`, `15m`, `30m`, `60m`) **or "End of track"** mode.
- **Sound Profiles (5-band EQ UI)** — `Flat`, `Bass Boost`, `Vocal`, `Electronic`, `Acoustic`, and `Treble Air` visual curves.
- **Stats for Nerds** — Live source, format, playback rate, pitch lock, crossfade, volume, duration, and track ID.

    </td>
    <td width="50%" valign="top">

#### Open Source & Privacy
- **100% Open Source (MIT)** — Clean TypeScript + React Native + Expo codebase.
- **No Unnecessary Permissions** — Microphone/recording permissions are explicitly disabled.
- **No Tracking or Ads** — Zero analytics SDKs, zero ads, no account login required.
- **Mobile-First Architecture** — Built specifically for Android & iOS phones (Desktop support planned on the roadmap).

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="download"></a>Download</h1>

<p>Official builds and source releases are published <strong>only</strong> on this GitHub repository:</p>

[![Download SurByte APK](https://img.shields.io/badge/Download%20APK-SurByte%20v1.3.1-ff334b?style=for-the-badge&logo=android&labelColor=0d1117)](https://github.com/princedev4/SurByte/releases/download/v1.3.1/SurByte-v1.3.1.apk)

<br/>

[View all releases](https://github.com/princedev4/SurByte/releases/latest) · **Android `arm64-v8a + armeabi-v7a`** · Signed with **v1 + v2 + v3** schemes. Install directly by enabling *"Install unknown apps"* in your Android settings.

</div>

---

## <a id="run-locally"></a>Run Locally

```bash
# 1. Clone directly from GitHub
git clone https://github.com/princedev4/SurByte.git
cd SurByte

# 2. Install dependencies
npm install

# 3. Start on mobile (Expo Go QR code)
npx expo start

# Or launch the live web preview
npx expo start --web
```

> On Windows PowerShell with restricted script policies, use `npm.cmd` and `npx.cmd`.

---

## <a id="roadmap"></a>Roadmap

- [x] Frosted-glass UI, dynamic artwork colors, and breathing Motion Canvas
- [x] Audius legal streaming + local MP3/FLAC/M4A import in one unified queue
- [x] Animated time-synced lyrics with tap-to-seek (`LRCLIB`)
- [x] Crossfade (0–12s), playback speed, volume/mute, sleep timer (`End of track`), and Stats for Nerds
- [x] Persistent favorites, playlists, history, and search
- [x] Dedicated **Explore** tab (This Week / Month / All-Time charts, Moods & Vibes, Genres, Play All / Shuffle)
- [x] Full BitChord-style **Settings** (AMOLED pure black, Wi-Fi/Mobile quality prefs, Crossfade, EQ, Lyrics size, Compact rows, Stats toggle, Reset, Library stats)
- [x] Signed/installable Android APK releases via GitHub Actions & GitHub Releases (`SurByte-v1.3.1.apk`)
- [ ] Hardware 5-band DSP Equalizer & bit-perfect USB DAC output (native Kotlin Media3 module)
- [x] In-app GitHub Releases auto-updater (check & direct APK download right inside **SurByte**)
- [ ] Dedicated Desktop build (Electron / Tauri)

---

## <a id="contributing"></a>Contributing

Contributions, issues, and feature requests are welcome! Read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a Pull Request.

## License

Open source under the [MIT License](LICENSE) — © 2026 **Prince (`princedev4`)**.
