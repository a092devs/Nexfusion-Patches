<div align="center">
  <img src="assets/icon.png" width="128" height="128" alt="Nexfusion-Patches Logo" />
  <h1>Nexfusion-Patches</h1>
  <p><strong>Modular runtime bytecode patch bundles (.nxb) for NexFusion and LSPosed.</strong></p>
  <p>
    <a href="https://github.com/a092devs/Nexfusion-Patches/releases"><img src="https://img.shields.io/github/v/release/a092devs/Nexfusion-Patches?style=flat&color=1f6feb&labelColor=21262d&logo=github&label=Release" alt="Latest Release" /></a>
    <img src="https://img.shields.io/badge/Format-.nxb%20(Signed%20APK)-8957e5?style=flat&labelColor=21262d" alt="Format: .nxb" />
    <img src="https://img.shields.io/badge/LSPosed-API%20101%2F102-8957e5?style=flat&labelColor=21262d" alt="LSPosed API 101/102" />
    <img src="https://img.shields.io/badge/Targets-9%20Applications-238636?style=flat&labelColor=21262d" alt="Targets: 9 Applications" />
    <img src="https://img.shields.io/badge/Icon-Hardware%20Silicon%20Matrix-1f6feb?style=flat&labelColor=21262d" alt="Hardware Silicon Matrix" />
    <a href="https://t.me/NexFusion"><img src="https://img.shields.io/badge/Telegram%20Channel-@NexFusion-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Channel" /></a>
    <a href="https://t.me/a092devs"><img src="https://img.shields.io/badge/Telegram-@a092devs-2f81f7?style=flat&labelColor=21262d&logo=telegram&logoColor=white" alt="Telegram Support" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-d29922?style=flat&labelColor=21262d" alt="GPL-3.0" /></a>
    <a href="https://scorecard.dev/viewer/?uri=github.com/a092devs/Nexfusion-Patches"><img src="https://api.scorecard.dev/projects/github.com/a092devs/Nexfusion-Patches/badge" alt="OpenSSF Scorecard" /></a>
  </p>
  <p>
    <a href="#-getting-started">🚀 Getting Started</a> •
    <a href="#-core-architecture--design">⚡ Architecture</a> •
    <a href="#-bundle-structure--contract">📦 Bundle Contract</a> •
    <a href="#-curated-patch-bundles--supported-applications">🧩 Supported Apps</a> •
    <a href="#-building-from-source">🛠️ Building</a>
  </p>
</div>

---

## 📖 Overview

**Nexfusion-Patches** provides modular runtime bytecode patches packaged into `.nxb` bundles for the [NexFusion](https://github.com/a092devs/NexFusion) root + LSPosed manager ecosystem.

Unlike traditional patching tools that decompile, modify, re-sign, and reinstall target APKs, **NexFusion patches execute entirely in-memory at process startup**:

- 🔒 **Zero APK Tampering:** Target applications remain official, unaltered on disk, and preserve their authentic Play Store signatures and Play Protect integrity.
- ⚡ **Dynamic DexKit Interception:** Obfuscated classes, methods, and fields are resolved at process startup via bytecode pattern analysis and string fingerprinting.
- 🛡️ **Fail-Safe Isolation:** Hooks execute with comprehensive `runCatching` safeguards, ensuring target apps remain stable and functional even if non-critical symbols change across updates.
- 📦 **Containerized `.nxb` Bundles:** Patches are packaged into signed `.nxb` APK containers loaded directly into process memory without requiring APK installation.

> [!IMPORTANT]
> - **Runtime-Only Architecture:** Patches run purely in-memory via LSPosed (API 101/102). Target APK files are never modified, re-signed, or repackaged.
> - **Trusted Sources:** Bytecode executes within target application processes. Always install patch bundles from trusted developers and verified repositories.
> - **Integrity Guarantee:** Banking, payment, and security-critical applications are deliberately excluded from patch targets.

---

## 🚀 Getting Started

1. **📥 Install NexFusion:** Download and install the manager from [NexFusion Releases](https://github.com/a092devs/NexFusion/releases).
2. **🛡️ Configure LSPosed:** Enable the **NexFusion** module in LSPosed and add your desired target applications to its scope.
3. **📦 Install Patch Bundles:** Open NexFusion → **Patches** tab. The official companion repository (`a092devs/Nexfusion-Patches`) is pre-configured; tap **Install** on `NexFusion Patches`.
4. **⚙️ Toggle Desired Patches:** Open the **Home** tab, tap any target application card, and enable your preferred runtime hooks.
5. **🔄 Apply & Restart:** Tap **Force Stop** or use the 1-tap **App Info** shortcut to restart the target application and let LSPosed attach the updated bytecode hooks.

---

## ⚡ Core Architecture & Design

<details>
<summary><b>1. 🔍 Feature Detection Over Hardcoded Offsets</b></summary>
<br>

Patches locate target bytecode dynamically using DexKit pattern analysis, opcodes, and string references rather than fragile hardcoded class names or method offsets. This ensures robust resilience across minor and major application updates.
</details>

<details>
<summary><b>2. 🛡️ Fault-Tolerant Hook Lifecycle</b></summary>
<br>

Every hook registration is isolated within safe runtime execution boundaries. If an obfuscated symbol cannot be resolved due to an unexpected upstream UI rewrite, only the specific affected feature degrades gracefully — preventing application crashes.
</details>

<details>
<summary><b>3. 🎯 Truthful Application Targets</b></summary>
<br>

Bundle entries explicitly declare verified application version ranges (`AppPatchInfo.targets`). NexFusion uses these declarations to drive honest compatibility badges and update indicators in the manager UI.
</details>

---

## 📦 Bundle Structure & Contract

<details>
<summary><b>View Bundle Specification & Manifest Contract</b></summary>
<br>

A `.nxb` file is a signed APK container loaded directly into process memory by NexFusion. The manager inspects the following `meta-data` entries from the bundle's `AndroidManifest.xml`:

| `meta-data` Key | Value Type | Description |
|---|---|---|
| `nexfusion.bundle.entry` | FQCN Class | Class implementing `io.github.a092devs.nexfusion.PatchBundle` (entry point) |
| `nexfusion.bundle.apiVersion` | Integer | Patcher API version the bundle was compiled against (e.g. `1`) |
| `nexfusion.bundle.author` | String | Bundle author displayed in the NexFusion manager |
| `nexfusion.bundle.description` | `@string` | String resource describing the bundle's capabilities |
| `nexfusion.bundle.compatibilitySeries` | String | Compatible manager compatibility series (e.g. `3.6`) |
| `nexfusion.bundle.minManagerVersion` | String | Minimum required manager version (e.g. `3.6.0`) |
| `nexfusion.bundle.maxManagerVersion` | String | Maximum supported manager version (or empty for forward compatibility) |

### Manifest Contract & Resource Isolation
- **Entry Point:** The entry class implements `io.github.a092devs.nexfusion.PatchBundle`, returning the list of supported applications (`AppPatchInfo`) and their verified versions.
- **Resource Partitioning:** Custom UI resources are assigned dedicated package IDs (`0x02`–`0x7e`, never the application ID `0x7f`) to prevent resource collision when multiple bundles hook into the same process.

</details>

---

## 🧩 Curated Patch Bundles & Supported Applications

### Curated Distributions

- **`Nexfusion-Patches`:** Unified community runtime patch distribution covering **9 supported application targets**:
  - 🎥 **Video & Audio:** YouTube, YouTube Music, Spotify
  - 💬 **Social Networks:** Reddit
  - 🛠️ **System, Productivity & Utilities:** Google Photos, Gboard, Gmail, Google App (Discover), Google Maps

---

### Supported Applications Matrix

<details>
<summary><b>🎥 Video, Audio & Streaming (3 Targets)</b> — <i>YouTube, YouTube Music, Spotify</i></summary>
<br>

| Application | Package Identifier | Key Patch Capabilities |
|---|---|---|
| **YouTube** | `com.google.android.youtube` | Remove video and feed ads, SponsorBlock integration, background playback, link sanitization, custom playback speeds & quality selector, swipe volume/brightness controls, layout component filtering, DeArrow title/thumbnail replacement, Litho node bypass, Shorts resuming & autoplay, Ambient mode, Miniplayer, PiP seek buttons, disable playlist autoplay, channel search fingerprint fix. |
| **YouTube Music** | `com.google.android.apps.youtube.music` | Background audio playback, audio ad removal, exclusive audio stream playback, hide upgrade buttons, suppress promotional banners, SoundProof AI blocker, Playlist tags, offline fullscreen player, mark downloaded songs, third-party lyrics enhancement. |
| **Spotify** | `com.spotify.music` | Disable ad breaks, mute audio ads, hide ad sections/views/upsells, hide Premium tab, show unavailable tracks, sanitize sharing links, fix third-party launcher widgets. |

</details>

<details>
<summary><b>💬 Social Networks (1 Target)</b> — <i>Reddit</i></summary>
<br>

| Application | Package Identifier | Key Patch Capabilities |
|---|---|---|
| **Reddit** | `com.reddit.frontpage` | Unlock local Premium UI perks (custom app icons, avatar styling, premium badges); block AutoMod comments at top of threads; feed and comment ad removal; start as guest mode; sanitize sharing URLs; suppress screenshot banner; transparent navigation bar; colorize comment indent lines; custom feed sorting; Redgifs audio unmuting. |

</details>

<details>
<summary><b>🛠️ System, Productivity & Utilities (5 Targets)</b> — <i>Google Photos, Google Maps, Gboard, Gmail, Google App (Discover)</i></summary>
<br>

| Application | Package Identifier | Key Patch Capabilities |
|---|---|---|
| **Google Photos** | `com.google.android.apps.photos` | Device spoofing for unlimited original-quality Google Photos cloud storage backup, DCIM folder backup control. |
| **Google Maps** | `com.google.android.apps.maps` | Sponsored pin and search ad suppression, high refresh rate unlock (90/120 Hz), telemetry blocking, hide AI clutter, AMOLED black theme. |
| **Gboard** | `com.google.android.inputmethod.latin` | AI Writing Tools & Flow mode, Rambler & Advanced Voice Typing, Scan text (Camera OCR), Sign-to-Text, Rounded keycaps & shapes, Google Sans Flex typography, Smart Compose, Grammar & spell checker chips, Quick/Magic/GenAI Emoji, Undo controls, Extended clipboard & screenshot chips, Split keyboard, Quick insert, Cursor trackpad, Keypress haptics, Terminal paste, Incognito controls, Developer options, Backup & Restore. |
| **Gmail** | `com.google.android.gm` | Suppress sponsored promotional and advertising cards in personal inboxes. |
| **Google App (Discover)** | `com.google.android.googlequicksearchbox` | Filter sponsored cards, shopping ads, and promotional content in the Discover feed. |

</details>

<details>
<summary><b>View Build Instructions & Bundle Assembly</b></summary>
<br>

### Prerequisites
- JDK 21 (Temurin or OpenJDK) or JDK 25 LTS
- Android SDK with API 37 platform tools (configured via `ANDROID_HOME` or `local.properties`)

### Build Commands
```bash
# Clone the repository
git clone https://github.com/a092devs/Nexfusion-Patches.git
cd Nexfusion-Patches

# Run unit tests across all bundles
./gradlew testDebugUnitTest

# Assemble all .nxb release bundles
./gradlew assembleBundle

# Assemble a specific bundle (e.g. NexFusion)
./gradlew :bundles:nexfusion:assembleBundle
```

The compiled bundles will be generated in `bundles/<bundle-name>/build/outputs/bundle/*.nxb`.

</details>

---

## 🌐 Discovery & Release Pipeline

<details>
<summary><b>View Discovery Specification & CI/CD Pipeline</b></summary>
<br>

NexFusion discovers bundles through **patch sources**. A source can be configured as:
- **GitHub Release Source:** A repository (`owner/repo`) whose latest release provides compiled `*.nxb` assets.
- **Direct Feed Source:** A JSON endpoint declaring bundle versions, download URLs, and metadata:
  ```json
  {
    "version": "4.2.4",
    "download_url": "https://github.com/a092devs/Nexfusion-Patches/releases/download/4.2.4/nexfusion-4.2.4.nxb",
    "description": "Unified community runtime patch bundle"
  }
  ```

Automated releases are published via [`.github/workflows/release.yml`](.github/workflows/release.yml) upon verified version declarations in `CHANGELOG.md`.

</details>

---

## 🤝 Contributing & Support

Contributions, bug reports, and feature requests are welcome!
- **Feedback & Feature Requests:** If you encounter issues or have feature requests, feel free to contact [@a092devs](https://t.me/a092devs) on Telegram.
- **Bug Reports & Pull Requests:** Ensure all unit tests pass prior to opening pull requests: `./gradlew testDebugUnitTest`
- All contributions must adhere to the runtime-only architecture (in-memory execution via LSPosed API 101/102, zero APK modification).
- Ensure target application stability by wrapping non-essential hooks in `runCatching` safeguards.

---

## 📜 Credits & Acknowledgments

<details>
<summary><b>View Upstream & Open-Source Acknowledgments</b></summary>
<br>

Nexfusion-Patches is developed and maintained by **a092devs**. We gratefully acknowledge the open-source projects, reverse engineers, and library authors whose research and tools empower our patch ecosystem:

| Project | Contribution |
|---|---|
| **[LSPosed](https://github.com/LSPosed/LSPosed)** | Core ART runtime hooking framework and official `libxposed` (API 101/102) |
| **[DexKit](https://luckypray.org/DexKit/en/)** | High-performance Dex bytecode pattern matching and opcode resolution |
| **[Morphe](https://morphe.software)** | Bytecode runtime hook patterns, fingerprint specifications, and shared utilities |
| **[ReVanced](https://revanced.app)** | Reverse engineering research, feature specifications, and community contributions |
| **[SysAdminDoc](https://github.com/SysAdminDoc)** | Stealth, ad-blocking, and media extraction hook specifications |
| **[Piko](https://github.com/crimera/piko)** | Runtime hook logic and downloader patterns |
| **[VenusIsJaded](https://github.com/VenusIsJaded/Venus-Patches)** | Privacy target tables and font styling |
| **[heyymichii](https://github.com/heyymichii/michii-patches)** | Share-link cleaning, direct navigation, and tracking removal |
| **[jkennethcarino](https://github.com/jkennethcarino/adobo)** | Screenshot-banner suppression, link sanitization, and UI hooks |
| **[gnadgnaoh](https://github.com/gnadgnaoh/SexAlloy)** | Inbox promotion and Discover feed ad filtering |
| **[Valenced](https://github.com/Valenced/valenced)** | Discord Valenced client mod, plugin/repository manager, Themes API, and native bridge architecture |

</details>

---

## 🌐 Translations

Patch names and descriptions are modularized into per-app XML files under `bundles/nexfusion/src/main/res/values/` (for example `youtube_patch_strings.xml`, `music_patch_strings.xml`, `reddit_patch_strings.xml`, `spotify_patch_strings.xml`, `common_patch_strings.xml`).

To submit a new language:
1. Copy the desired `<app>_patch_strings.xml` (and `strings.xml`) into `bundles/nexfusion/src/main/res/values-<lang>/`.
2. Translate the `<string>` values while keeping keys and format specifiers (`%s`, `%d`) unchanged.
3. Open a Pull Request — NexFusion automatically picks up the localized resources from the bundle.

---

## ⚠️ Disclaimer

This project is provided strictly for educational, research, and personal customization purposes. Modifying or hooking third-party applications at runtime may violate their Terms of Service and could result in unexpected behavior, account restrictions, or bans. **The author and contributors are not responsible or liable for any misuse, damage, data loss, or consequences resulting from the use of this software.** You use Nexfusion-Patches entirely at your own risk.

---

## ⚖️ License

Nexfusion-Patches is open-source software developed by **a092devs** and licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE). Third-party libraries, ported feature specifications, and upstream dependencies retain their respective licenses and attribution.
