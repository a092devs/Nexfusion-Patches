<div align="center">
  <img src="assets/icon.png" width="128" height="128" alt="Nexfusion-Patches Logo" />
  <h1>NexFusion Patches</h1>
  <p><strong>Core patch bundle for NexFusion covering YouTube, YouTube Music, Spotify, Reddit, and Google apps.</strong></p>
  <p>
    <a href="https://github.com/a092devs/Nexfusion-Patches/releases"><img src="https://img.shields.io/github/v/release/a092devs/Nexfusion-Patches?style=flat&color=1f6feb&labelColor=21262d&logo=github&label=Release" alt="Latest Release" /></a>
    <a href="https://github.com/a092devs/Nexfusion-Patches/releases"><img src="https://img.shields.io/github/downloads/a092devs/Nexfusion-Patches/total?style=flat&color=238636&labelColor=21262d&logo=github&label=Downloads" alt="Total Downloads" /></a>
    <img src="https://img.shields.io/badge/Targets-9%20Apps-238636?style=flat&labelColor=21262d" alt="Targets: 9 Apps" />
    <a href="https://t.me/NexFusion"><img src="https://img.shields.io/badge/Telegram%20Channel-@NexFusion-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Channel" /></a>
    <a href="https://t.me/a092devs"><img src="https://img.shields.io/badge/Telegram-@a092devs-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Support" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-d29922?style=flat&labelColor=21262d" alt="GPL-3.0" /></a>
  </p>
</div>

---

## What is this?

This is the official core patch bundle for **[NexFusion](https://github.com/a092devs/NexFusion)**.
You don't need to install files manually — **NexFusion** downloads and updates this bundle directly inside the app.

- **Keep official apps:** Your apps stay untouched and can still be updated from the Google Play Store.
- **Toggle features anytime:** Turn patches on or off whenever you like.
- **Easy updates:** Patch updates download straight inside NexFusion.

> **Requirements:** Android 8.1+ with **Root**, **LSPosed**, and **[NexFusion](https://github.com/a092devs/NexFusion/releases)** installed.

---

## How to Use

1. **Install NexFusion:** Download the latest APK from [NexFusion Releases](https://github.com/a092devs/NexFusion/releases) and install it.
2. **Enable in LSPosed:** Open LSPosed Manager → **Modules** → enable **NexFusion**, then check the apps you want to patch.
3. **Install Patch Bundle:** Open NexFusion → **Patches** tab → tap **Install** on **NexFusion Patches** (already listed by default).
4. **Pick Your Features:** Go to the **Home** tab, tap any app, and toggle the patches you want.
5. **Restart the App:** Tap **Force Stop** and reopen the app for changes to apply.

---

## Supported Apps

<details open>
<summary><b>Core Apps (9 Targets)</b> — <i>Gboard, Gmail, Google Discover, Google Maps, Google Photos, Reddit, Spotify, YouTube, YouTube Music</i></summary>
<br>

| App | Package | What's Included |
|---|---|---|
| **Gboard** | `com.google.android.inputmethod.latin` | Rounded keys, Google Sans Flex font, AI writing tools, voice typing, OCR scan, clipboard & emoji improvements |
| **Gmail** | `com.google.android.gm` | Hide promotional ad cards in your inbox |
| **Google (Discover)** | `com.google.android.googlequicksearchbox` | Hide sponsored cards and shopping ads |
| **Google Maps** | `com.google.android.apps.maps` | Hide sponsored pins/ads, unlock high refresh rate, AMOLED black theme |
| **Google Photos** | `com.google.android.apps.photos` | Unlimited original-quality backup spoofing |
| **Reddit** | `com.reddit.frontpage` | Hide ads, remove subreddit & profile NSFW warning dialogs, clean share links, Redgifs audio, custom feed sorting, separate search button |
| **Spotify** | `com.spotify.music` | Skip/mute ads, hide upsells and Premium tab, clean share links, show unavailable tracks |
| **YouTube** | `com.google.android.youtube` | Ad-free playback, SponsorBlock, background play, DeArrow, swipe controls, custom speed/quality, miniplayer, ambient mode, hide layout clutter |
| **YouTube Music** | `com.google.android.apps.youtube.music` | Ad-free audio, background play, lyrics, glass navigation bar, hide upgrade prompts |

</details>

---

## Building from Source

```bash
./gradlew :bundles:nexfusion:assembleBundle
```

Output `.nxb` bundle: `bundles/nexfusion/build/outputs/bundle/`

---

## Upstream Credits

<details>
<summary><b>View Upstream & Open-Source Credits</b> — <i>Frameworks & Ported App Sources</i></summary>
<br>

NexFusion Patches is built on top of open-source frameworks and GPL-3.0 patches ported from the community. We gratefully acknowledge every upstream project and contributor:

### Ported App Patches

| App(s) | Upstream Source |
|---|---|
| **Gboard** | [vortexnode/GboardSamsung](https://github.com/vortexnode/GboardSamsung) • [jasonwu1994/Gboard-patches](https://github.com/jasonwu1994/Gboard-patches) • [Akshayykadam/PixelBoard](https://github.com/Akshayykadam/PixelBoard) |
| **Gmail** | [MrxSiN/GmailHideAds](https://github.com/MrxSiN/GmailHideAds) • [gnadgnaoh/SexAlloy](https://github.com/gnadgnaoh/SexAlloy) |
| **Google (Discover)** | [hxreborn/discover-ads-filter](https://github.com/hxreborn/discover-ads-filter) • [gnadgnaoh/SexAlloy](https://github.com/gnadgnaoh/SexAlloy) |
| **Reddit** | [MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches) • [jkennethcarino/adobo](https://github.com/jkennethcarino/adobo) |
| **Spotify** | [2eno/2eno-patches](https://github.com/2eno/2eno-patches) • [ReVanced/revanced-patches](https://github.com/ReVanced/revanced-patches) • [sheerboy/Femify](https://github.com/sheerboy/Femify) • [yobreehs/yfimeF](https://github.com/yobreehs/yfimeF) |
| **YouTube & YouTube Music** | [MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches) • [ReVanced](https://revanced.app) |

### Frameworks & Core Libraries

- **[Morphe](https://morphe.software)** / **[MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches)** — Core YouTube, YouTube Music, and Reddit patch specifications, extensions, and shared utilities
- **[ReVanced](https://revanced.app)** — Reverse engineering research, feature specifications, and community contributions
- **[LSPosed](https://github.com/LSPosed/LSPosed)** — Core ART runtime hooking framework (`libxposed` API 101/102)
- **[DexKit](https://luckypray.org/DexKit/en/)** — High-performance DEX bytecode pattern matching and resolution

Additional attribution notices are preserved in [NOTICE](bundles/nexfusion/src/main/java/io/github/a092devs/nexfusion/nexfusion/NOTICE) and [NOTICE-piko](bundles/nexfusion/src/main/java/io/github/a092devs/nexfusion/nexfusion/NOTICE-piko). All ported components retain their GPL-3.0 licensing.

</details>

---

## Links

- **Manager App:** [a092devs/NexFusion](https://github.com/a092devs/NexFusion)
- **Extras Bundle:** [a092devs/NexFusion-Extras](https://github.com/a092devs/NexFusion-Extras)
- **Telegram:** [@NexFusion](https://t.me/NexFusion) • [@a092devs](https://t.me/a092devs)
- **License:** [GPL-3.0](LICENSE)
