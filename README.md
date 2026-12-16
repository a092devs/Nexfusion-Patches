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

## Links & Credits

- **Manager App:** [a092devs/NexFusion](https://github.com/a092devs/NexFusion)
- **Extras Bundle:** [a092devs/NexFusion-Extras](https://github.com/a092devs/NexFusion-Extras)
- **Telegram:** [@NexFusion](https://t.me/NexFusion) • [@a092devs](https://t.me/a092devs)
- **Upstream Credits:** [Morphe](https://morphe.software), [LSPosed](https://github.com/LSPosed/LSPosed), [DexKit](https://luckypray.org/DexKit/en/), [Valenced](https://github.com/Valenced/valenced)
- **License:** [GPL-3.0](LICENSE)
