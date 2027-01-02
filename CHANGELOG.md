# Changelog

All notable changes to the NexFusion patch bundles are documented here. Releases are dispatched
automatically on every push to `main` for the version of the first `X.Y.Z` section below when that
version has no release yet. The section matching the release tag becomes the release notes,
falling back to generated commit notes when no section exists. Android CI validates changes; the dedicated release workflow builds and publishes release
bundles after CI succeeds.

## 5.2.13

- **YouTube**
  - **Hide Shorts components:** Added settings to hide Shorts *New*, *Trending*, and *commission* labels
  - **Seekbar:** Added *Fullscreen thumb size* and *Seekbar color preset* settings, and restored missing feed thumbnail scrubbing previews
  - **Return YouTube Dislike:** Added *Hide dislikes in video action bar* setting and fixed dislike button covering the like count after liking with *Force RenderNext*
  - **Hide layout components:** Fixed *Hide Ask section* not hiding the Ask button inside the Learn panel
  - **Video action bar:** Fixed like icon disappearing or appearing empty with *Force RenderNext*
  - **Playback speed:** Fixed holding a side button on a Short triggering speed-up instead of the button action
  - **Playback buffer:** Fixed buffer size not being applied with MicroG stream spoofing
  - **Hide Shorts components:** Fixed *Hide Remix button* not hiding remix prompts above Short titles
  - **Background playback:** Fixed media notification missing video duration for some accounts
  - **Glass top bar & layout:** Fixed glass top bar staying stuck after scrolling and miniplayer staying small after restoring from a floating window
  - **RenderNext:** Fixed feed cards with background images getting cut off when titles span extra lines
- **Reddit**
  - **Appearance:** Added *Material Expressive* look settings
  - **Hide feed sections:** Added *Hide end of feed prompt* setting
  - **Hide Ask button:** Now hides the *Ask* tab in search results
  - **Navigation bar:** Kept toasts positioned above the floating navigation bar

## 5.2.12

- **YouTube**
  - **Audio casting:** Cast video audio to speakers at your selected playback speed
  - **Feed flyout menu:** Customize the order of feed video flyout menu items
  - **Queue:** Fixed same-title videos in a shelf replacing each other
  - **Video action bar:** Fixed Like icon missing on classic layouts with animated icons
- **Reddit**
  - **Settings:** Added live previews and more appearance options
  - **Search:** Added option to hide "For You" search suggestions
  - **Quick buttons:** Fixed actions when Open system share sheet is enabled
  - **Downloads:** Fixed resuming after media permission is granted

## 5.2.11

- **YouTube Music**
  - Fixed **Library** tab opening **Subscriptions** and added **Show Subscriptions button** toggle (off by default)
  - Fixed **Subscriptions** rendering as a separate tab before **Library** when enabled
  - Fixed **Subscriptions → All** server error (`400`)
  - Synced upstream **Downloads** and **Video information** fixes
- **YouTube**
  - Added **Show remaining time** setting in playback speed settings
  - Added **Hide Messages button** toggle in **Navigation bar** (`CHAT` icon fix)
  - Fixed download/PiP notifications opening the current video
  - Fixed hiding members-only shelves and Primetime "Try now" ads
- **Reddit**
  - Synced upstream **Customize search bar** updates

## 5.2.10

- **YouTube Music**
  - Fixed Library tab `There was a problem with the server [400]` error by enabling `SubscriptionsFeed`
  - Updated proto parsing and response bridging for R8-minified builds so the **Subscriptions** feed hooks cleanly

## 5.2.09

- **General & Stability**
  - Fixed a startup `ConcurrentModificationException` in `ElementProtoParserHookPatch` using thread-safe hook registration
- **YouTube** (`morphe-patches` `dev`)
  - **Comment search:** Ported **Comment search**, including searching highlighted comments and replies
  - **Navigation bar:** Show the account picture on the **You** button when moved to the toolbar
  - **Downloads:** Added *"Original language"* to the preferred download audio language setting
  - **Theme & Resources:** Look up theme colors/styles by name and optimize parallel localization generation
- **YouTube Music** (`morphe-patches` `dev`)
  - **Sonos Cast:** Fixed stereo pair speakers appearing in Cast targets when they cannot be cast to

## 5.2.08

- **YouTube Music**
  - Fixed false Navigation Bar back-callback error popup
- **YouTube**
  - Improved Glass Navigation Bar vertical centering and label alignment

## 5.2.07

- **General & Performance**
  - Smoothed runtime hooks across YouTube, YouTube Music, and Reddit for faster UI and better responsiveness
  - Fixed missing preference titles and summaries in YouTube and YouTube Music settings
  - Updated video quality and media session playback handling
- **YouTube** (`morphe-patches` `dev`)
  - Fixed Liquid Glass turning black after Shorts and duplicate tap outline
  - Fixed Shorts icon style on `21.45+` and push notification hiding
  - Fixed Join button hiding with RenderNext and Modern 3 miniplayer fade sync
  - Fixed 360p/playback issues with AV1 spoofing and stuck original titles
  - Prevented repeated background retries on failed requests
- **YouTube Music**
  - Added single/double Back gesture option to close the app from Home
  - Added landscape fullscreen lyrics and fixed live lyrics Back/tap behavior
  - Fixed Liquid Glass duplicate tap outline

## 5.2.04

- **YouTube** (`morphe-patches` `dev`)
  - Added an **Open channel** shortcut to the feed video menu
  - Added source language selection for **Yandex Voice Over Translation**
  - Disabled the **You** tab icon setting when the You button is in the toolbar
  - Removed non-YouTube **"Open by default"** links (`myaccount.google.com` and `oauth-redirect.googleusercontent.com`) from MicroG support

## 5.2.03

- **Safety & Stability**
  - **Safe Mode & Crash Recovery**: Detects repeated startup crashes, auto-undoes the last changed toggle, saves a working snapshot, and shows a dynamically themed recovery popup
- **YouTube** (`morphe-patches` `v2.9.0-dev.6`)
  - **SponsorBlock**: View and undo segment votes
  - **Liquid Glass**: Home feed top bar option
  - Fixed Create a Short / Upload with swapped Create button
- **YouTube Music**
  - Updated third-party lyrics options
- **Reddit**
  - Grouped appearance settings on one page

## 5.2.02

- **Upstream (`morphe-patches` `dev`)**: Merged latest upstream changes (`v2.9.0-dev.4`) and translations
- **YouTube**
  - Remember caption choices by channel

## 5.2.01

- **Upstream (`morphe-patches` `dev`)**: Merged latest upstream changes and fixes
- **YouTube**
  - Fix black screen for several seconds when opening the app offline
  - Fix Hide like count still appearing below the video title
  - Skip disabled restart-required patches at startup for faster launch, and remove the experimental label for `21.51.370` and earlier
- **YouTube Music**
  - Fix square dimming remaining over animated artwork during double-tap seek
  - Fix Subscriptions dot appearing too high in the glass navigation bar
  - Skip disabled restart-required patches at startup for faster launch, and remove the experimental label for `9.51.51` and earlier
- **Reddit**
  - Add **Feed follows swiped posts** to keep the feed on the last viewed post after swiping between posts
  - Fix community feeds not snapping when **Snap feed scrolling** is enabled
  - Skip disabled restart-required patches at startup for faster launch

## 5.2.00

- **YouTube**
  - Add per-element Glass Player Control Buttons settings (player buttons, miniplayer buttons, quick actions, SponsorBlock skip buttons, swipe overlay, seekbar heatmap, and edge toggle)
  - Fix casting ad-free playback on root mount installations
  - Fix Voice-over translation audio ducking, Hide like count in video description, and Video effects zoom on quality change

- **YouTube Music**
  - Update background playback notification setting hook

- **Reddit**
  - Fix copying text from posts and comments

- **Spotify**
  - Skip missing ad-section hooks gracefully instead of failing

## 5.1.91

- **YouTube (SponsorBlock)**: Added support for hiding downvoted segments.

## 5.1.90

- **Upstream (`morphe-patches` `v2.9.0-dev.3`)**: Synced latest upstream updates and translations.
- **YouTube**: Added **Uncensor thumbnails** and **Voice over translation**.
- **YouTube Music**: Removed the unsupported **Jam** toggle from Mod Settings.

## 5.1.89

- **YouTube**
  - Added copy post text, fullscreen post images, and toggles to hide "Your videos" in the account menu & subscribed channels bar.
  - Updated ambient mode, HDR video codecs, theme colors, RYD feed likes, and background playback metadata.
  - Fixed Shorts header hiding from feed, minimal miniplayer bounds, and client-side queue Previous/Next fallback.
- **YouTube Music**
  - Added upload date display and spectrogram toggle.
  - Updated playback speed, SoundProof, player menu items, lyrics, media session hooks, and Crossfade matching.
  - Removed duplicate ads preferences.
- **Gboard**
  - Upgraded Calculator with scientific expressions and suggestion-chip answers.
  - Added Rboard `.pack` theme import support alongside `.zip`.
  - Improved cursor trackpad mode, incognito toggle, and typing stats popup UI.
- **Reddit**
  - Updated glass navigation bar padding for custom feeds and communities.

## 5.1.88

- **YouTube**
  - Added glass and liquid glass styling to the snackbar and seek heatmap.
  - Fixed the miniplayer appearing behind system navigation buttons when the bar hides on scroll, and fixed touch freezes when opening a video during miniplayer dismissal.
  - Fixed **Unwatched videos** not filtering related videos.
  - Fixed notification text being replaced with video titles and breaking emojis when **Restore original titles** is enabled.
  - Fixed pages staying black while measuring shelves with many Shorts.
  - Replaced the **Liquid glass** settings dialog with a full settings screen and shared controls.
- **YouTube Music**
  - Restyled lyrics background & text appearance settings and the playback speed sheet.
- **Spotify (`9.2.10.3040`)**
  - Fixed `Hide ad sections` failing on R8-obfuscated builds and restored safer ad-view filtering to avoid hiding legitimate cards.
  - Updated `npvSectionsGetter` and `canBindAppWidgetPermissionMethod` fingerprints.

## 5.1.87

- **YouTube**
  - Added **Live stream calendar** under *General* to add upcoming live streams to your calendar when tapping *Notify me*, and remove them when turning the reminder off.
  - Added **Shorts 2× speed lock** (hold either side of a Short to play faster and slide down to lock the speed across Shorts).
  - Restored missing settings screens and options (including **DeArrow**, **Return YouTube Dislike**, and **SponsorBlock**).
  - Restored the toolbar **Search** icon and all 13 category menu icons in dark mode.
  - Fixed the **DeArrow** `SettingChange` pop-up error toast caused by outdated preference keys.
- **YouTube Music**
  - Fixed the glass miniplayer progress bar scaling and added the active Downloads button indicator in the glass navigation bar.
- **Gboard**
  - Fixed **Key Press Visual Effects** turning Google Translate black by using a transient `ViewOverlay` animation and skipping toolbar/header buttons.
- **Google Maps, Gmail, Google & Google Photos**
  - Added **AMOLED black** for **Gmail**, **Google (Discover)**, and **Google Photos**, and improved **Google Maps** dark surfaces, cards, sheets, and search bars.
- **Reddit**
  - Added experimental compatibility for `2026.52.0`.

## 5.1.86

- **Gboard**
  - Unified **NexFusion** settings inside Gboard (alphabetical, monochrome icon, search clear button).
  - Added **Rboard / Gboard `.zip` theme import [Beta]** with a device file browser.
  - Added **Sign Language Interpretation** (with full on-demand feature split flags), **Simple Calculator**, **Text Shortcuts**, **Typing Statistics**, **Custom Key Press Sounds**, **Key Press Visual Effects**, and **Smooth Suggestion Animations**.
  - Set **2D Mouse Trackpad Cursor** to off by default so spacebar swiping works normally.
- **Reddit**
  - Fixed Morphe **language selection** reverting to English.
  - Fixed Morphe settings crashes and **Glass Navigation Bar** log errors.
  - Guarded optional hooks for better compatibility on newer Reddit builds.
- **YouTube & YouTube Music**
  - Fixed blank YouTube Morphe settings screen after changing language.
  - Combined related switches into lists in YouTube / YT Music settings and fixed Music icon tint attributes.

## 5.1.85

- **YouTube**
  - Added **Translate comments**, **Hide Shorts Gemini/DM icons**, player icon tinting, custom text filters, and search bar cursor animation.
  - Fixed original titles with damaged emojis, liquid glass tab/player depth, auto feed refresh, background casting, regional captions, light-mode cards, missing avatars, community posts, show episodes, and hold gesture launcher.
- **YouTube Music**
  - Added **Live spectrogram**, **Show upload date**, **Translate comments**, and **Miniplayer top progress bar**.
  - Fixed Force 1080p downloads (AV1 fallback) and UPnP/Cast track sync.
- **Reddit**
  - Added **Auto captions** (on-device, Android 13+) and **Latest** start page option.

## 5.1.84

- **YouTube**
  - Fixed oversized buttons in the Shorts player (Clear Screen, Download, and View count play icon).
  - Added Channel Whitelist support.
  - Updated the navigation bar auto-hide behavior to match the latest upstream fixes.
  - Removed a broken Info Cards toggle that was no longer working.
- **YouTube & YouTube Music**
  - Added animated artwork and preview images for Discord Rich Presence.
  - Updated translations.
- **Reddit**
  - Enabled HD playback support for Redgifs videos.
- **Google Photos**
  - Improved compatibility for unlimited storage spoofing across more devices and Android versions.

## 5.1.83

- **Google Photos**
  - Fixed an issue on Android 17 devices where unlimited storage appeared enabled in the app, but uploaded photos and videos still consumed account storage.
- **YouTube (Liquid Glass)**
  - Fixed badges appearing blurred only over videos playing in the feed.
  - Improved readability of text on badges, the miniplayer, and the navigation bar over bright or busy backgrounds.
  - Fixed an issue where touching the navigation bar with a second finger could trigger another button while dragging.

## 5.1.82

- **YouTube**
  - Fixed channel headers not appearing when opening a channel link.
  - Fixed dislike counts not showing when "Hide like count" is turned on.
  - Fixed "Hide links preview" not hiding links on channel pages.

## 5.1.81

- **YouTube Music**
  - Fixed startup crash when using Apple Music animated artwork.
  - Added **Show view count** option to display song/video play counts before the Like button in the player.
  - Added **SponsorBlock skip notification duration** option and support for tapping the skip notification to undo a skip.
  - Fixed Return YouTube Dislike count alignment in the action bar.
  - Fixed missing **Spotify token** option under **Animated artwork → Sources** and preserved its summary text.
- **Settings**
  - Fixed dependent settings rows not appearing when constructing preference categories.

## 5.1.80

- **Reddit**
  - Added **Hide search bar logo** option to hide the Reddit logo in the Home and Post search bars.
  - Added `{title}` filename token support in **Download location** so downloaded media filenames can include the post title.
- **YouTube**
  - Added tap-and-hold on **Video bookmarks** to delete all bookmarks of a video.
  - Fixed **Hide Shorts components** so Join buttons, product stickers, info panels, and paid promotion labels are hidden with RenderNext.
  - Fixed **Hide layout components** so **Hide video labels** also hides the "Earns commission" label below videos.
  - Fixed **Hide Chat button** so it also hides the button in the Shorts player.
  - Fixed **Clear search when opened** so searches opened from search results are cleared properly.
  - Fixed **Picture-in-picture button** playback controls when picture-in-picture is turned off in YouTube settings.
  - Fixed **Shorts ambient mode** for videos shorter than the screen height.
- **YouTube & YouTube Music**
  - Fixed **Downloads** so files exported to documents are named by the video title instead of the video ID.

## 5.1.79

- **YouTube, YouTube Music & Reddit**
  - Simplified patch selection in NexFusion Manager to a single **Enable Morphe patches** toggle (enabled by default), while keeping all individual feature toggles inside each app's in-app Morphe Settings.
- **Reddit**
  - Added **Hide post menu button** option under feed layout customization.
  - Fixed **Remove subreddit dialog** NSFW warning bypass.
  - Fixed **Recently visited community limit** database cleanup support.

## 5.1.78

- **YouTube**
  - Added experimental support for YouTube `21.51.370`.
  - Added option to hide captions while dragging down in fullscreen.
- **YouTube Music**
  - Fixed unclickable Morphe settings options on `9.51.51` and added `SoundFx` support.
  - Fixed **Crossfade** fade duration when picking a track on a watch.
  - Fixed TTML romanization disappearing after lines without one, and prevented binary PetitLyrics line timings from showing as lyrics text.
  - Fixed Jam failures without a message not being displayed.
- **Reddit**
  - Removed bold and italic formatting from post text in the feed.
- **General**
  - Fixed an Android 10 crash when a screen reader reads a sortable list.
  - Merged latest upstream Morphe patch updates.

## 5.1.77

- **YouTube**
  - Added **Keep playlist panel position** option under Player settings to stop the playlist panel from jumping while browsing.
  - Added **Restore old playlist button** option under Player settings (YouTube 21.26+).
  - Added **Show full feed titles** option under Feed settings so video titles in the feed are no longer truncated.
  - Added **Disable double-tap seek pill** option (YouTube 21.30+).
  - Fixed **Force RenderNext** Ask panel suggestions being sent when tapped.
  - Fixed **Interface ambient colors** so feed bars stay tinted on light gray pages.
  - Fixed **Copy text** for auto-translated titles and Shorts with RenderNext.
  - Updated **Ambient mode** integration with latest upstream changes.
- **YouTube Music**
  - Added **Lyrics save format** option under Lyrics settings (when the copy button is enabled).
  - Fixed **Crossfade** equalizer error after quick skips and pauses.
- **Reddit**
  - Added **Hide pinned posts** patch to hide pinned posts in subreddit feeds.
  - Added **Recently visited community limit** patch to customize how many recently visited communities Reddit keeps.
- **Upstream Sync**
  - Synced with `MorpheApp/morphe-patches` `v2.8.0-dev.1`.

## 5.1.76

- **Spotify**
  - Removed blank/blacked-out ad placeholder spaces left behind in playlists (such as *Today's Biggest Hits*) when hiding ads.
- **YouTube**
  - Restored additional feed card styles in *Feed card layout*.
  - Fixed *Return YouTube Dislike* button spacing with RenderNext and classic player layout.
  - Fixed *Force RenderNext* playlist row rendering when drag handles are disabled.
  - Fixed *More videos* fullscreen overlay when *Disable layout updates* is off.
  - Fixed *Hide On-the-go menu* for Premium accounts and *Hide view count* in watch history and playlist panels.
  - Fixed *Downloads* tab selection when opened from the navigation bar.

## 5.1.75

- Signed release bundles consistently with the official release key so future updates verify without certificate mismatches.

## 5.1.74

- **YouTube**
  - Fixed replay behavior in Client-side queue, Save to playlist in Ghost mode, cold-start feed padding, Search exit animation, and memory usage when hiding Shorts.
  - Added support for overriding publisher caption styles while preserving shadow and outline effects.
- **YouTube Music**
  - Added **Gemini support for Android Auto** and fixed the Android Auto Premium screen appearing after Bluetooth connection.
- **Reddit**
  - Added **Navigation icon size** and reorganized the settings pages.

## 5.1.73

- **YouTube Music**
  - Fixed an issue with the **Crossfade** patch on newer YouTube Music versions.

## 5.1.72

- **Reddit**
  - Fixed a startup fingerprint error on Reddit `2026.50.0` and newer.
  - Reduced memory buildup during feed scrolling when using the Glass navigation bar.

## 5.1.71

- **YouTube**
  - Added TV DASH as a selectable video spoofing client and improved retry handling for stale website sessions.
  - Added experimental support for `21.50.524`.
- **YouTube Music**
  - Fixed a crash when opening Liked Music with manual song replacement enabled.
  - Added experimental support for `9.51.51`.
- **Reddit**
  - Added a **Change start page** option.

## 5.1.70

- **YouTube**
  - Fixed a playback crash when using the hold-to-speed gesture.
  - Fixed navigation bar button ordering so custom order applies properly after restarting the app.

## 5.1.69

- **YouTube**
  - **Navigation bar**: Added options to **clear the search box when opening search** and to **hide the account page Settings button**.
  - **Hide Shorts components**: Added an option to **hide the Shorts header**.
  - **Hide layout components**: Updated RenderNext channel card button filtering in search results.
  - **Upstream fixes**: Synced latest `morphe-patches` `dev` updates (removed unreliable experimental visionOS spoof clients, mapped generic `zh` captions to Simplified Chinese, and preserved feed badges on inline cards after Shorts).
- **YouTube Music**
  - **Hide layout components**: Added an option to **hide the floating Play button** in playlists.
  - **Upstream fixes**: Synced latest `morphe-patches` `dev` updates (honored custom navigation bar width when merged with the miniplayer, kept animated artwork playing while paused, hid double-tap overlays over Canvas, and updated translations).
- **Reddit**
  - **Hide media viewer components**: Prevented feed flicker when closing the media viewer.

## 5.1.68

- **YouTube**
  - **Force original audio**: Implemented `21.26+` (`forcedServerAdaptiveStreaming`) and `setEnabled()` hooks so every new video and Short resets back to the original (`.4`) audio track instead of remembering the previously selected dubbed/AI language.
  - **Hide layout components**: Added options to hide **course cards**, **playlist cards**, and **podcast cards** in Feed Shelves and updated playlist/mix card filtering.
  - **Upstream fixes**: Pulled latest `morphe-patches` `dev` updates (Return YouTube Dislike / Feed view count / Glass thumbnail badge redraws, Playback speed menu display, Incognito account switcher, Ambient colors on Messages page, Client/Premium queue from History, Channel whitelist 1x speed, Android 8/9 dark mode, and renaming the "Library" start page to "You").
- **YouTube Music**
  - **Playlist track tap**: Updated command builder support for replacement tracks (`patch_createReplacementTrackCommand`).
  - **Upstream fixes**: Pulled latest `morphe-patches` `dev` updates (Animated artwork background recovery, Apple Music player fade, Third-party lyrics glyph/HTML entity fixes, Custom branding header logo, Discord Rich Presence local tracks & custom activity name, and Toolbar overflow fixes).
- **Spotify**
  - **Compatibility**: Added support for Spotify `9.2.10.3040`.
  - **Hide ad sections & Hide ad views**: Added protobuf deserialization hooks (`HomeStructure`, `BrowseStructure`, `NpvScrollStructure`) and collapsed the Home `"Advertisement"` (`ad_tag`) banner/video card container.
- **Reddit**
  - **Keep media viewer in subreddit**: Updated request matching for Reddit `2026.50.0+`.
  - **Upstream fixes**: Rounded post cards AMOLED pure-black fix and Swipe posts recommended-post menu fix.
- **Cleanup**: Removed 29 unused internal declarations and fingerprints across YouTube, YouTube Music, Reddit, and Gboard.

## 5.1.67

- **YouTube**
  - **Comment search**: Replies to searched comments are now shown by their replied comment ID.
  - **Continue watching on startup**: Hid the restored miniplayer label while the startup animation view is visible.
  - **Feed card layout**: Fixed missing avatars on collaboration videos and missing live rings on live avatars in the classic layout.
  - **Navigation bar & Toolbar**: Reset the white toolbar settings icon after leaving Shorts.
  - **Feed video cards**: Restored feed badges immediately after a refresh and on Shorts in search results.

## 5.1.66

- **YouTube**
  - **Navigation bar**: Fixed navigation bar button touch detection in scaled floating windows.
  - **Downloads**: Fixed playlist **Download** button offlineability to include 4K / 1440p formats and support interface save calls.
  - **Glass thumbnail badges & Feed video actions**: Fixed thumbnail badge and action bar icon colors after watching Shorts, and fixed glass thumbnail duration badge backgrounds.
  - **Hide layout components**: Sanitized watch page video subtitles with RenderNext and disabled menu filters that find no items.
  - **Disable auto feed refresh & Comment search**: Fixed search back button behavior after returning from background, feed video card thumbnail buttons, restored miniplayer label visibility during startup animation, and comment search replies.
  - **Hold gesture, Swipe controls, Miniplayer & Fullscreen playlist panel**: Updated to match upstream improvements.
- **YouTube Music**
  - **Miniplayer**: Added an option to keep the miniplayer glass effect normal inside panels.
  - **Hide ads**: Filtered out the Smart Downloads promo banner in Your downloads.
  - **Glass menus & UI**: Fixed glass menu blur on Samsung devices in power-saving mode, along with **Navigation bar**, **Apple Music artwork**, **Hide flyout menu components**, and **Enable debugging** updates.
- **Reddit**
  - **Glass navigation bar**: Added `graphicsLayer` modifier support.

## 5.1.65

- **YouTube**
  - **Glass menus**: Account switcher on the **You** tab now renders as glass in the dark theme, and glass dialogs keep their window background margins.
  - **Miniplayer**: Buttons of the glass minimal miniplayer (type 2) now render as glass.
  - **Hide layout components**: View-count filtering now works for horizontal shelves rendered with RenderNext.
  - **Theme**: Replaced transparent tabs bar fallback with the theme background color.
  - **Settings**: Fixed missing titles on the account menu filter screen, player flyout menu screen, and glass menus opacity setting, and removed an obsolete debug toggle.
- **YouTube Music**
  - **Settings**: Fixed the missing title on the glass menus opacity setting.

## 5.1.64

- **YouTube**
  - **Glass player control buttons**: Improved video blur behind player control buttons when window blur is unavailable, and added frosted glass styling to **SponsorBlock** skip buttons.
  - **Hide ads & Keyword content filter**: Improved filtering for Premium shelves, Primetime movies, and keyword shelves/posts.
  - **Interface ambient colors**: Fixed feed cards displaying properly in the light theme.

## 5.1.63

- **YouTube**
  - Fixed missing **Appearance** and **General** section headers and setting titles in **SponsorBlock** settings.
  - Fixed the missing title on the **Navigation bar** glass opacity setting.
  - Removed an obsolete **Shorts** live preview setting entry.
- **YouTube Music**
  - Fixed the missing title and summary on the **Video effects** menu toggle.
  - Added the title and summary for the **Sonos cast** toggle in settings.

## 5.1.62

- **Google Maps**
  - Added **Spoof Play Store installer** to spoof the installer package to Google Play Store.
  - Added **Double-back to exit** to require pressing Back twice within two seconds on the main Maps screen.
  - Added **Immersive fullscreen mode** to hide system status and navigation bars for a larger map viewport.
  - Added **Night-vision tint** to apply a subtle warm amber night-driving overlay in low-light conditions.
  - Added **Suppress Live Update notifications** to filter promotional Live Update notifications while preserving active turn-by-turn navigation notifications.
  - Added **Navigation audio media routing** to route navigation voice guidance through the media audio stream.

## 5.1.61

- **YouTube**
  - Added **Glass player control buttons** with preset tints, custom color, and tint intensity controls.
  - Added **Hide player overlay buttons** with individual button toggles and background opacity controls.
  - Added **Hold gesture** for tap-and-hold speed control, swipe-to-adjust speed, lock, and quick launcher actions.
  - Added **Replay slower button**, **Reverse playlist autoplay**, **Return YouTube Username**, **Shorts action buttons**, and **Fix media session stop**.
  - Updated **DeArrow** (enabled by default with account preferences and Glide thumbnail reload support) and **Copy video link** (Shorts flyout support).
  - Updated **Hide layout components**, **Navigation bar**, **Ambient mode**, **Enable debugging**, **Downloads**, **Swipe controls**, **Auto captions**, **SponsorBlock**, **Video effects**, and playback speed patches.
- **YouTube Music**
  - Added **Share music service links** to convert and share music links across services.
  - Updated **Navigation bar** (full-width/round styles, toolbar settings, glass miniplayer), **Lyrics**, **Video effects**, and **Apple Music artwork** patches.
- **Google Maps**
  - Updated Google Maps patches and compatibility.

## 5.1.60

- **YouTube**
  - Synced latest upstream patches and fixes, including **Show search button in toolbar**.
- **YouTube Music**
  - Added **Smart Loudness** normalization support and synced latest upstream fixes.
- **Reddit**
  - Synced latest upstream fixes to resolve crashes.
- **Compatibility**
  - Updated supported app targets, including **Gboard** and other upstream targets.

## 5.1.59

- **YouTube Music**
  - Fixed a crash (`SIGSEGV` stack overflow) in **Enable forced miniplayer** caused by hooking `Boolean.booleanValue()` inside LSPosed.

## 5.1.58

- **General**
  - Added recommended and supported target versions for YouTube, YouTube Music, Reddit, Google Photos, Gboard, Google Maps, and Spotify.
  - Added per-app **Force system language** patch for YouTube, YouTube Music, and Reddit.
- **YouTube**
  - Merged latest upstream Morphe dev fixes and added the **Anonymize DeArrow usage** option.
  - Fixed a live stream and GL video rendering crash (`SIGILL`) in **Video effects**.
  - Fixed **Video effects** reporting *"Video ID is unavailable"* and improved **Mark as watched** / flyout menu hook stability.
  - Fixed **Player overlay opacity**, **Hide Shorts in Home feed**, **Floating microphone**, **YouTube Doodles**, **Search term thumbnails**, **Account menu**, **Shorts navigation bar**, and **Tap & Hold 2x speed**.
  - Fixed a `LicenseActivity.onCreate` startup crash and removed heavy global view hooks in **Hide ads** to improve launch speed.
- **YouTube Music**
  - Added the **Apple Music player** patch for edge-to-edge player artwork.
  - Removed the obsolete **Hide upgrade button** patch.
- **Reddit**
  - Fixed **Navigation bar presets** not responding to clicks.

## 5.1.57

- **Reddit**
    - **Sanitize sharing links**: Fixed `unknownErrorField` lookup failing on newer Reddit versions (such as `2026.49.0`).
- **YouTube**
    - **Hide layout components**: Fixed community posts in the feed not being hidden when RenderNext is enabled.
    - **Hide ads**: Fixed shelves in the You tab being hidden when **Hide YouTube Premium promotions** is enabled.
    - **Spoof video streams**: Improved diagnostic logging for unreadable SABR request bodies.
    - Updated Litho host touch and content-description hooks for upstream `ViewGroup` compatibility.
- **YouTube Music**
    - **Android Auto**: Improved Home loading, startup, and search behavior.
    - Updated Litho content-description hook for upstream `ViewGroup` compatibility.
- **Settings**
    - Fixed the search bar height on settings sub-pages being too tall.

## 5.1.56

- **YouTube Music**
    - **Navigation bar**: Fixed **Navigation buttons order** showing an empty list, wired the navigation Settings button tap/long-press actions, and fixed hiding top-bar buttons (such as Ask Music and Samples).
    - **Playlist track tap action**: Fixed the patch hooks so tapping a playlist or album track can play just that track or add it to the queue.
    - **Hide flyout menu components**: Added support for hiding the like/dislike buttons container in the flyout menu.
    - **SponsorBlock**: Added saving/updating segments when downloading tracks for offline playback.
    - **Scrobbling**: Added the ListenBrainz API URL option.
- **YouTube**
    - **Disable chapter skip double tap**: Fixed the patch hooks so disabling two-finger double-tap chapter skipping works properly.
    - **Navigation bar**: Improved compatibility when creating and converting navigation bar buttons, and added the option to hide the You button.
    - **SponsorBlock**: Added support for saving/removing segments on offline downloaded videos.
- **Reddit**
    - **Start as guest**: Added support for skipping forced login prompts on newer Reddit versions.
    - **Sanitize sharing links**: Added support for disabling short links on newer Reddit versions.
    - **Hide suspension banner**: Fixed the patch to follow its toggle setting instead of always hiding the banner.

## 5.1.55

- **YouTube Music**
    - **SponsorBlock**: Segments now show in the miniplayer progress bar and over the already-played portion of the seekbar.
    - **Glass Miniplayer**: Improved button alignment in the miniplayer.
    - **Third-party lyrics**: Fixed the SpicyLyrics provider name.
    - **Glass menus**: Fixed missing backgrounds on wide sheet buttons.
- **YouTube**
    - **Add to queue**: Fixed opening the native queue from the player overlay.
    - **Hide ads**: Fixed the You tab History shelf being hidden when showing a playlist with "Hide YouTube Premium promotions" enabled.
    - **AI channel filter**: Fixed the report dialog failing after leaving and returning to the app.
    - **Glass menus**: Fixed missing backgrounds on wide sheet buttons.
- **General**
    - Fixed Morphe dialogs failing or crashing when the app is left or recreated.

## 5.1.54

- **YouTube**
    - Fixed the **Hide search button** option in the top toolbar.
    - Updated **SponsorBlock** to use a single player button for voting and creating segments, and kept the skip button positioned above player controls on all screens.
    - Fixed **Ambient mode** Shorts status bar blending and **Hide status bar** height handling on YouTube `21.49+`.
    - Removed the deprecated `DisableRenderNextPatch` to match upstream changes.

## 5.1.53

- **YouTube**
    - Added an optional sleep timer button for the video player.
    - Fixed a crash that could happen while browsing certain screens.
    - Fixed the miniplayer not staying docked when resuming playback on startup.
    - Updated player button compatibility with the latest changes.
- **YouTube Music**
    - Added options to turn off background gradients in the player, Home tab, and playlist or album headers.
    - Added support for opening TIDAL links from other apps.
- **General**
    - Reduced unnecessary background work while browsing and switching tabs to make scrolling feel a bit smoother across YouTube, YouTube Music, and Reddit.
    - Added stricter checks when importing settings and better crash reporting.

## 5.1.52

- **YouTube**
    - Added an option to move and arrange player overlay buttons between the top and bottom of the player.
    - Fixed an empty gap appearing above the top bar when hiding the status bar, and removed the redundant layout fix setting.
    - Fixed several layout and visual bugs (Shorts status bar blending, search results ambient glow transition, channel-to-settings transparency, tinted icon state, watch-later duration badge positioning, and hiding members-only, movies, and Premium shelves).
    - Improved keyword filtering to also match channel handles on Home and Subscriptions, and improved Discord Rich Presence fallback when the Discord app isn't installed.
- **YouTube Music**
    - Added an option to customize the order of navigation bar buttons.
    - Added a playback speed and pitch menu option directly in the player menu and speed sheet.
    - Fixed Smart Downloads saving the next song's title on the previous song after skipping, and stopped Canvas from appearing on podcast episodes.
    - Minor third-party lyrics bug fixes.
- **Reddit**
    - Added a new option to hide Reddit's in-app toast popups (such as post saved or image downloaded messages).
- **General**
    - Unified the look and design across all dialogs and bottom sheets.

## 5.1.51

- **YouTube**
    - Fixed an error pop-up when using the smooth seekbar during video playback.
- **YouTube Music**
    - Fixed navigation bar button loading on newer app versions and improved share sheet compatibility.
- **Reddit**
    - Fixed a background error when filtering interactive posts in feeds.
- **General**
    - Improved stability when dismissing bottom sheets after a screen closes.

## 5.1.50

- **YouTube**
    - Fixed an issue where the smooth seekbar could repeatedly log errors during video playback.
- **YouTube Music**
    - Improved navigation bar compatibility on newer app versions.

## 5.1.49

- **YouTube**
    - Fixed a settings error popup caused by an outdated smooth seekbar option.
    - Fixed removing in-app downloaded videos when the download mode is changed.
    - Updated ambient colors, captions, and miniplayer rotation handling from upstream.
- **YouTube Music**
    - Added options to show the **Downloads** and **Settings** buttons in the navigation bar.
    - Updated compatibility for newer YouTube Music versions across Downloads, Skip silence, and Navigation bar.
    - Added support for importing TTML lyrics files, improved opening Lyrics when the button is scrolled off-screen, and fixed third-party lyrics mode persistence.
- **Reddit**
    - Added the **Navigation label size** option to adjust navigation bar label text size.
    - Fixed glass navigation bar initialization and static bar handling on the Inbox and You tabs.
    - Updated Private browsing mode to skip gracefully on newer Reddit versions where Anonymous Browsing was removed.

## 5.1.48

- **YouTube**
    - Fixed compatibility on newer YouTube versions for smooth seekbar animations and menu item hiding.
- **Reddit**
    - Fixed the glass navigation bar and floating search button so they hide and slide smoothly together while scrolling.
    - Fixed navigation rail background styling, back navigation handling, and improved overall scrolling smoothness (needs more work).

## 5.1.47

- **YouTube**
    - Fixed miniplayer playback tracking, smooth seekbar, playback buffer scaling, and contextual flyout menu compatibility.
- **YouTube Music**
    - Fixed video stream spoofing compatibility on newer YouTube Music versions with safer fallback handling.
- **Reddit**
    - Fixed crashes and repeated errors when filtering posts and loading media.
    - Improved glass navigation bar behavior, media viewer subreddit handling, and feature flag compatibility.

## 5.1.46

- **YouTube & YouTube Music**
    - Updated patches and fixes from upstream for newer app versions, including smooth seekbar, lyrics, and Sonos cast improvements.
- **Reddit**
    - Fixed a launch crash on newer Reddit versions.
    - Restored the floating **Search** button next to the bottom navigation bar and kept navigation tabs aligned.
    - Updated NSFW warning popup dismissal to handle newer Reddit alert sheets.

## 5.1.45

- **YouTube**
    - Fixed a startup/restart crash (`Invalid CSSValue type`) on YouTube 21.46+ and fixed missing player menu items on downloaded videos.
    - Improved Enhanced Ambient mode performance, fixed pure-black/search leaks, and added a battery-saving mode.
    - Added **Hide Posts menu** under layout components, fixed Explore tabs at the top of Home, and improved DeArrow icon toggle visibility.
    - Merged upstream **Discord Rich Presence** and **Playlist cleanup** updates.
- **YouTube Music**
    - Improved Glass navigation bar selected button alignment, touch feedback, width, and corner rounding.
    - Fixed the third-party lyrics temporary offset hint covering the lyrics buttons.
    - Added playlist link support to **Open other music player links** and merged **Gradient effects** support.
- **Reddit**
    - Updated **Remove NSFW warning dialog** to automatically accept and dismiss mature content warnings on user profiles as well as subreddits.
    - Matched action button spacing in **Collapse all comments** and merged upstream feed post text updates.
- **Gboard**
    - Removed the `belka_background` override from **Rounded keycaps & shapes** to prevent diagonal streak/line rendering artifacts.

## 5.1.44

- **Reddit**
    - Fixed the **Separate search button** option not appearing in **Morphe -> Navigation -> Bar style** on `2026.48.2+`, and fixed the top-bar avatar modifier hook.
    - Raised the Inbox **Create chat** button above the floating glass navigation bar so it is no longer hidden behind it.

## 5.1.43

- **YouTube**
    - Fixed the `morphe_pip_overlay_button` error toast in settings by matching the Picture-in-Picture toggle keys to Morphe's internal settings.
    - Fixed missing icons and left-shifted text alignment on the **About** and **Shorts** rows in Morphe settings.
- **YouTube Music**
    - Fixed the missing icon and left-shifted text alignment on the **About** row in Morphe settings.
- **Morphe & Reddit**
    - Added a contributor popout menu in **About -> Credits** showing commit counts and GitHub profile links.
    - Fixed Reddit feed snap scrolling in custom feeds.
    - Fixed a Reddit Settings Assistant crash when Gemini Nano fails to download.

## 5.1.42

- **Gboard**
    - Fixed **AI Writing Tools** so the toolbar button appears and stays active, enabling compose, proofread, rephrase, tone styles, and custom edits on 18.8+.
    - Updated internal flag detection, signature bypass, and spell-checker chip support for newer Gboard versions, and removed the unused FAQ entry from Advanced settings.
    - Removed the **G Logo on Spacebar** patch.
    - Added **AMOLED dark keyboard** and **Clean clipboard links** options.
- **YouTube**
    - Fixed an app crash on launch with **Disable auto feed refresh** on newer YouTube versions.
    - Fixed landscape tablet taps not working on descriptions, buttons, and comments after expanding the minimal miniplayer.
    - Fixed top bar and search bar appearing behind the status bar on Android 10 and lower when opening pages from Home, Subscriptions, or search results.
    - Refined custom caption formatting/viewport handling and ambient lighting behavior.
- **YouTube Music**
    - Updated lyrics background styling, cover style rendering, and audio/video switch behavior.

## 5.1.41

- **YouTube**
    - Fixed feed network errors, Shorts player crashes, and patch compatibility on 21.49+ without breaking older versions.
    - Improved hiding of sponsored cards and shopping ads in the feed.
    - Added live chat timed reactions hiding, improved player button layout and minimal miniplayer behavior, and updated Daily Video Limit.
- **Reddit**
    - Improved navigation bar customization, search/chat button placement, and crossposted media handling.

## 5.1.40

- **YouTube**
    - Fixed ad-blocking, Sponsored card filtering, and Litho/feed hooks on newer builds without affecting older versions.
    - Updated RecyclerView tree and player command hooks for better stability.

## 5.1.39

- **YouTube**
    - Updated ad-blocking and SponsorBlock compatibility for newer YouTube builds.
    - Added **Daily video limit** patch.
    - Added options in **Hide layout components** to hide _Visit channel_, _Visit Community_, and _View channel_ buttons.
    - Improved **Ambient mode** defaults, highlight glare, placement options, fade-in behavior, performance, and fixed color banding on feed cards and fullscreen panels.
    - Updated **Navigation bar** to always show labels on navigation buttons, fixed Glass bar sizing across screen densities, and fixed an empty gap above the bar when returning to search results.
    - Fixed **Hide status bar** missing top gradient on the _You_ tab and extra top padding above the Shorts player.
    - Added custom font support for **Captions** and improved caption styling and visibility.
    - Added support for saving **Ghost mode** videos to your YouTube watch history.
    - Fixed Feed View Count badge timing while scrolling and added an animated AI search bar in settings.
- **YouTube Music**
    - Added word highlight previews, separate panel/fullscreen background & text color customization, duet vocal colors, and UI fixes for **Third-party lyrics**.
    - Fixed **Remember shuffle state** not applying when playing from a playlist page.
    - Matched native YouTube Music settings layout by hiding section titles when menu icons are disabled.
- **Reddit**
    - Fixed the custom **Navigation bar** shifting upward and failing to apply consistently when switching tabs.
    - Fixed Glass blur disappearing after opening a post, switching apps, or hiding the bar.
    - Updated navigation bar presets (iOS 27, Material 3, One UI 9.5, ColorOS 17, HarmonyOS 6, and custom preset support).
- **Gboard**
    - Updated flag discovery for newer Gboard versions and updated AI Writing Tools support.

## 5.1.38

- **YouTube Music:** Synced with the latest upstream updates, including enhanced Third-party lyrics customization, Jam queue sharing stability fixes, and Settings UI refinements.
- **YouTube:** Synced Settings UI icon, title, and divider refinements from upstream.
- **Reddit:** Added **Glass navigation bar** with multiple styles (including Frosted glass capsule, floating position, and optional search button).
- **Universal Compatibility:** Removed pinned app target versions so patches apply dynamically across stable updates.

## 5.1.37

- **YouTube**
    - Added **Hide player flyout menu components** (Stable volume, Sleep timer, Loop video, Ambient mode, etc.), **Hide end screen cards**, **Hide end screen suggested video**, **Hide related video overlay**, **Hide horizontal shelves**, **Hide autoplay preview**, **Disable rolling number animation**, **Disable continue watching prompt**, **Custom player overlay opacity**, **Disable layout updates**, **Playback buffer**, **Remember live stream playback position**, **Force fullscreen landscape**, **AI channel filter (AiSList)**, **Ungroup notifications**, **Change picture-in-picture actions**, **Open post images in fullscreen**, **Copy text**, **Spoof device dimensions**, and **Hide update screen**.
    - Improved **Ambient mode** customization.
    - Removed **Disable sign in to TV popup**.
- **YouTube Music**
    - Added **Hide flyout menu components**, **Change start page**, and **Enable forced miniplayer**.
    - Added Yandex Music video shot and background brightness options for **Animated artwork**.
    - Fixed duplicate options for **Disable swipe to change track**, **Disable audio ducking**, and **Pause when muted**.
    - Removed **Force portrait orientation** and **Android Auto** features.
- **Reddit**
    - Added **Disable trackers**, **Default video quality**, **Keep feed position**, **Hide exit hint**, **Hide communities shelf**, **Share post content**, **Hide community menu badge**, and **Hide interactive posts**.
- **Gboard**
    - Fixed trackpad cursor movement and removed duplicate patch flags.

## 5.1.36

- **YouTube Music**
    - Fixed **Downloads** command handling so tapping Download starts downloads properly
    - Added fallback stream and policy handling for declined or disabled offline tracks
- **YouTube**
    - Added **In-app downloads** support (including 4K option, audio language/quality info, export folder setting, and offline video/policy hooks)
- **Reddit**
    - Added **Download location** patch to customize download folders and file names for images, galleries, and videos

## 5.1.35

- **YouTube Music**
    - Fixed **Downloads** button doing nothing
    - Improved **AI Lyrics** reliability and error handling
- **YouTube**
    - Added **Disable post history** patch
    - Fixed **Captions** crashes in Shorts menus and on root installs
    - Applied **Video quality** default quality fallback and matched native Settings section title spacing

## 5.1.34

- **YouTube Music**
    - Fixed **Crossfade** volume curve not fading outgoing and incoming tracks when transitioning
- **Google Photos**
    - Rebuilt device spoofing and DCIM backup folder control

## 5.1.33

- **YouTube**
    - Fixed **Remember video quality** not saving/applying manual quality switches
    - Fixed max/default quality fallback (picks highest available instead of dropping to `720p`)
    - Fixed `Quality` label in the Settings menu showing outdated quality after switching
    - Fixed black background on glass quality/flyout submenus
    - Added **Shorts ambient mode** setting
- **YT Music**
    - Fixed black background on glass flyout submenus
    - Fixed queue reshuffling when using "Play next" or "Add to queue"
- **Reddit & Upstream**
    - Synced Morphe `dev` updates (Reddit `2026.49.0`, Snap feed scrolling, glass nav bar updates, and YT/YTM fixes)

## 5.1.32

- **Gboard**: Restored AI Writing Tools, Rambler & Advanced Voice Typing, Scan text (OCR), Sign-to-Text, Rounded keycaps, Google Sans Flex, Smart Compose, Spell checker chips, Emoji & Undo controls, Extended clipboard, Split keyboard, Quick insert, Keypress haptics, and more, with all duplicate options removed.

## 5.1.31

- **YouTube & YouTube Music**: Fixed navigation bar spacing after closing comments and the player, wide search bar button visibility with auto feed refresh disabled, empty feed gaps from hidden elements, stream spoofing, and animated artwork support.
- **Gboard**: Rebuilt Gboard customization support and removed duplicate options.

## 5.1.30

- Reduced bundle size to ~21.7 MB by trimming native subtitle binaries and keeping the top 40 languages.
- Synced latest YouTube & YouTube Music updates (SoundProof artist whitelist, community post options, feed refresh, playback, and glass menu fixes).
- Improved Google Photos Pixel spoofing on Android 16/17.

## 5.1.29

- **YouTube, YouTube Music & Reddit**
    - Merged upstream Morphe `dev` improvements (caption/libass support, miniplayer & playback fixes, Smart Downloads, and Reddit navigation/layout updates) with Chinese translations.

## 5.1.28

- **Google Photos**
    - **Spoof features**: Improved Pixel spoofing compatibility on newer Android and ColorOS builds.

## 5.1.27

- **YouTube Music**
    - **Smart loudness control**: Fixed an app crash when starting song playback.
    - **Spoof video streams**: Improved stream and player config spoofing reliability during playback.
- **Google Photos**
    - **Spoof features**: Updated Pixel XL device spoofing so unlimited original-quality backup works properly on newer Google Photos versions.

## 5.1.26

- **YouTube Music**
    - **Crossfade**: Fixed crossfade player chain resolution, stream spoofing initialization, and hook stability so dual-player crossfade works reliably, and moved the Crossfade info items into the toolbar info dialog to remove the blank gap in settings.
    - **Smart loudness control**: Added **Smart loudness control** to adjust loudness normalization targets from the player menu and boost quiet tracks.
    - **No automatic mix**: Added **No automatic mix** to prevent YouTube Music from automatically starting mixes.
    - **Layout & settings**: Added **Hide Ask for Music shelf** under layout components and a **Settings search bar** toggle.
- **YouTube**
    - **Fix image gradient edges**: Added **Fix image gradient edges** and a **Settings search bar** toggle.
    - **Video quality & layout**: Updated **Advanced video quality menu** and replaced **Hide members-only chip** with **Hide members-only videos**.
- **Upstream Sync**
    - Synced Morphe patches and extension libraries (`v2.5.0` / `v2.3.3`).

## 5.1.25

- **YouTube Music**
    - **Spoof video streams**: Added **Spoof video streams** under **Misc** to improve stream reliability and fix playback issues during crossfade transitions.

## 5.1.24

- **YouTube**
    - **Mark as watched**: Added a **Mark as watched** option to feed video menus (`⋮`) so you can mark videos as watched without playing them.
    - **Preferred download audio language**: Added a setting under **Player → Downloads** to choose your preferred audio track language when downloading videos.
    - **Settings & playback fixes**: Grouped patch settings into cleaner sections, fixed background audio getting muted on Android 17, fixed **Show full video title** display, improved **Shorts** video quality selection, and fixed **Minimal miniplayer** layout and sizing issues.
- **YouTube Music**
    - **Audio/Video switch**: Added an option under **Player** to allow switching between audio and video while playing in the background or searching.
    - **Glass miniplayer & settings**: Improved **Glass miniplayer** appearance and grouped patch settings into cleaner sections.
- **Reddit**
    - **Post quick buttons & cleaner headers**: Added support for quick action buttons on posts and hiding extra post header elements, along with theme and feed improvements.

## 5.1.23

- **Bundle Organization**
    - Moved **Discord**, **LinkedIn**, **Crunchyroll**, **Instagram**, **Proton VPN**, **1.1.1.1**, and **X** to **NexFusion Extras**.
    - Updated README to reflect supported app count (`9`).
- **YouTube Music**
    - Added the full **Crossfade** patch and **Player → Crossfade** settings screen (crossfade duration, fade curve & preview, skip/auto-advance/seek/pause/resume fade controls) so consecutive tracks crossfade smoothly.
- **YouTube**
    - Fixed the **Shorts autoplay** toggle failing during patch application.
    - Synced `morphe-patches` `dev` fixes for captions startup stability, minimal miniplayer animations and rounded corners, smooth seekbar thumb behavior, original title loading, and Cast initialization.
- **Reddit**
    - Fixed **Glass navigation bar** errors on builds missing optional top-bar buttons.
    - Synced `morphe-patches` `dev` theme and navigation bar updates.
- **Translations**
    - Completed missing Simplified Chinese (`zh-rCN`) string entries.

## 5.1.22

- **Crunchyroll**
    - Replaced the previous Crunchyroll patches with the Onmitsu runtime patch suite (23 patches): **Picture-in-Picture**, **ASS subtitle style & margin override**, **Player gestures**, **Playback speed**, **Auto-skip segments**, **Seek interval**, **Controls auto-hide timeout**, **Up Next banner window**, **Player preference defaults**, **Remaining time toggle**, **Aspect mode cycle & persistence**, **Screen & orientation lock**, **Keep screen awake**, **Hide maturity rating overlay**, **Hide Cast**, **Hide feed & show promos**, **Suppress modals & prompts**, **Allow screenshots**, **Skip animated splash**, **Disable background services**, **Suppress bloat workers**, **Proxy token requests**, and **Fix offline playback loop**.
    - Added Simplified Chinese (`zh-rCN`) translations for all new Crunchyroll patches.
- **Discord**
    - Fixed crash on startup when cached precompiled Revenge preloads (such as `reactDevtools.js`) use an older Hermes bytecode version than Discord's runtime by dynamically checking Discord's bundle Hermes bytecode version and skipping incompatible preloads.
    - Fixed Revenge `__PYON_LOADER__` preload timing during async script loading, `DiscordRevengeBridge` native result serialization, and `DiscordAppearance` dark/light theme fallback precedence.
- **YouTube**
    - Synced `morphe-patches` `dev` fixes, including **Advanced video quality menu** landscape sheet width (`SheetWindowLayoutFingerprint`), **Video quality** Shorts format matching, **Playlist improvements** round button, **Hide layout components** reply-collapsing restart prompt, **Translate live chat** slow-connection handling, and **Miniplayer** edge snap updates.
- **Reddit & YouTube Music**
    - Synced `morphe-patches` `dev` updates, including Reddit **Settings in sidebar** fix after opening links, **Video picture-in-picture**, NSFW improvements, and YouTube Music **Open Spotify links** & **Third-party lyrics** updates.

## 5.1.21

- **Discord**
    - Added **Revenge Loader**, **Revenge Themes**, **Revenge Fonts**, **Revenge System Colors**, **Fix Repackaged Resources**, and **Enable Developer Support** (ported from `revenge-mod/revenge-xposed`).
    - Cached Revenge bundles load immediately on startup without blocking the splash screen while updates download in the background.
- **X (Twitter)**
    - Fixed **Remove Ads** on X `12.48.0+` by updating the empty presenter singleton (`com.x.urt.v0`) and promoted user item probe (`com.x.models.timelines.items.d2`).
- **YouTube**
    - Synced `morphe-patches` `dev` updates, including **Hide live streams** and **Hide posts** in **Hide Shorts components**, **Hide disabled Comments button** in **Hide video action buttons**, updated **Advanced video quality menu** hooks, `.e` template matching, and feed card, Ask flyout, and Miniplayer fixes.
- **YouTube Music**
    - Synced `morphe-patches` `dev` updates, including **Fade on pause and resume** and **Crossfade on seek** improvements.
- **Translations**
    - Added Simplified Chinese (`zh-rCN`) translations for the new Discord Revenge patches.

## 5.1.20

- **Spotify**
    - Fixed **Block popup ads** on newer app versions (`9.2.4.x`) where popup message requests use RxJava `onErrorResumeNext` instead of `onErrorReturn`.
    - Fixed **Hide context menu upsells** on newer app versions where `getViewModel()` was removed, filtering out Premium upsell entries by their destination markers.
    - Updated **Hide ad sections** to resolve home, search, and Now Playing ad, promo, and upsell section types dynamically, including search promos and live upsells.
    - Updated **Hide Premium tab** to also disable the `premium_tab_enabled` feature flag cleanly.

## 5.1.19

- **YouTube**
    - Fixed the blank gap below the video in portrait mode and the empty grey box at the bottom-left in fullscreen on videos with shopping/product shelves by properly suppressing the timely shelf overlay when general ads or shopping links are hidden.

## 5.1.18

- **YouTube**
    - Added **Enable scrolling in incognito** for Shorts and **Shorts autoplay** with Shorts menu toggle.
    - Included upstream **Spoof video streams** fixes for incognito playback and Shorts scrolling.
- **YouTube Music**
    - Fixed the `VideoIdFingerprint` startup error toast by resolving the player response model's video ID getter cleanly.
- **Reddit**
    - Added **High-contrast navigation buttons** for both the bottom navigation bar and top tabs.
- **Translations**
    - Added Simplified Chinese (`zh-rCN`) translations for the new Shorts incognito scrolling setting.

## 5.1.17

- **YouTube**
    - Centered navigation bar icons vertically inside the glass navigation capsule when labels are hidden.
    - Added **Hide floating microphone button** and **Disable Shorts horizontal swiping**.
    - Fixed Home feed gray background override on newer app versions, smooth seekbar drag state hooks, and newer feed card metadata hiding.
- **YouTube Music**
    - Fixed transparent/glass navigation bar alignment, dark miniplayer bar rendering, startup settings crash, and made **Glass blur** selectable.
    - Fixed **Return YouTube Dislike** `400` error popup by resolving the proper video ID.
- **Reddit**
    - Fixed feed scrolling lag with the Glass navigation bar by removing dynamic proxy overhead from Compose draw hooks.
    - Added **Content-type filter**, **Finer text size**, **Skip mature post dialog**, **Sanitize sharing links** domain option, and navigation tab removal support.
- **Instagram**
    - Added **Disable story swipe up reply**.

## 5.1.16

- **Reddit**
    - Fixed a startup crash on 2026.46.0 by moving the navigation button filter and Community Highlights hooks to Reddit-specific methods.
    - Fixed the gray strip behind the glass navigation bar on Inbox and You. Both screens now extend behind the floating bar.
    - Added **Hide suspension banner** for Home and Inbox.
- **YouTube**
    - Fixed the comment panel becoming opaque when reopened with Enhanced Ambient Mode and a black theme.
- **Instagram**
    - Improved **Don't send reel watch history** so supported builds skip recording new views and playback progress before they enter the upload queue.

## 5.1.15

- **YouTube:**
    - Added **Continue watching on startup** under Player > Miniplayer.
    - Added **Smooth seekbar** and **Restore old Cast behavior**.
    - Added **Disable haptic feedback**, **Disable player popup panels**, **Bypass link redirects**, and **Open links externally**.
    - Added Account menu & Topics filter options, and fixed the 480p quality cap after backgrounding with Force original audio.
- **YouTube Music:**
    - Added **Media notification controls** (Shuffle → Loop) and **Disable swipe to change track**.
    - Added missing toggles for Pause when muted, Disable auto captions, Hide layout components, and synced in-app downloads.
- **Reddit:**
    - Added **Immersive mode**, **Hide comment flairs and badges**, **Hide Answers preview**, **Video playback speed**, **Disable post detail swipe**, and **Hide community highlights**.
    - Implemented **Home feed tabs** & **Always show Hide**, and fixed media viewer status bar toggling on HyperOS / Android 14+.
- **Translations:**
    - Added Simplified Chinese (`zh-rCN`) translations for all new patches.

## 5.1.14

- **Reddit:**
    - Fixed a crash on startup caused by the navigation button filter and frosted-glass navigation bar drawing recursively.

## 5.1.13

- **Reddit:**
    - Fixed the Glass navigation bar capsule height, button spacing, selected tab pill highlight, and frosted-glass backdrop hooks across all layout variants.
    - Improved navigation button filtering to intercept items before the immutable tab list is built.

## 5.1.12

- **Reddit:**
    - Significantly reduced scrolling and comment-section lag by removing heavy global list/text hooks and filtering AutoModerator comments at comment load time instead.
    - Dropped legacy non-Morphe Reddit patches so only official Morphe-based Reddit patches are included.
    - Synced the latest upstream `morphe-patches` (`v2.5.0-dev.3`) and `morphe-patches-library` (`v2.3.1`) updates.

## 5.1.11

- **YouTube:**
    - Fixed the Subscriptions icon appearing slightly higher than the other icons in the bottom navigation bar.

## 5.1.10

- **Gboard:**
    - Fixed AI Writing Tools, Sign-to-Text, and Scan text (Camera OCR) not working on Gboard 18.8.1 beta.

## 5.1.09

- **Proton VPN:**
    - Fixed advanced settings and NetShield unlocking on newer Proton VPN versions.
    - Added an option to continue as a guest on the welcome screen.
- **Instagram:**
    - Fixed saved photos sometimes downloading at lower quality or missing Ultra HDR data.
- **Gboard:**
    - Improved pasting plain text in terminal and raw text fields.

## 5.1.08

- **YouTube, YouTube Music & Reddit:**
    - Synced upstream Morphe (`v2.5.0-dev.2+`) and Morphe Patches Library (`v2.3.1`) updates.
    - Improved Glass menus choice dialog styling, YouTube Music third-party lyrics scrolling, YouTube Music downloaded song playback UI, YouTube theme/ambient mode edge handling, feed card layout, and Reddit settings styling.

## 5.1.07

- **Reddit:**
    - Removed duplicate "Hide Ask button" patch entry and cleaned up legacy duplicate stub patches so each Reddit toggle appears only once.

## 5.1.06

- **YouTube Music:**
    - Ported the full YouTube Music patch suite, including SponsorBlock, Navigation bar customization, A-B loop, Playback speed, Skip silence, Remember repeat/shuffle state, Third-party lyrics, Scrobbling (Last.fm & ListenBrainz), SoundProof, Apple Music animated artwork, Sonos Cast, Downloads, Android Auto, Playlist track tap action, Queue likes filter, Disable dislike redirection, and Remove viewer discretion dialog.
    - Fixed missing Morphe settings categories (SponsorBlock, Return YouTube Dislike, Ads, Lyrics, Scrobbling, Video) so all sections and options display properly.
    - Fixed startup crashes and hook/toast errors across YouTube Music patches.
- **YouTube:**
    - Fixed SponsorBlock, DeArrow, Swipe controls, Navigation bar, Video action buttons, and layout/Shorts component hooks and settings compatibility.
- **Languages:**
    - Added Simplified Chinese translations for newly added strings.

## 5.1.05

- **YouTube Music:**
    - Fixed Morphe settings text appearing invisible (black on black) by applying a proper dark theme with visible text colors.

## 5.1.04

- **YouTube Music:**
    - Fixed an error when applying the "Play album songs" patch and prevented it from blocking track playback.
    - Fixed YouTube Music extension class loading and module asset setup so patches and playback work properly.

## 5.1.03

- **YouTube (SponsorBlock):**
    - Fixed an issue where SponsorBlock failed to show its skip button and on-screen controls when opening videos.
- **YouTube, YouTube Music & Reddit:**
    - Restored several video, Shorts, and feed enhancements that stopped applying properly after the previous update.
    - Synced the latest upstream Morphe patch fixes and improvements.

## 5.1.02

- **YouTube (SponsorBlock):**
    - Fixed a SponsorBlock initialization error when opening videos on some YouTube versions.

## 5.1.01

- **YouTube:**
    - Fixed a crash when opening YouTube Shorts on newer YouTube versions.
- **Gboard:**
    - Cleaned up duplicate and overlapping toggles so the list is shorter and easier to use without losing any features.
- **All Apps & Languages:**
    - Restored patch toggles across apps with sensible defaults already turned on.
    - Added Chinese translations for patch names and descriptions, with English as the default language.

## 5.0.20

- **YouTube & YouTube Music:**
    - Fixed SponsorBlock new-segment start timing, comment search scroll lag, and hiding the "Members only" channel filter chip.
    - Improved keyword content filtering, Return YouTube Username in feed cards, voice-over translation caption notices, and hiding Premium-exclusive videos.
    - Fixed YouTube Music third-party lyrics AI connection testing and downloaded song seeking/duration.
- **Reddit:**
    - Added the floating Glass navigation bar with customization options inside Reddit's Morphe settings.
    - Added support for hiding navigation bar buttons, disabling bottom bar auto-hide, private browsing mode, disabling refresh on back, hiding "People also search for", swipe up for comments, full-screen reply, and keeping the media viewer in the same subreddit.
- **Documentation:**
    - Removed dropped Stremio and Discord entries from the README.

## 5.0.19

- **YouTube:**
    - Fixed SponsorBlock segment bars occasionally remaining visible at the bottom of the fullscreen player when controls and the seekbar are hidden.

## 5.0.18

- **Telegram:**
    - Dropped Telegram and Telegram Web patch support.

## 5.0.17

- **YouTube:**
    - Fixed Enhanced Ambient mode not working when enabled and added the missing strength, smoothing, and blur slider settings.

## 5.0.16

- **YouTube:**
    - Restored the Subscriptions tab in the bottom navigation bar so all 5 tabs work like stock YouTube while removing it from the top filter bar.
    - Fixed the floating Glass navigation bar opacity slider, bottom margin spacing, and unresponsive slider options.
    - Fixed Ambient mode not applying after video metadata loads and disabled the black-background experiment flag.
    - Fixed Morphe settings sub-screens turning black on One UI 7 / Android 15 and removed the `AMOLED dark theme` patch.
    - Enabled the `You` button account switcher shortcut on older YouTube versions and added cutout avoidance support to `Hide status bar`.
    - Synced Glass menus, Hide layout components, LithoFilter, and Hide status bar with upstream `morphe-patches`.
- **YouTube Music:**
    - Fixed Glass menus SeekBar sliders being unclickable.
- **Telegram:**
    - Synced closer to HushTelegram: removed `Unlock Premium`, `Bypass integrity check`, and the duplicate `Hide stories` patch.
    - Fixed `Show message seconds`, `Swipe back on profiles`, and `Auto-reveal spoilers` (text and media).
- **Spotify:**
    - Improved `Disable ad breaks` to disable ad slots sooner and handle obfuscated transport request methods.

## 5.0.15

- **YouTube & YouTube Music:**
    - Fixed selecting presets or custom names in the Morphe settings name dialog.

## 5.0.14

- **YouTube:**
    - Fixed Swipe controls (brightness and volume gestures) and Return YouTube Dislike.
    - Fixed the Morphe settings name option and greyed-out patch sub-settings.
    - Fixed Miniplayer, Glass menus, and Disable video codecs compatibility on newer YouTube versions.
- **YouTube Music:**
    - Enabled Force original audio, Pause when muted, Disable audio ducking, and custom settings name.
- **Reddit:**
    - Enabled Hide Related Posts section.
- **Google Photos:**
    - Simplified Pixel XL spoofing to only spoof essential `Build` fields and system features.

## 5.0.13

- **YouTube:**
    - Fixed the miniplayer video title getting stuck loading after opening a Short while a video is playing.
    - Fixed empty spaces appearing in search results after opening a Short when Shorts are hidden on the Home feed.
    - Fixed the account switcher shortcut closing immediately on YouTube 21.30.
- **Telegram Publishing:**
    - Updated release announcements to post as a single message with one expandable changelog block.

## 5.0.12

- **Google Photos (Multi-Account Unlimited Backup):**
    - Expanded `Spoof features` (`SpoofFeaturesPatch`) to spoof `android.os.SystemProperties` (`ro.product.*`, `ro.build.*`), `Build` hardware/ID/tags/type fields, and `ApplicationPackageManager.getSystemAvailableFeatures()` (injecting `NEXUS_PRELOAD` and stripping `PIXEL_2017`–`PIXEL_2027`), ensuring Pixel XL spoofing applies consistently across multiple Google accounts.
- **Release CI / Telegram Publishing:**
    - Formatted Telegram release changelogs with `<blockquote expandable>` sections and a full-text `sendMessage` reply fallback when notes exceed the 1024-character media caption limit.

## 5.0.11

- **Telegram (`13.3+` / Anti-delete messages):**
    - Fixed `Anti-delete messages` fading and then disappearing when FCM push deletion arrives by hooking the obfuscated `MessagesController.deleteMessagesByPush` (`long, long, List`) method, preserving and marking pushed deleted message IDs before suppressing removal.

## 5.0.10

- **Telegram (`13.3+` / Obfuscated Builds):**
    - Fixed `Anti-delete messages` for obfuscated Telegram builds by resolving `ApplicationLoader`, `AndroidUtilities`, and `NotificationCenter` dynamically via DexKit/signatures, handling `ids` on `TL_updateDeleteEphemeralMessages`, matching obfuscated `MessagesController.deleteMessages` overloads, and falling back to the resolved `ChatMessageCell` class.
    - Fixed `Anti-disappearing media` by resolving `MessageObject.messageOwner` by field type and hooking `MessagesController`'s `TL_messages_readMessageContents` handler via DexKit for view-once/TTL media.
    - Updated `Remove ads`, `Disable analytics`, `Auto-reveal spoilers`, `Disable vibration`, `Show message seconds`, `Exact numbers`, `Anti-screenshot notification`, `Strip link tracking`, `Bypass integrity check`, `Open links in external browser`, `Use system font`, `Hide stories`, and `Hide sponsored proxy channels` to use DexKit and signature-based resolution across obfuscated classes (`SharedConfig`, `LocaleController`, `Browser`, `SpoilerEffect`, `StoriesController`, `ConnectionsManager`).
- **Morphe About Dialog:**
    - Added `Telegram Channel` (`https://t.me/nexfusion`) under `Official links`.

## 5.0.9

- **Telegram (`13.3+` / Obfuscated Builds):**
    - Added DexKit-cached dynamic class and method resolution fallbacks in `TelegramResolver` (`UserConfig`, `MessagesController`, `MessagesStorage`, `StoriesController`, `NotificationsController`, `MessageObject`, `Theme`, and `ChatMessageCell` time-string lookup) so patches remain compatible across obfuscated Telegram updates.

## 5.0.8

- **Spotify (`9.2.2+`):**
    - Fixed `Block popup ads` (`BlockPopupAdsPatch.replaceRequest`) to invoke the `SingleOnErrorReturn` supplier `Function` (and fall back to the direct `value` field when `onErrorReturnItem` is used), preventing fullscreen Pendragon promo popups from slipping through.

## 5.0.7

- **X (Twitter) Ad Blocking (`12.46.1+`):**
    - Updated the timeline presenter funnel hook to `com.x.urt.g.a` and empty presenter singleton to `com.x.urt.z0`, with dynamic fallbacks across `com.x.urt.a..z` and `a0..z0`.
    - Updated `entryId` inspection to check `o0.a()` in addition to `c()` for promoted and RTB items.
- **Spotify:**
    - Added `rejoin_premium`, `home_promo`, and `promo_banner` view/description markers to `Hide ad views`.

## 5.0.6

- **Upstream Patch Sync & Compatibility:**
    - Synced `morphe-patches` upstream `dev` changes and updated fingerprints across supported apps.
- **YouTube & YouTube Music:**
    - Fixed YouTube `21.47.483` compatibility across ad hiding (`GetPremiumViewFingerprint`, `MiniplayerPaidPromotionLabelFingerprint`), start page (`BrowseIdFingerprint`), glass menus (`TouchFeedbackDrawable`), and layout components.
    - Updated YouTube Music `KidsBackgroundPlaybackPolicyControllerFingerprint` for background playback.
- **Gmail & Instagram:**
    - Fixed Gmail ad blocking for latest Gmail releases (`2026.11.09`).
    - Updated Instagram `storyMenuSheetMethod` fingerprint for Instagram `457.0.0.55.73`.
- **Bundle Cleanup:**
    - Removed Discord and Stremio patch modules.

## 5.0.5

- `YouTube Navigation Bar & Layout Theme`:
    - Resolved critical navigation bar touch dispatch crash: fixed return type handling in `PivotBarDispatchTouchEvent` hook and added null safety guards in button iteration so touches pass through without argument mismatches or failure toasts.
    - Overhauled AMOLED pitch black dark theme: added `ColorStateList`, theme attribute, and window bar hooks with modern YouTube background resources.
    - Added note in AMOLED toggle description clarifying that Ambient Mode must be disabled in video player settings for pure black watch view background.
- `Instagram Patches`:
    - Improved Direct Message stealth persistence: prevented thread unread badge reversion across background syncs.
    - Enhanced anonymous visual media viewing for view-once photos and videos.

## 5.0.4

- `YouTube Navigation Bar`:
    - Resolved critical navigation bar touch dispatch crash: fixed return type handling in `PivotBarDispatchTouchEvent` hook so touch events pass through to views cleanly without argument type mismatches or failure toasts.

## 5.0.3

- `Instagram Patches`:
    - Fixed thread unread badge reversion: opening direct messages now keeps the local thread state marked as read across background server synchronizations.
    - Resolved visual media opening latency: view-once disappearing photos and videos now load instantaneously with direct mutation completion.
- `Telegram Patches`:
    - Instant deleted message UI update: deleting messages now triggers immediate UI refresh on visible chat cells, displaying the trash indicator (`🗑`) and bubble dimming without delay.
- `YouTube & Reddit Upstream Synchronization`:
    - Updated navigation bar and layout component hooks from upstream Morphe patches.
    - Synchronized Reddit settings preferences and component hooks.
- `Cleanup`:
    - Removed legacy VLC patches and streamlined patch catalog.

## 5.0.2

- `YouTube AMOLED Dark Theme`:
    - Enforced true pitch black surfaces across top action bar and neutral dark backgrounds.
- `About Screen & Branding`:
    - Integrated native NexFusion Silicon Die Monogram icon into the classic full-screen settings experience.
    - Preserved info icon navigation in YouTube Morphe settings without modal popups.
- `Player Controls & Resource Resolution`:
    - Added missing string resources for player toggles and toolbar controls.
    - Suppressed unnecessary toast alerts for missing preference lookups.
- `Navigation Bar`:
    - Restored Subscriptions tab to its natural layout.
- `Ecosystem Synchronization`:
    - Upgraded patch bundle version to 5.0.2 (versionCode 123).
    - Synchronized with NexFusion manager v5.0.3.

## 5.0.1

- `YouTube & YouTube Music (Upstream Sync)`:
    - Added `Video effects` patch for YouTube and YouTube Music with preset configurations, flyout button integration, and custom shader effects.
    - Added `Disable DRC audio` patch with user-configurable "Disable loudness normalization" setting to preserve native dynamic range.
    - Enhanced `Glass menus` patch to cleanly constrain glass blurs to bottom sheet panels without visual bleeding.
    - Updated YouTube Music `Play album songs` patch: intelligently replaces album music videos with true audio tracks in playback queues.
    - Expanded YouTube Music `Third-party lyrics` with offline Kuromoji romanization, custom font uploads, inline lyric sharing card editor, separate cache controls, and refined CJK/Romaji sweep animations.
- `Ecosystem Synchronization & Bundle Stability`:
    - Upgraded patch bundle version to 5.0.1 (versionCode 122).
    - Fully synchronized with NexFusion manager v5.0.1.

## 5.0.0

- `Unified Package Architecture & Namespace Migration`:
    - Migrated all package structures, namespaces, patch bundle manifests, entry definitions, and test targets to `io.github.a092devs.nexfusion`.
    - Updated patcher dependency coordinates to `io.github.a092devs.nexfusion:patcher:2.1.2`.
- `Telegram Patches Overhaul`:
    - Fixed phantom "Deleted Account" entries under account settings by eliminating uninitialized account preference creation and properly gating client premium status to authenticated accounts.
    - Revamped anti-delete message styling: deleted messages are subtly indicated with a clean trash icon (`🗑`) in the chat bubble timestamp matching NagramXF, accompanied by smooth cell dimming (`alpha = 0.72f`) and instant UI refresh.
    - Resolved media auto-downloading bug: removed aggressive wildcard hooks on `MessagesStorage` and internal `MessageObject` getters to strictly preserve user auto-download configurations.
    - Fixed disappearing media in unopened chats by pre-caching incoming view-once and self-destructing media via FileLoader prior to remote deletion.
    - Hardened view-once media protection: prevented view-once countdown destruction, suppressed `didViewShowOnce` callbacks, and stripped `FLAG_SECURE` window restrictions.
- `YouTube, YouTube Music & Reddit (Upstream Dev Sync)`:
    - Merged upstream dev updates for YouTube, YouTube Music, and Reddit.
    - Added `Glass menus` patch with modern blur region and Litho fill protection.
    - Added `Apple Music animated artwork` patch and `Hold gesture` patch for YouTube Music.
    - Resolved video quality selection delays and VP9 low-quality playback fallbacks in YouTube Music.
    - Suppressed Litho fill flash before draw in YouTube and YouTube Music.
    - Resolved feed stuttering during fling and layout recalculation in YouTube.
    - Fixed DeArrow thumbnail re-mounting and branding persistence.
    - Fixed Reddit feed auto-scroll compatibility with Reddit 2026.24.0.
- `Gboard & Twitter / X`:
    - Added candidate strip emoji layout reordering, positioning primary emoji suggestions into the right slot of the candidate strip.
    - Added `Hide incognito icon` patch, replacing the toolbar incognito icon with the standard access point icon while maintaining active incognito session mode.
    - Added `Hide mod queue auto-enforce banner` patch in Reddit, suppressing automated moderation enforcement promotion banners in the mod queue.
    - Added `Custom sharing domain` patch in Twitter / X, rewriting shared post links to `fxtwitter.com` for instant media embeds.
- `Security & Build`:
    - Enforced cybersecurity hardening, safe string sanitization on bundle and package identifiers, and synchronized compatibility series with NexFusion manager v5.0.0.
    - Bumped patch bundle version to 5.0.0 (versionCode 121).

## 4.5.0-beta2

- `Complete Package & Namespace Migration`:
    - Migrated all package structures, namespaces, patch bundle manifests, entry definitions, and test targets from `io.github.nexfusion` to `io.github.a092devs.nexfusion`.
    - Updated patcher dependency coordinates to `io.github.a092devs.nexfusion:patcher:2.1.2`.
- `YouTube, YouTube Music & Reddit (Upstream Dev Sync)`:
    - Merged latest upstream dev updates for YouTube, YouTube Music, and Reddit.
    - Added `Glass menus` patch with modern blur region and Litho fill protection.
    - Added `Apple Music animated artwork` patch and `Hold gesture` patch.
    - Resolved video quality selection delays and VP9 low-quality playback fallbacks in YouTube Music.
    - Suppressed Litho fill flash before draw in YouTube and YouTube Music.
    - Resolved feed stuttering during fling and layout recalculation in YouTube.
    - Fixed DeArrow thumbnail re-mounting and branding persistence.
    - Fixed Reddit feed auto-scroll compatibility with Reddit 2026.24.0.
- `Build & CI`:
    - Bumped patch bundle version to 4.5.0-beta2 (versionCode 120).

## 4.5.0-beta1

- `Package ID Migration`:
    - Aligned patch bundle applicationId to `io.github.a092devs.nexfusion` for unified ecosystem compatibility with NexFusion 4.5.0 and LSPosed module repository listing.
- `Gboard`:
    - Added candidate strip emoji layout reordering, positioning primary emoji suggestions into the right slot of the candidate strip (ported from PixelBoard).
    - Added `Hide incognito icon` patch, replacing the toolbar incognito icon with the standard access point icon while maintaining active incognito session mode (ported from adobo).
- `Reddit`:
    - Added `Hide mod queue auto-enforce banner` patch, suppressing automated moderation enforcement promotion banners in the mod queue (ported from adobo).
- `Twitter / X`:
    - Added `Custom sharing domain` patch, rewriting shared post links to `fxtwitter.com` for instant media embeds in Discord and Telegram.
- `Security & Ecosystem Alignment`:
    - Enforced cybersecurity hardening, safe string sanitization on bundle and package identifiers, and synchronized compatibility series with NexFusion manager v4.5.0-beta1.
- `Build & CI`:
    - Bumped patch bundle version to 4.5.0-beta1 (versionCode 119).

## 4.4.9

- `Telegram`:
    - Fixed phantom "Deleted Account" entries under account settings by eliminating uninitialized account preference creation and properly gating client premium status to authenticated accounts.
    - Added marked indicator (`🗑 Deleted`) in chat bubble timestamps for messages deleted by other users, matching Nagram XF.
    - Fixed disappearing media in unopened chats by pre-caching incoming view-once and self-destructing media via FileLoader prior to remote deletion.
    - Fixed Telegram download crash by enabling native `getfileExperimentalParams` configuration (512 KB chunks with 8 parallel streams) and removing unstable background thread hooks.
    - Resolved obfuscated class and method mappings for Telegram 13.3.0 (`MessagesController`, `MessagesStorage`, `MessageObject`, `StoriesController`, `Theme`, `ThemeKeyLookup`, `ChatMessageCell`).
    - Neutralized SQLite media database destruction and automated read-destruction tasks.
    - Added stealth stories viewing and stories suppression support.
    - Added pure AMOLED black theming support across chats, settings, and navigation.
    - Suppressed sponsored channel messages and video ads.
    - Added bypass restrictions for forward-protected and secret chat content.
    - Added audio voice note playback in background music player.
- `YouTube`:
    - Synchronized upstream improvements for Add to queue functionality.
- `All Supported Apps`:
    - Verified and synchronized up-to-date changes and bug fixes across all upstream patch sources.
- `Build & CI`:
    - Bumped patch bundle version to 4.4.9 (versionCode 118).

## 4.4.8

- `Telegram`:
    - Fixed phantom "Deleted Account" entries under account settings by eliminating unnecessary account enumeration hooks and properly gating client premium status to authenticated accounts.
    - Added marked indicator (`🗑 Deleted`) in chat bubble timestamps for messages deleted by other users, matching Nagram XF.
    - Fixed disappearing media in unopened chats by pre-caching incoming view-once and self-destructing media via FileLoader prior to remote deletion.
    - Fixed Telegram download crash by enabling native `getfileExperimentalParams` configuration (512 KB chunks with 8 parallel streams) and removing unstable background thread hooks.
    - Resolved obfuscated class and method mappings for Telegram 13.3.0 (`MessagesController`, `MessagesStorage`, `MessageObject`, `StoriesController`, `Theme`, `ThemeKeyLookup`, `ChatMessageCell`).
    - Neutralized SQLite media database destruction and automated read-destruction tasks.
    - Added stealth stories viewing and stories suppression support.
    - Added pure AMOLED black theming support across chats, settings, and navigation.
    - Suppressed sponsored channel messages and video ads.
    - Added bypass restrictions for forward-protected and secret chat content.
    - Added audio voice note playback in background music player.
- `YouTube`:
    - Synchronized upstream improvements for Add to queue functionality.
- `All Supported Apps`:
    - Verified and synchronized up-to-date changes and bug fixes across all upstream patch sources.
- `Build & CI`:
    - Optimized release publication workflow concurrency and updated test assertions.

## 4.4.7

- `Telegram (Experimental)`:
    - Added experimental preview support for Telegram and Telegram Web.
    - Added dedicated Morphe Settings dialog integration and automated message forwarding engine.
    - Added client-side Premium perks unlock, sponsored ads and video ads suppression, anti-delete, anti-disappearing media preservation, content restriction bypass, and download boost.
    - Added ghost and privacy features: silent stories read receipts, hidden typing indicator, anti-screenshot notifications, normal rich HTML paste, and voice notes playback through music player.
- `Instagram`:
    - Added `Direct chat bubbles` patch allowing direct message notifications to open as native Android floating bubbles.
- `Twitter / X`:
    - Added `Hide Grok` patch to hide Grok navigation tabs, drawer entries, and AI shortcuts across the app.
- `YouTube`:
    - Fixed feed scroll stutter by moving element hooks and thumbnail layout calculations off the main thread.
    - Updated tab selected fingerprint for broader app version compatibility.
    - Restored toolbar Cast button and added dedicated Cast and Companion button visibility toggles.
- `YouTube Music`:
    - Included album artwork in exported music downloads.
    - Fixed language name array parsing for localized interface strings.
- `Reddit`:
    - Added `Hide post buttons` patch to hide Award, Share, and action buttons on posts and comments.
    - Added `Hide home tabs` patch and expanded version compatibility for `Disable modern home`.
- `Cloudflare 1.1.1.1 & Proton VPN`:
    - Added WARP client support and updated VPN upsell suppression.

## 4.4.6

- `YouTube`:
    - Suppressed sponsored feed ad cards and promoted app install posts on Home screen in YouTube 21.46+.
    - Added dynamic View and ViewGroup hooks to collapse any feed card with sponsored attribution.
    - Updated Litho ad filter to detect and filter sponsored elements via accessibility description.
    - Fixed Navigation bar patch failure on YouTube 21.46+ by supporting updated page bottom margin method parameters.
    - Added long press on navigation bar Settings button to toggle between Morphe and YouTube settings.
    - Updated availability of Create and Notifications button settings when swapped.
- `YouTube Music`:
    - Disabled crossfade settings if the spoof client does not support crossfade, indicating compatible clients.
    - Fixed Android Auto phone thumbnail renderer fingerprint validation.
- `Instagram`:
    - Fixed story menu sheet and row constructor fingerprints for Instagram 456+.
    - Streamlined download integration across reels, stories, and posts to consistently provide the single "Download options" entry with full media, audio, and variant actions.
    - Removed Meta AI hiding patch to retain native Meta AI functionality.
- `General`:
    - Cleaned up unused imports, dead functions, and obsolete references across all modules.

## 4.4.5

- `Gboard`:
    - Fixed AI Writing Tools by switching backend from Private Inference to Gboard Server mode, resolving failures on non-Pixel devices.
    - Added missing stable entrance, replace button, context opt-in, streaming UI, and model version configuration flags.
    - Corrected SharedPreferences overrides to disable PI override and force Gboard Server backend type.
- `Reddit`:
    - Added `Open system share sheet` patch to bypass the in-app bottom sheet and open the native system share sheet directly.
    - Added `Hide interactive posts` patch to hide Developer Platform game and interactive posts from feeds.
    - Fixed feed auto-scroll button appearing on top of search and typeahead results screens.
- `YouTube`:
    - Fixed view count badge on Home cards that already show view count text after loading in another list.
    - Prevented feed scrolling stutters by moving card element analysis off the main thread.
    - Improved AI channel filter handle matching with case-insensitive and non-ASCII character support.
    - Preserved custom playback speed for downloaded music videos.
- `YouTube Music`:
    - Fixed miniplayer gray background flash on cold app startup.
    - Added `Disable swipe to change track` patch to prevent accidental track changes while scrolling.
    - Enhanced local TTML song lyrics search and display.
- `Instagram`:
    - Added `Send keyboard GIFs` patch allowing direct sending of animated GIFs from the keyboard's GIF picker in direct messages.
- `Upstream Sync`:
    - Synchronized `morphe-patches` and `morphe-patches-library` submodules with latest `dev` branch commits.
    - Verified all supported applications against upstream repositories.

## 4.4.4

- `Instagram`:
    - Updated patch suite compatibility for Instagram 456.0.0.53.78.
    - Restored story download options by updating the story menu label fingerprint to target the active ReelOptionsOverflowHelper with Activity context.
    - Fixed story menu row construction by providing non-null default empty strings for text parameters.
    - Restored double-tap-to-like disable hook on Reels by adding gesture listener fallback for purged debug strings.
    - Modernized Meta AI hiding for Instagram 456 by evaluating and intercepting MobileConfig flags across concrete unsafe context evaluators.
    - Updated Reels Meta AI Litho render component and AI Discovery menu hooks to anchor on modern bytecode resource IDs and summary flags.
    - Refined view hider traversal to properly inspect Litho view hierarchies for Meta AI elements without prematurely skipping component hosts.
- `Gboard`:
    - Ported AI Writing Tools patch enabling proofread, rewrite stylization, cooperative mode, and smart edit voice commands.
    - Added Advanced Voice Typing patch enabling Next Generation Assistant consolidated dictation stack and longform speech input.
    - Added Accessibility Layout patch supporting physical keyboard simulation.
- `Maintenance`:
    - Dropped Facebook, Kick, and Twitch patches to streamline bundle maintenance overhead.
    - Synchronized all retained supported apps (YouTube, YouTube Music, Reddit, Spotify, Proton VPN, Gboard, Discord, LinkedIn, Google Maps, Stremio) with upstream developments.

## 4.4.3

- `Spotify`:
    - Suppressed all premium upsell banners, cards, promotional nudges, and upgrade dialogs without affecting playback or existing features.
    - Enabled `Hide ad views` by default and expanded view/layout markers to target all modern upsell widgets (`upsell`, `nudge`, `promo_v1`, `promo_v3`, `live_upsell`, `premiumbenefitslist`, `premiumofferplan`, `now_playing_bar_promo_indicator`).
    - Intercepted dynamic visibility toggles on ad and upsell components to prevent promotional cards from appearing after feed loading.
    - Expanded home feed structure filters in `Hide ad sections` to remove promotional banners, campaign carousels, and full-bleed banner elements.
    - Enabled `Hide context menu upsells` by default to strip Premium menu entries across tracks, albums, and playlists.
    - Added preview message interception to `Block popup ads` to block promotional bottom sheets and modal popups.
- `Upstream Verification`:
    - Checked all supported applications (Reddit, YouTube, YouTube Music, Facebook, Instagram, Gboard, Discord, Twitter, LinkedIn, Proton VPN, Gmail, Google Discover, Kick, Twitch, Stremio, and VLC) against upstream repositories.

## 4.4.2

- `Reddit`:
    - Added feed auto-scroll with configurable delay and auto-skip.
    - Added tablet grid feed enabling responsive multi-column layout on larger screens.
    - Added share post content feature to easily export post text and markdown.
    - Added post flair filters and keyword filtering support.
- `YouTube Music`:
    - Added queue likes filter to sort and manage liked tracks directly within the active playback queue.
    - Enhanced third-party lyrics support with smoother sweeping animations, duet line alignment, and refined timing precision.
- `YouTube`:
    - Added Android Auto parked mode playback support.
    - Enhanced DeArrow title formatting and cleanup.
    - Added configurable glass navigation bar margin and floating room settings.
    - Added support for opening post images in full-screen viewer.
- `Facebook`:
    - Ported `Hide reactor names` from upstream to hide the friend summary line naming who reacted under posts while preserving the plain reaction count.
    - Synchronized news feed and reels media filters with latest upstream updates.
- `Upstream Sync`:
    - Merged upstream dev updates across Reddit, YouTube Music, and YouTube extensions.

## 4.4.1

- `Facebook`:
    - Ported `Hide reaction bubbles` from upstream to remove friend reaction overlays and repost bubbles on news feed media.
- `Maintenance`:
    - Dropped experimental Telegram target suite to maintain overall bundle stability.
    - Synchronized runtime module integration with NexFusion Manager 4.4.1.

## 4.4.0

- `Telegram`:
    - Added dedicated NexFusion settings panel positioned directly above Settings > Accounts separating profile settings.
    - Standardized branding to exact NexFusion casing across dialog headers, action pills, popup menu options, and shortcuts.
    - Added top action pill, three-dots popup menu shortcut, and version footer integrations for quick in-app settings access.
- `YouTube`:
    - Split "Hide Chapters" and "In this video" button into separate toggleable settings.
    - Resolved "Hide Gift button" visibility on experimental YouTube targets.
    - Resolved fullscreen "Hide Ask button" behavior.
    - Fixed miniplayer suppression behavior on the search results page.
    - Inlined single-use methods and consolidated playback helpers.
- `Reddit`:
    - Fixed link sanitizer so shared links are cleanly shortened without injecting tracking share IDs.
    - Resolved "Start as guest" login screen prompt on Reddit 2026.44.0 and newer versions.
    - Added sidebar customization toggles to hide Popular, Latest, Discover communities, and Start a community.
- `YouTube Music`:
    - Updated glass navigation bar arrangement and lyrics search integration.
- `Patches Library`:
    - Upgraded patches library with bounded memory logging and CharSequence emptiness helpers.

## 4.3.21

- `Telegram`:
    - Added native in-app NexFusion Settings dialog accessible from chat list title long-press, native Settings screen entry row, bottom navigation tab, version footer, and launcher shortcut.
    - Added persistent toggles and preference guards across all Telegram patches (privacy, ad blocking, media downloads, interface customizations, and look & feel tweaks).
- `Gboard`:
    - Removed AI writing tools patch and Phenotype flag overrides.
    - Guarded preference interception against non-target preference files to protect internal Gboard data stores.
- `Instagram`:
    - Updated Meta AI MobileConfig flags for Instagram v455 and v456 compatibility.

## 4.3.20

- `Instagram`:
    - Shifted story download options in the "About this story" menu to display directly below story attribution rows (audio, effects, stickers) rather than above them.

## 4.3.19

- `Instagram`:
    - Resolved cold startup delays and main thread blocking during app initialization by restricting MobileConfig evaluation fingerprints to concrete manager classes and eliminating unconstrained DexKit scans.
    - Isolated UI and DexKit patch execution to the main application process, preventing background services (such as `:fbns`) from competing for cache locks or triggering DexKit rescan freezes.
    - Fixed force close when opening the story options menu to download a story by setting augmented row items to the correct method argument index.
    - Resolved `NoSuchElementException` in post download options menu by safely looking up menu style enum constants.
    - Suppressed Reels Meta AI Litho render pills (`ClipsMetaAiPillComponent_render`) and creation prompt chips.
    - Suppressed Reels More menu AI Discovery ("Ask Meta AI") options gate.
    - Extended view hider to scroll change events so views scrolled into view are hidden immediately without waiting for layout.
    - Added patch to hide unread story rings from profile pictures outside the Home stories tray.
- `Gboard`:
    - Added Gboard 18.6.3 native split readiness check for Advanced Voice Typing.
    - Added screen rotation grace window to Rambler voice typing, preventing session deactivation during orientation changes.
    - Fixed Rambler dictation to prevent dropped repeated phrases and avoid overwriting preceding text.
    - Enforced Gboard server backend for AI Writing Tools and disabled incompatible local AICore backend overrides.
- `Facebook`:
    - Retained user-hidden posts across pull-to-refresh feeds.
    - Filtered duplicate touch dispatches in Saved reels viewer.
- `Telegram`:
    - Added link preview redirection patch for embed-friendly services.
    - Hardened screenshot allowance by stripping secure window flags across view layout parameters.
- `Upstream Sync`:
    - Synchronized morphe-patches to v2.3.0 and morphe-patches-library to v2.3.0-dev.1.
    - YouTube:
        - Added setting to force 1440p and 4K downloads for low end or older devices.
        - Added 1440p and 2160p (4k) video quality to in-app downloading.
        - Added "Show download in video menus" setting for video menus that have no download item.
        - DeArrow: added title and thumbnail submission and voting; display DeArrow icon on titles with thumbnail-only replacements.
        - Added push notification debugging support.
        - Added queue actions to video thumbnails.
        - Enhanced Ambient Mode: added "Light smoothing" and "Light blur" settings; resolved fullscreen toggle interaction.
        - Fixed "Stable volume" visibility in player flyout menu when disabled.
        - Fixed auto-caption behavior on Shorts.
        - Fixed feed card and Shorts card spacing and YouTube Premium promotion hiding for newer A/B tests.
        - Fixed playlist drag handles and reorder behavior across non-English locales.
        - Fixed Shorts playback advance after live streams with live chat.
        - Fixed Explore menu item hiding in Home More tab.
        - Resolved Mobile Web renderer crash recovery and PoToken initialization in video stream spoofing.
        - Resolved segmented dislike button empty spacing when dislikes fail to load.
        - Fixed download button localization in post image downloads.
    - YouTube Music:
        - Added third-party lyrics providers: Genius, LRCLIB, and Musixmatch support.
        - Added setting to reload lyrics by tapping the lyrics panel header.
        - Added real-time sync with offset adjustments for third-party lyrics.
        - Added support for translate and romanize lyrics.
        - Added "Remember video quality" patch for music videos.
        - Added "Open system share sheet" patch.
        - Fixed crash when third-party lyrics trim and update cache.
        - Fixed background playback pause when connecting or disconnecting Bluetooth devices.
        - Added experimental support for version 9.46.51.
        - Fixed Jam queue sharing crash on version 9.46.
        - Kept Play button of Liked music above glass navigation bar.
    - Reddit:
        - Added in-app Reddit app icon selector.
        - Redesigned Morphe settings screen to match Reddit design language.
    - Shared & Library:
        - Updated CharSequence emptiness helpers and modernized StringRef handling.
        - Memory leak cleanup, inspection modernizations, and string check optimizations.

## 4.3.18

- `NexFusion` 4.3.18:
    - Upstream Patches Sync (v2.3.0-dev.5):
        - YouTube:
            - Fixed Watch later button alignment with duration badge in card feed layout.
            - Enhanced Ambient Mode: added "Light strength", "Light smoothing" and "Light blur" settings and extended light illumination behind comments and auxiliary panels.
            - Spoof video streams: resolved Mobile Web playback errors after Shorts, resolved OOM during fast/high-quality playback, and restored proper re-use of Mobile Web client.
            - Fixed background audio mute after another player stops playback.
            - Updated AV1 stream support for VR and visionOS experimental clients.
            - Fixed empty status bar rendering above video player without edge-to-edge top bar.
            - Fixed feed card and Shorts card layout spacing for accounts in newer A/B tests.
            - Fixed "Hide video labels" for newer A/B test feed cards (Auto-dubbed, Hyped).
        - YouTube Music:
            - Added `Pause when muted` patch.
            - Added "Replace shuffle with loop button" setting to Media notification controls.
            - Fixed `Play album songs` to ignore 'Don't play music videos' setting exclusively while albums are playing.
        - Shared & Settings:
            - Fixed crash when opening list preferences containing new indicator entries.
            - Synced upstream gradle dependencies and protobuf runtime.

## 4.3.17

- `NexFusion` 4.3.17:
    - Reddit:
        - Fixed Choose App Icon picker: made icon list rows directly clickable with touch feedback and blocked descendant focus capture, ensuring custom app icons (Alien Blue, Doge, Anime, Retro, etc.) are instantly selectable with a single tap.
        - Added automatic app restart confirmation upon selecting a custom app icon to apply the launcher component alias immediately.
        - Fixed edge-to-edge transparent navigation bar on Android 11+ (API 30+ / Android 16) by applying `window.setDecorFitsSystemWindows(false)`.
        - Fully balanced dialog button layout (Cancel and OK equal 1:1 width) and single-tap responsiveness across all Morphe confirmation dialogs.
    - YouTube / YT Music:
        - Fixed Morphe settings preference list loading: dynamically attach NexFusion runtime preferences (`PreferencesKt.getPreferences()`) into `AbstractPreferenceFragment`, ensuring all 12 preference categories (About, Ads, DeArrow, Feed, General, Player, Shorts, Seekbar, Swipe controls, SponsorBlock, Misc, Video) render with their icons and sub-preferences.
        - Enhanced resource packaging task (`CopyResourcesTask`) to bundle all necessary XML preferences and layout resources.
    - All Apps / Dialogs:
        - Enforced `FOCUS_BLOCK_DESCENDANTS` and direct item click handling on `CustomDialogListPreference` dialogs across all apps so every dialog list row responds immediately on single tap.

## 4.3.16

- `NexFusion` 4.3.16:
    - UI / Dialogs:
        - Fixed dialog button layout misalignment in `CustomDialog`: dialog action buttons in horizontal rows (such as Cancel / OK) now have equal, balanced widths (`weight = 1.0f`) instead of lopsided proportional widths based on text length.
        - Fixed dialog button responsiveness: explicitly set `setFocusable(false)` and `setFocusableInTouchMode(false)` on dialog buttons so Cancel, OK, and Neutral buttons immediately respond to a single tap without requiring a focus tap first.
    - Settings & Toggles:
        - Fixed preference toggle responsiveness in modern Compose Reddit settings (`RedditSettingsStyle`): attached touch listener and widget-frame click forwarding so tapping the switch directly, tapping the widget frame, or tapping anywhere on the row toggles immediately without dead zones.
        - Ensured confirmed setting dialog changes (`SettingChange.saveConfirmed`) immediately update the preference UI state.
    - Reddit:
        - Fixed `RedditUnlockPremium` on Reddit `2026.45.0+`: hooked `MyAccount` (logged-in user account), client `User` protobuf model (`getHasPremium`, `isPremiumSubscriber`), Snoovatar avatar `SubscriptionState.isPremium`, and `Snoovatar` gear getters, and un-gated `AppIcon` model so custom app icons and premium perks work as expected.
        - Verified all fixes on physical device with Reddit `2026.45.0`.

## 4.3.15

- `NexFusion` 4.3.15:
    - Reddit:
        - Fixed unclickable preferences (switches, dialogs, list preferences) in Morphe settings on Reddit `2026.25+` / `2026.45.0+`:
            - Enforced `FOCUS_BLOCK_DESCENDANTS` and `setItemsCanFocus(false)` on both `ListView` and preference row containers to prevent `AbsListView` from dropping item clicks (`TOUCH_MODE_DONE_WAITING`).
            - Stripped focus, text selection, and click consumption from title and summary TextViews so touches are properly routed to preference click handlers instead of triggering text selection / IME.
            - Attached row-level click dispatching to reliably invoke `ListView.performItemClick()` with haptic feedback, debouncing, and preference execution.
        - Verified full click and toggle functionality on physical device with Reddit `2026.45.0`.

## 4.3.14

- `NexFusion` 4.3.14:
    - Reddit:
        - Fixed crash when opening Reddit settings on `2026.30+` by eliminating ClassLoader mismatch on the Compose settings row (`som0.l`), dynamically proxying `kotlin.jvm.functions.Function0` through Reddit's host ClassLoader and omitting the leading icon composable to match native Reddit settings styling.
        - Verified full functionality on physical device with Reddit `2026.45.0`: dedicated Morphe settings row opens cleanly under General settings without replacing 'Privacy policy'.

## 4.3.13

- `NexFusion` 4.3.13:
    - Reddit:
        - Fixed `UserSettingsRegistryConstructorFingerprint` and `PrivacyPolicySettingRowContentFingerprint` matching with `@StrictQuery` filtering on Reddit `2026.45.0+`, preventing DexKit multiple candidate exceptions so the dedicated Morphe settings row is reliably registered in `UserSettingsRegistry`.
        - Added dynamic modern Compose settings styling (`RedditSettingsStyle.isModernStyle`) hook for Reddit `2026.25+` themes and dialogs.
        - Added resilient Compose row key detection across fields and getter methods for `key_pref_morphe`.
        - Enhanced `ExtensionResourceHook` to track foreground activity references across `onActivityCreated` and `onActivityResumed` ensuring `Utils.getActivity()` is always valid when presenting settings dialogs.

## 4.3.12

- `NexFusion` 4.3.12:
    - Reddit:
        - Implemented dedicated Morphe settings row on `2026.30+` without replacing 'Privacy policy' (`#4806`), registering a distinct Compose row in `UserSettingsRegistry` with the Morphe gear icon and click routing.
        - Overhauled `TransparentSystemNavBar` to hook concrete `PhoneWindow` (`setNavigationBarColor`, `setNavigationBarContrastEnforced`), zero Reddit's internal edge-to-edge navbar spacer, and configure `LAYOUT_HIDE_NAVIGATION` window flags.
        - Overhauled `RedditUnlockPremium` to hook account getters (`getHasPremium`, `isPremiumSubscriber`, `getHasPremiumAvatarTreatment`, `getHideAds`, expiration timestamps), `AccountPreferences$PremiumPreferences`, and `AppIcon` model classes (`getIsPremium`, `hasIsPremium`).
        - Enabled `ExtensionResourceHook` for Reddit to properly initialize Morphe extension assets and drawables across all activities.

## 4.3.11

- `NexFusion` 4.3.11:
    - Reddit:
        - Added dedicated Morphe settings row without replacing 'Privacy policy' on `2026.30+` (`#4806`).
    - Twitter / X:
        - Added timeline startup trim suppression (`android_xlite_home_timeline_start_trim_entries_to_keep` & `android_xlite_home_timeline_start_trim_min_entries`) to preserve home timeline position on launch across NewX 12.43.0+ (ported from Piko).
    - Upstream Submodules:
        - Synced `morphe-patches` with upstream `dev` branch (`d23553329`, `v2.3.0-dev.4`).
        - Synced community translations across all supported apps and languages.

## 4.3.10

- `NexFusion` 4.3.10:
    - YouTube:
        - Added "Glass minimal miniplayer" option and support (`#4801`) with clipped seekbar under the glass bar.
        - Added "Show in picture-in-picture" setting for Niconico comments (`#4816`).
        - Added "Show feed thumbnail likes next to view count" in Return YouTube Dislike (`#4776`).
        - Fixed media session stop causing media notification and background audio drops when another player stops the session (`#4762`).
        - Fixed swipe controls triggering volume or brightness changes when swiping on the On-the-go panel (`#4609`).
        - Fixed empty band above navigation bar when feed behind flag is active without translucent navigation bar (`#4797`).
        - Fixed video playback loop on Android VR Experimental (`#4791`).
        - Fixed enhanced Ambient mode turning black above/below player on its way to miniplayer and delayed lighting on filter chips (`#4811`, `#4813`, `#4789`).
        - Merged and stabilized official "Mobile Web" client video stream spoofing (`#4764`).
    - Reddit:
        - Modernized Morphe settings UI and dialog styling for Reddit `2026.25+` (`#4803`).
    - Telegram:
        - Upgraded "Bypass channel restrictions" (`TelegramBypassRestrictions`) to unlock Copy, Save, Share, and Forward across protected messages, restricted channels, and private chats.
        - Cleared no-forwarding flag on message owners dynamically in memory.
    - Facebook:
        - Ported full-screen and landscape reel fill with pinch-to-zoom controls and updated story topic scroll-past tracking from Hushfacebook.
    - Instagram:
        - Ported swipe-to-profile from author row on reels off the Reels tab and painted burn-in shift border strips black from HushGram.
    - Gboard:
        - Added Frosted Glass & Navigation Bar FAQ action and troubleshooting guide to Advanced Settings dialog.
    - Upstream Submodules:
        - Synced `morphe-patches` with upstream `dev` branch (`79059b0c8`).
        - Synced `morphe-patches-library` with upstream `dev` branch (`60c45dc` / `bc87ff1`).

## 4.3.9

- `NexFusion` 4.3.9:
    - YouTube Music:
        - Added "Disable auto captions" patch (`DisableAutoCaptions`) to prevent captions from automatically enabling when a video starts while retaining manual caption toggles.
        - Added retention of SponsorBlock segments for offline music and video playback (`#4768`).
        - Fixed third-party lyrics minor bugs (`#4709`).
        - Adjusted downloads in-app export string.
    - YouTube:
        - Added "Fullscreen playlist panel" patch (`FullscreenPlaylistPanel`) to display playlist panels over the fullscreen player on tablets without exiting fullscreen.
        - Added "Autoplay control" patch (`AutoplayControl`) with bottom overlay button, configurable autoplay mode (Auto, Single, Off), and customizable Mix stop count.
        - Added "Playlist button" patch (`PlaylistPanelButton`) in player top controls to quickly open the active playlist panel via command router.
        - Enhanced "Playback speed" dialog button: tap to cycle through custom speed list, tap and hold to open speed menu (`#4656`).
        - Fixed "Back button exits the feed" on YouTube 21.45+ (`ee58c03bd`).
        - Fixed recommended downloads quality restriction (`#4769`).
        - Fixed enhanced Ambient mode light rendering and two-column tablet layout (`#4747`, `#4748`, `#4749`).
        - Restored device files search for GmsCore support (`#4725`).
    - Reddit:
        - Added experimental support for Reddit `2026.46.0` with updated post content and NSFW dialog fingerprints.
    - Upstream Submodules:
        - Synced `morphe-patches` submodule with upstream `dev` branch (`v2.3.0-dev.3`).
        - Synced `morphe-patches-library` submodule with upstream `dev` branch.

## 4.3.8

- `NexFusion` 4.3.8:
    - Gboard (`com.google.android.inputmethod.latin`):
        - Hardened flag override retention across GMS Phenotype sync cycles and background service restarts.
        - Synchronized all boolean flag overrides directly into dynamic SharedPreferences overrides.
        - Intercepted `SharedPreferencesImpl.EditorImpl` write operations (`putBoolean`, `putString`) to prevent Gboard and Google Play Services from resetting enabled features to `false`.
        - Enhanced `SharedPreferencesImpl.getAll()` and `contains()` hooks so Gboard theme and flag loaders consistently read active patch preferences at runtime.
        - Expanded Material 3 Belka rounded keycap preferences across all UI flag variations (`belka_rounded_keyboard`, `belka_ui`, `belka_background`, `more_pill_keys`, `enable_rounded_key_by_default`, `rounded_key_banner`, `rounded_key_prompt`).

## 4.3.7

- `NexFusion` 4.3.7:
    - YouTube Music:
        - Added "Open system share sheet" patch and setting to open Android's native share sheet for songs, playlists, and artists.
        - Added "Remember video quality" patch with Wi-Fi and mobile default quality preferences and toast notifications.
    - YouTube:
        - Merged upstream Morphe dev (v2.3.0-dev.2 updates).
        - Ported Spoof Video Streams "Mobile Web" client (`bb647062a`).
        - Ported visionOS 1.06 experimental client and pcm2 server A/B test stream fix (`0306f45b1`, `6597ba81f`).
        - Fixed loop count behavior when using the loop video button.
    - Reddit:
        - Ported "Hide videos for you" patch (`0cd6659`) to remove video recommendation carousels between feed posts.
        - Added support for Reddit 2026.45.0.
    - Facebook:
        - Added "Hide reposts" patch to filter shared posts out of the news feed.
        - Added "Hide repost button" patch to hide the two-arrows repost action button under feed posts and reels sidebar (Facebook 587+).
    - Telegram:
        - Added "Allow screenshots" patch (`TelegramAllowScreenshots`) to allow taking screenshots and screen recording in secret chats, restricted channels, view-once media, and message cells.
    - Instagram:
        - Added "Start feed videos with sound" patch (`StartFeedVideosWithSound`) respecting ringer mode and media volume.
    - CI & Repository Maintenance:
        - Streamlined CI pipeline with auto-cancellation for duplicate beta workflow runs.

## 4.3.6

- `NexFusion` 4.3.6:
    - Maintenance & CI:
        - Fixed `DeArriwPatch.kt` naming typo to `DeArrowPatch.kt`.
        - Streamlined CI release pipeline, cutting release build time from 8+ minutes to under 1 minute.
        - Optimized DexKit single-version targeting and pruned obsolete local APK fixtures.
        - Updated upstream Morphe patches submodule with GitHub Actions release workflow validation fixes.
        - Resolved duplicate `beta` workflow executions without cancellation errors.

## 4.3.5

- `NexFusion` 4.3.5:
    - YouTube & YouTube Music Settings:
        - Added "Mark all settings as seen" (`morphe_settings_new_indicator_clear`) and "Highlight new settings" (`morphe_settings_new_indicator_days`) settings to Miscellaneous preferences across YouTube and YouTube Music to remove all new setting indicator dots with one tap.
        - Added "Show Morphe setting icons" (`morphe_show_menu_icons`) and "Settings search history" (`morphe_settings_search_history`) to General settings.
        - Added language preference (`morphe_language`) to Miscellaneous settings.
    - YouTube Enhancements:
        - DeArrow: Added Glide image model hook (`getImageModel`) to dynamically bypass cached thumbnails when tapping the DeArrow icon to toggle between original and crowdsourced thumbnails.
        - Ambient Mode: Added "Dim while scrolling" (`morphe_enhanced_ambient_mode_dim_while_scrolling`) and "Dim duration" (`morphe_enhanced_ambient_mode_dim_duration`) seekbar settings to Enhanced Ambient mode.
        - Shorts: Added "Hide Shorts push notifications" (`morphe_hide_shorts_notifications`) setting to Hide Shorts components.
    - YouTube Music Enhancements:
        - Added "A-B loop" (`morphe_music_ab_loop`) and "Disable audio ducking" (`morphe_music_disable_audio_ducking`) toggles to Player settings.
        - Added "Always play the song version" (`morphe_music_auto_song_version`) and "Enable audio/video switch" (`morphe_music_enable_audio_video_switch`) settings to Player settings.
        - Added "Hide 'You may also like' section" (`morphe_music_hide_you_may_also_like_section`) and "Hide 'Your downloads' shelf" (`morphe_music_hide_your_downloads_shelf`) to Feed settings.
    - Upstream Morphe Patches Sync (v2.3.0-dev.2):
        - Merged upstream `SpoofVideoStreamsPatch` fix for feed video inline playback preventing `isOfflinePlayerResponse failure` errors.

## 4.3.4

- `NexFusion` 4.3.4:
    - Upstream Morphe Patches v2.3.0-dev.1 & Library v2.2.0-dev.5 Sync:
        - Merged upstream `dev` updates into `morphe-patches` and `morphe-patches-library` submodules.
        - Preserved `AdsFilter` Shorts feed ad blocking (`Endpoint.REEL`) without compromising YouTube Watch History or Library functionality.
        - Fixed `RememberVideoQualityPatch.kt` type casting for Kotlin compiler compatibility with upstream changes.
        - Added cross-classloader message serialization in `BaseInAppDownloadsPatch.java`.
    - Instagram 455.0.0.51.72 Compatibility:
        - Updated `storyMenuSheetMethod` fingerprint matcher to dynamically detect story bottom sheet launcher methods with variable parameter counts, supporting Instagram 455's 8-parameter signature while preserving backwards compatibility across versions 451 through 453.
        - Added dynamic argument index resolution for story rows in `DownloadPatches.kt`.
    - Discord 353.11+ Compatibility:
        - Updated Discord privacy test verification to recognize 56 legacy internal jank/analytics classes retired in Discord 353.11+, verifying all 74 core privacy targets (Sentry, AppsFlyer, Ads, and React Native bridge entry points).
        - Preserved graceful handling for optional patches across Discord releases.
    - Test Suite & Resource Management:
        - Implemented `AutoCloseable` in `ApkContext` to reliably close DexKit and Jadx resources after test runs.
        - Increased test worker heap limit to prevent out-of-memory errors during large multi-dex APK analysis.

## 4.3.3

- `NexFusion` 4.3.3:
    - YouTube Shorts Feed Ad Elimination:
        - Restored `AdsFilter.hideShortsAds(osName)` Automotive OS spoofing specifically for `Endpoint.REEL` (`reel_watch_sequence` and `reel_item_watch`), eliminating sponsored ad reels between videos in the Shorts feed.
        - Added `clientContextHookPatch` dependency and registered `Endpoint.REEL` context hook in `HideAdsPatch.kt`.
        - Isolated OS spoofing strictly to Shorts endpoints (`REEL`), preserving standard client context on `BROWSE`, `GET_WATCH`, `NEXT`, and `PLAYER` so YouTube Watch History and Library shelves remain fully functional.

## 4.3.2

- `NexFusion` 4.3.2:
    - Upstream Morphe Patches v2.2.0 Sync:
        - YouTube Music: Integrated third-party lyrics improvements (spring scroll physics, instrumental gap indicators, retimed sync, jump-to-current button), crossfade normalization fixes, and in-app playlist download improvements.
        - YouTube: Added `LoopCountPatch` (configurable repeat count before advancing to next video), Return YouTube Dislike feed card placement fixes, background playback notification fixes when thumbnails lag, Litho filter spacing fixes, Ambient mode fixes, and ad pre-roll deferral updates.
        - Watch History Fix Preserved: Maintained clean endpoint filtering in `AdsFilter.java` without Automotive OS identity spoofing.
    - Signature Spoofing Enhancements (Morphe Library v2.2.0-dev.4):
        - Added spoofing for installed packages and preserved original signatures across companion applications.
    - Reddit:
        - Ported `Hide search answers preview` (`HideSearchAnswersPreview`) from adobo v1.7.0, hiding the Reddit Answers preview section at the top of search results.
    - Gboard:
        - Added an `InputConnection` text commit sanitizer in `GboardEditingHook.kt` to strip leaking XML resource tokens (e.g. `?attr/` or escaped `\?` / `\؟`) from symbol keys into committed text.

## 4.3.1

- `NexFusion` 4.3.1:
    - YouTube Watch History Restored:
        - Removed Automotive OS identity spoofing from ad-blocking hooks, resolving the issue where watch history and recent library shelves were disabled by backend services.
        - Preserved complete client-side video, feed, and Litho ad elimination.
    - Spotify Patch Suite:
        - Integrated comprehensive ad-blocking and interface cleaner suite based on pablobaro-morphe-patches.
        - Disabled playback ad breaks and audio interstitial ads via Cosmos Esperanto service calls.
        - Blocked fullscreen promotional popups, brand-ad feed cards, and now-playing view ad banners.
        - Removed the bottom navigation Premium tab and eliminated context menu promotional upsells.
        - Sanitized sharing links by stripping query tracking parameters.
    - Dynamic Runtime Bytecode Compatibility:
        - Ensured full version-agnostic compatibility for Spotify across client releases.
        - Corrected navigation tab set fingerprint resolution to reliably identify bottom navigation containers.
        - Guarded optional widget and unplayable track anchors to prevent startup exceptions on newer versions.

## 4.3.0

- `NexFusion` 4.3.0:
    - libxposed API 101 & 102 Compatibility:
        - Migrated bundle codebase to link cleanly against `io.github.a092devs.nexfusion.compat.*`.
        - Support for both **API 101** and **API 102** environments.
        - Verified all 22 patch modules compile and pass 100% unit tests against target app binaries.
    - YouTube Ad-Blocking & Sponsored Feed Elimination:
        - Hooked `::BuildClientContextIsAutomotive` in `HideAdsPatch.kt` to force client context OS spoofing via `AdsFilter.hideAds(boolean)` at process creation, completely eliminating sponsored feed ads, promotional carousel cards, and video playback advertisements.
        - Restored Android Automotive client context OS spoofing across all InnerTube endpoints (`BROWSE`, `SEARCH`, `NEXT`, `GET_WATCH`, `PLAYER`, `REEL`).
    - Upstream Submodule & Extensions Sync (Morphe v2.2.0-dev.5):
        - Ambient Mode: Fixed black band under the player upon scrolling ([#4610](https://github.com/MorpheApp/morphe-patches/issues/4610)) and white comment box in Enhanced Ambient mode ([#4603](https://github.com/MorpheApp/morphe-patches/issues/4603)).
        - Video Action Buttons: Fixed portrait action bar "Ask" button filter.
        - SponsorBlock: Fixed edge case where video would not complete after skipping a segment at the end.
        - Stream Spoofing: Added Android VR experimental client and fixed stream buffering config.
        - YouTube Music: Fixed LRC lyrics with line timestamps detected as unsynchronized ([#4611](https://github.com/MorpheApp/morphe-patches/issues/4611)).
        - Layout Components: Fixed Channel tab filter with Home tab leaving Home feed blank on 21.44+.
    - YouTube Glass Navigation Bar & Seekbar:
        - Fixed `CustomSeekbarThumbPatch` method hook recursion to eliminate application startup crashes.
        - Corrected the `getFloatingRoom()` invocation signature in `NavigationBarPatch` to properly resolve dynamic padding on translucent navigation bars.
        - Fine-tuned custom seekbar thumb vertical nudge alignment and color loading.
    - Cross-App Runtime Patch Hardening:
        - Reddit: Ported `HighQualityAvatars` to load uncompressed full-resolution user profile icons and Snoovatars; ad-blocking, AutoMod comment removal, and collapsed comment persistence.
        - X (Twitter): Corrected Twitter/X telemetry blocking by eliminating non-void return stubbing in logger singletons, preventing crashes during app initialization.
        - Instagram: Wrapped cross-surface ad injector hooks in `runCatching` safeguards for stability across dynamic APK variations.
    - CI & Build Optimization:
        - Skipped redundant unit tests on `main` branch pushes to conserve GitHub Actions resources while preserving complete unit test validation on `beta` and pull requests.

## 4.2.12

- `NexFusion` 4.2.12:
    - YouTube Fixes & Feed Optimizations:
        - Resolved YouTube Shorts feed advertisements by hooking the `REEL` endpoint (`reel/reel_item_watch` and `reel/reel_watch_sequence`) with dynamic client context OS spoofing.
        - Fixed seekbar color picker crash when resetting color values in preferences.
    - LinkedIn Patch Suite Modernization:
        - Modernized patch architecture to support the latest LinkedIn releases.
        - Added feed customization options to hide sponsored/promoted posts, hide suggested posts and channels, hide job recommendations in feeds, and suppress premium promotional upsells.
        - Added navigation controls to customize navigation bar items and toggle floating action button visibility.
        - Added profile viewer enhancements including anonymous browsing mode and suppressing profile view analytics prompts.
    - Application Registry & Testing:
        - Verified clean removal of deprecated targets across patch registry.
        - Added comprehensive unit test coverage for ProtoEditor and LinkedIn runtime patch components.

## 4.2.11

- `NexFusion` 4.2.11:
    - Application Registry Cleanups:
        - Removed Facebook Wakizashi (`com.facebook.wakizashi`) from supported targets.
    - Twitch Enhancements:
        - Added "Auto-claim channel points": automatically claims channel points and community bonus chests as soon as they appear in live chat.
        - Added "Show deleted chat messages": preserves deleted and timed-out chat messages in stream chat.
    - Google Photos Updates:
        - Extended Pixel feature spoofing with future-proof system feature masks (covering 2026 and 2027 Android platform releases).
    - Proton VPN Enhancements:
        - Added "Show free server locations": allows free tier users to browse, search, and directly connect to free server locations/countries (Netherlands, United States, Japan, Romania, Poland) instead of random assignment.
        - Added "Unlock connection preferences": unlocks default protocol selection (WireGuard, OpenVPN UDP, OpenVPN TCP, Stealth) and profile settings on free plans.
        - Added "Disable in-app update checks": suppresses in-app update prompts and version checks.
        - Enhanced "Remove server change delay": eliminates server switch cooldowns and enables client-side server switching features.
    - Reddit Enhancements:
        - Added "Media viewer black background": renders pure AMOLED black in full-bleed media viewer.
        - Added "Hide communities shelf": hides suggested and related community recommendations in subreddits.
        - Added "Hide Trending shelves": hides trending carousels from search and feeds.
        - Added "Hide Ask button": removes the Ask button from the search bar.
        - Added "Disable modern home": disables modern home revamp on supported versions.
        - Added "Remember collapsed comments": preserves collapsed comment states across sessions.
        - Added "High quality avatars": loads Snoovatars and user profile icons in uncompressed full resolution instead of downscaled previews.
    - YouTube Full Seekbar Customization & Upstream Sync:
        - Fixed "Reset color" failure and exception handling in seekbar color picker preferences.
        - Implemented dynamic runtime hooks for seekbar primary/accent colors, linear gradient shaders, and TimeBar scrubber thumb rendering.
        - Ported full suite of seekbar customization toggles matching official dev branch.
        - Cleaned up settings hierarchy so Morphe displays directly in Settings root.
        - Fixed chapter skip double-tap: two-finger double-tap seeks instead of skipping chapters on accounts where server config turns chapter skip off.
        - Fixed Return YouTube Dislike (RYD): restored feed thumbnail like count on multi-video container rows (such as the _Videos_ and _Live_ channel tabs).
        - Video Codec Fallback: default to VP9 codec for devices lacking AV1 hardware decoding.
    - Gboard Enhancements & Ported Patches (v4.2.0 / v4.3.0-dev.1):
        - Added "Keypress vibration intensity control": unlocks hardware `VibrationEffect` vibration strength slider on Android 11+ (API 30+).
        - Added "Terminal paste & auto select-all": fixes paste shortcuts in raw terminal input fields (e.g. Termux) via direct InputConnection commits, and automatically selects all text before copy/cut when no selection is present.
        - Added "G Logo on Spacebar": renders the Google G logo icon on the spacebar with clean keycap centering.
        - Added "Split keyboard on all devices": unlocks split keyboard layout mode across standard phones, foldables, and tablets.
        - Added "Developer options & internal flags": enables Gboard's internal developer options and experimental feature flag menus in settings.
        - Added "Backup & Restore settings": enables personal dictionary, preferences, and custom theme backup and restore options.
        - Enhanced Rambler Voice Typing: ensures pending session reset callbacks execute on speech conclusion, eliminating lingering colored light bar artifacts and immediately restoring standard suggestion predictions.
    - YouTube Music Upstream Sync:
        - Extended version compatibility checks up to 9.45.51.

## 4.2.10

- `NexFusion` 4.2.10:
    - Upstream YouTube Sync (v2.2.0-dev.1):
        - Added "Custom seekbar thumb" setting: customize the seekbar scrubber thumb with custom images, animated GIFs, scale types, and visibility controls.
        - Fixed seekbar thumbnail preview: resolved visual artifact where the seek preview shows a strip of the previous frame on its left side while scrubbing.
        - Improved Niconico flying comments: prevent comments from colliding into each other across screen tracks, and fixed chat status messages appearing as comments.
    - Upstream YouTube Music Sync:
        - Fixed Downloads page header matching on older YouTube Music versions.
    - Community Translations:
        - Updated translations across all supported language resources.

## 4.2.9

- `NexFusion` 4.2.9:
    - VLC Android Support:
        - Added VLC (`org.videolan.vlc`) as an official patch target with runtime hooks and bytecode patches.
        - Added "AMOLED black theme" patch: repaints dark surfaces (backgrounds, cards, dialogs, headers, and navigation bar) to true black (#000000).
        - Added "Skip \"What's New\" dialog" patch: suppresses the What's New changelog prompt shown after updates.
        - Added "Unlock experimental features" patch: enables all experimental feature flags regardless of stored value.
        - Added "Force audio passthrough" patch: enables digital bitstream audio output to external DACs and receivers.
        - Added "Force AAudio output" patch: locks audio output to low-latency AAudio, overriding device preference.
        - Added "Raise network cache" patch: expands network cache buffer to 3000ms to eliminate stutter on network streams.
        - Added "Disable audio time-stretch" patch: forces time-stretching off for artifact-free playback at 1x speed.
        - Added "Force ReplayGain" patch: normalizes track loudness using track mode with peak protection.
        - Added "Verbose libVLC logging" patch: enables verbose (-vvv) libVLC troubleshooting logs.
    - MX Player Deprecation:
        - Completely removed MX Player from patch bundle and registry.
    - Upstream Sync & Merges:
        - Synced YouTube patches: YouTube 21.45.80 support, Rive splash screen fix, ask flyout menu fixes, glass navigation bar tablet sizing and incognito overlay fixes.
        - Synced YouTube Music patches: YouTube Music 9.45.51 experimental support, SoundProof AI blocker, Playlist tags, offline fullscreen player, and third-party lyrics improvements.
        - Synced Reddit patches: Reddit 2026.45.0 experimental support and High quality avatars patch.
        - Synced morphe-patches-library: updated to v2.1.1.

## 4.2.8

- `NexFusion` 4.2.8:
    - Gboard Advanced Settings Polish:
        - Replaced the asymmetric restart button icon with the official Material 3 `autorenew` / `sync` glyph featuring 180° rotationally symmetric dual arrows for balanced alignment.
        - Standardized toolbar padding, touch targets (48dp), and keylines (16dp from screen edges) across all screen densities and orientations.
        - Integrated dynamic window insets (`WindowInsets.Type.statusBars` and `WindowInsets.Type.displayCutout`) for edge-to-edge support across devices with punch holes, notches, tablets, and curved corners.
        - Enhanced process restart execution to reliably terminate and relaunch Gboard via main looper dispatch.

## 4.2.7

- `NexFusion` 4.2.7:
    - Stremio Support & Playback Enhancements:
        - Added Stremio (`com.stremio.one`) as an official patch target.
        - Added "Intro & credits skip" patch: automatically or contextually skips intros, recaps, and credits using embedded chapter marks and video metadata.
        - Added "Auto-pick best stream" patch: automatically selects and plays the highest-quality stream without requiring manual selection.
        - Added "Hide episode spoilers" patch: hides episode thumbnails, previews, and synopses for unwatched episodes.
        - Added "Avoid SDH subtitles" patch: prefers clean dialogue subtitle tracks over hearing-impaired [SDH] tracks.
        - Added "Remember audio & subtitle tracks" patch: persists preferred audio and subtitle languages per show.
        - Added "Smoother playback & larger buffer" patch: expands ExoPlayer playback buffer to 120s for seamless 4K HDR streaming.
        - Added "Binge watching & auto-next" patch: seamlessly transitions to the next episode when current playback finishes.
        - Added "External player progress" patch: saves watch progress in Stremio when playing in an external player (MX Player, VLC, Vimu), and resumes playback seamlessly at the saved position.
    - Telegram Enhancements & Proteus Port:
        - Added "Unlock Premium" patch: enables local Telegram Premium features (custom emoji reactions, status badges, up to 6 multi-accounts).
        - Added "Bypass channel restrictions" patch: allows copying, saving, and forwarding content from protected and restricted channels and groups.
        - Added "Ghost mode (Hide typing status)" patch: stops sending typing and audio recording status when composing messages.
        - Added "Anti-disappearing media" patch: prevents expiring timed photos and voice messages from self-destructing.
        - Added "Anti-screenshot notifications" patch: suppresses screenshot alert notifications in secret chats.
    - Reddit Enhancements & Proteus Port:
        - Added "Unlock Premium" patch: enables local Reddit Premium UI perks (custom app icons, premium styling, avatar styling).
        - Added "Block AutoMod comments" patch: hides stickied and automated comments from u/AutoModerator at the top of comment threads.
    - Discord Enhancements & Venus Port:
        - Added "Background audio playback" patch: keeps voice messages and media playing when Discord is sent to background or screen turns off.
        - Added "Passkey error hint" patch: clarifies passkey verification limitations on patched builds.
    - LinkedIn Enhancements & Loki Port:
        - Added "Anonymous profile viewing" patch: visits user profiles without appearing in "Who viewed your profile".
    - X (Twitter) Enhancements & Piko Port:
        - Added "Sanitize share links" patch: strips tracking query parameters (?s=..., &t=...) from copied and shared tweet links.
        - Added "Disable timeline auto-refresh" patch: stops the home timeline from refreshing and jumping to the top automatically.
    - MX Player Support & Dynamic Bytecode Fingerprints:
        - Added MX Player (`com.mxtech.videoplayer.ad`) as an official patch target.
        - Added dynamic DexKit fingerprinting to resolve obfuscated R8 ad and configuration classes across release builds (`bw7`, `hgl`, `mq`, `pwh`, `ki1`, `en9`, `ozk`, `v2e`).
        - Added "Block ads" patch: forces GlobalConfig pure-local mode and disables online OTT feature gates; disarms WelcomeAdFeatureFlag inverted disable flags; suppresses Monetize-v2 ad engine, Google AdMob, InMobi, and inline/banner ad views and containers.
        - Added "Instant splash" patch: bypasses UMP consent dialog popups and splash network delays to fast-track directly into the media list.
        - Added "Clean local mode" patch: collapses and disables the online streaming bottom navigation bar (`online_bottom_layout`), restoring a clean, offline-first local media player.
        - Added "Clean layout & sidebar" patch: suppresses cloud recycle bin upsells, removes promotional tiles (WhatsApp status, VIP banners, playlists), and cleans cluttered player sidebar items.
        - Added "Playback tweaks" patch: bypasses the Smart Enhance intro popup and suppresses the 2x SpeedUp HUD overlay.
    - Instagram Performance & Chat Responsiveness Fix:
        - Resolved soft keyboard animation delays and severe chat thread frame drops by eliminating unthrottled `OnPreDrawListener` loops across activities, dialogs, and fragments.
        - Replaced heavy LithoView reflection and resource name lookups with throttled layout scans, O(1) integer ID checks, and direct thread view skips.
    - Facebook Update Compatibility:
        - Expanded GraphQL category matching in `HideSponsoredPosts` to catch high-value promotions, injected stories, showcase ads, and friendly feed promotions on Facebook 586+.
        - Hooked both the feed funnel entry point and static delegator methods to ensure complete ad suppression across single and batch feed additions.
        - Added comment ad pill suppression to eliminate floating CTA buttons on comments.
    - Universal Dynamic Patching & Cross-Compatibility:
        - Preserved `compatibilitySeries = "3.6"` and open manager versioning for universal cross-compatibility across all manager builds.
        - Maintained dynamic runtime matching across all 22 supported target applications.

## 4.2.5

- `NexFusion` 4.2.5:
    - YouTube Layout & UI Controls:
        - Added "Glass navigation bar size" configuration setting with live preview slider controls for capsule height, maximum width, and button spacing (#4424).
        - Added dedicated "Post buttons" preference submenu under Hide Layout Components, with toggles for layout mode (Default/Enforced), like/dislike buttons, dislike button, comment button, share button, and comments preview (#b4bbd85e6, #b7a1db393).
        - Wired runtime element filtering for community post buttons to respect user toggles.
    - YouTube Stability & Bug Fixes:
        - Resolved unnamed preference toggles in YouTube Action Buttons, Layout Components, Custom Filter, and Downloads screens.
        - Disabled new settings indicator dot across settings menus.
        - Fixed Shorts seekbar detachment bug by disabling seekbar detachment flag on playback close/change (#19f0db390).
        - Upstream fix for Glass navigation bar height calculation when layout updates are disabled (#4426).
        - Upstream fix for black band behind translucent or glass navigation bar when Hide status bar is active (#9897de9ca).
        - Upstream fix for channel bar remaining visible when hiding Subscribe button (#74fe9a3bb).
        - Upstream fix for live stream skipping underlying Short in regular player (#dddbfbde2).
        - Upstream fix for playlist missing background below thumbnail on new server card layouts (#571a3f9df).
        - Upstream fix for video button in create button on channel page toolbar (#41cd7ae70).
        - Upstream fix for series tracking thumbnail reload during video playback (#4420).
    - Refactoring & Optimization:
        - Pruned redundant and unused semantic version comparison helpers from `VersionUtil`.
    - Universal Dynamic Patching & Cross-Compatibility:
        - Preserved `compatibilitySeries = "3.6"` and open manager versioning for universal cross-compatibility across all manager builds.
        - Maintained dynamic runtime matching across all 20 supported target applications.

## 4.2.4

- `NexFusion` 4.2.4:
    - Google Maps Feature Expansion:
        - Added Enable speedometer & speed limits patch to unlock real-time driving speed and speed limit indicators globally without regional restrictions.
        - Added Keep screen awake patch to prevent display dimming or sleeping during navigation and map exploration.
        - Added Always show compass patch to keep the compass needle and bearing indicator permanently visible even when facing North.
        - Added Force zoom buttons patch to restore dedicated on-screen zoom in and zoom out controls (+/-).
        - Added Suppress calibration prompts patch to bypass repetitive compass figure-8 calibration and location accuracy dialogs.
    - YouTube Navigation Bar & Layout:
        - Added Navigation buttons order and Toolbar buttons order custom ordering preferences.
        - Added Glass navigation bar lit rim toggle and translucent navigation background overrides.
        - Added Show Watch Later button setting.
        - Synchronized navigation bar preference screen to morphe_navigation_bar_screen.
        - Added toolbar navigation tabs disabling and icon-only button controls for modern YouTube builds.
    - X (Twitter) Enhancements:
        - Added Remove View Count patch to suppress public tweet view counters across timelines and tweet detail views.
        - Added Hide Timeline Bookmarks patch to remove the inline bookmark button from tweet action bars in the timeline.
        - Added Disable Immersive Player patch to prevent full-screen vertical swipe video player in explore and timelines.
    - Reddit Fixes & Enhancements:
        - Fixed Redgifs audio stream extraction on Reddit 2026.40+ by supporting unencoded plain metadata cells.
        - Added Open Reddit links externally patch to route web links directly to default external browsers instead of in-app Custom Tabs.
    - Discord Audio Enhancement:
        - Added Keep Bluetooth audio clear in calls patch to prevent forcing Bluetooth SCO profile during voice calls, preserving high-fidelity audio.
    - Bundle Metadata & Description:
        - Streamlined bundle description to eliminate redundant app enumeration.
    - Universal Dynamic Patching:
        - Enforced dynamic runtime matching across all 20 supported target applications without hardcoded target version constraints.
        - Preserved universal cross-compatibility across all supported target applications.

## 4.2.3

- `NexFusion` 4.2.3:
    - Facebook Media Downloader Reliability:
        - Expanded post context menu anchors to reliably hook standard feed and video posts (`VideoFeedStoryMenuHelper`, `DOWNLOAD_VIDEO`, `SAVE_VIDEO`, `SAVE_POST`).
        - Enhanced Reels more bottom sheet builders to inject top-level "Download reel" and "Download audio" actions directly into sheet rows.
        - Updated viewer download permission gates to bypass restrictions using both string identifiers and hash codes.

## 4.2.2

- `NexFusion` 4.2.2:
    - Facebook Media Downloader Hardening:
        - Fixed Reels more sheet action builder hook by broadening method matcher return types to support non-void builders in modern releases (e.g. Facebook v585).
        - Added fallback search patterns for clear mode and save actions, ensuring the download menu option appears reliably on Reels, feed posts, and stories.
        - Added active player source fallback for reliable video ID and stream resolution across varied Reel player contexts.
        - Added support for Facebook Wakizashi (`com.facebook.wakizashi`) target package.
    - Instagram Reels & Feed Meta AI Removal:
        - Implemented DexKit bytecode fingerprinting for core boolean MobileConfig evaluation methods (`Bae`, `Baf`) to intercept runtime feature gates directly on concrete implementers.
        - Hooked Meta AI gate methods (class `X.02SH` and associated gate controllers) to suppress Reels AI suggestions, imagine prompts, and action pills.
        - Expanded MobileConfig flag IDs with 18 newly discovered flags covering Reels, search, and comment summaries.
    - Upstream Component Synchronization:
        - Synchronized all extension submodules with the latest upstream dev branch commits (including YouTube components filters, dynamic lyrics, and settings strings).
        - Verified cross-compatibility across all supported target applications.

## 4.2.1

- `NexFusion` 4.2.1:
    - Facebook Media Downloader Restoration:
        - Fixed interface reflection in model resolution to properly traverse both inheritance hierarchies and interfaces (`GraphQLStory`, `GraphQLStoryAttachment`, `GraphQLMedia`, `FeedUnit`).
        - Added comprehensive TreeJNI fallbacks (`treeList("attachments")`, `tree("media")`) and method reflection for attachment, media, and poster extractions.
        - Corrected parameter signature and primitive type handling for Reels More Sheet row instantiation, ensuring download options appear reliably.
        - Optimized DexKit fingerprinting filters to prevent full-dex scanning bottlenecks across split APKs.
    - Instagram Reels Meta AI Removal:
        - Replaced abstract interface hooks with concrete runtime class hooking across all MobileConfig contexts.
        - Extended view hierarchy hider into Fragment lifecycle events (`onViewCreated`) to ensure continuous coverage when scrolling Reels clips.
        - Added Litho component text detection and expanded keyword coverage for Reels AI action chips, prompts, and summary pills.
    - Ecosystem & Patch Submodule Sync:
        - Synchronized core extension submodules to latest development revisions from the dev branch.
        - Bumped bundle release version to 4.2.1 with universal cross-compatibility across all supported app targets.

## 4.2.0

- `NexFusion` 4.2.0:
    - Facebook Media Downloader Restoration:
        - Fixed download failures by dynamically traversing GraphQL model hierarchies (`GraphQLStory`, `GraphQLStoryAttachment`, `GraphQLMedia`, `FeedUnit`) rather than relying on brittle field type comparisons.
        - Dynamically scanned Reels overflow menu builder parameters for container lists, video identifiers, player stores, and player origins.
        - Resiliently synthesized action rows using reflection over declared icon drawables, eliminating unresolved class lookups.
        - Protected story capability constructors, save actions, and menu injectors with safe direct lookups and isolated error boundaries.
    - Instagram Reels Meta AI Removal:
        - Expanded MobileConfig feature gating with flags disabling Reels Meta AI shortcuts, search bar suggestions, and upsells.
        - Added layout and view ID targets covering Meta AI floating action pills, prompt suggestions, and AI agent buttons.
        - Implemented intelligent view hierarchy collapsing that identifies Meta AI labels, content descriptions, and container bubbles across both activity resumes and bottom-sheet dialog presentations without leaving blank UI artifacts.
    - Ecosystem Alignment & Compatibility:
        - Synchronized bundle version to 4.2.0 with the NexFusion manager ecosystem.
        - Maintained universal cross-compatibility across all supported application targets.

## 4.1.0

- `NexFusion` 4.1.0:
    - CI & Release Infrastructure:
        - Added `beta` branch validation to Android CI workflows.
        - Gated automated release dispatching strictly to the `main` branch to guarantee production release stability.
    - Ecosystem Alignment & Compatibility:
        - Synchronized patch bundle versioning to 4.1.0 with the NexFusion 4.1.0 manager ecosystem.
        - Verified full runtime cross-compatibility, dynamic DexKit hook resolution, and resource injection integrity across all 20 supported target applications.

## 4.0.0

- `NexFusion` 4.0.0:
    - Inaugural Nexfusion-Patches Rebranding & Package Migration:
        - Renamed bundle architecture to Nexfusion-Patches across all patch definitions, extension bindings, and build configurations.
        - Fully migrated package namespaces, extension loaders, and bytecode references to `io.github.a092devs.nexfusion.*`.
    - Reddit Quality of Life:
        - Transparent Navigation Bar: Enforced fully transparent system navigation bar across all Reddit screens by hooking Reddit's EdgeToEdge setup, activity window focus changes, and platform Window APIs with contrast enforcement disabled.
        - Colorize Comment Indent Lines: Added color-coded indentation guidelines per nesting depth, cycling through 8 distinct theme hues with full opacity in Jetpack Compose drawScope.
    - Facebook Media Downloader Hardening:
        - Fixed an issue where the download patch failed to apply due to strict multi-hook assertions and rigid menu filler signatures.
        - Added resilient multi-anchor fingerprint resolution for post overflow menus, VideoPlayerParams constructors, and can_viewer_download gates.
        - Wrapped individual capability initializers in isolated error boundaries, ensuring download features apply reliably across Facebook 581 through 585+.
    - Instagram Interaction Safeguards:
        - Expanded "Turn off double tap to like" patch to cover both Feed (`onDoubleTapMedia`) and Reels (`ClipsItemGestureDetector_onDoubleTap`) gesture listeners.
        - Defaulted patch to enabled to reliably prevent accidental likes while scrolling feeds and viewing reels.
    - YouTube Settings & About Section:
        - Updated About section inside Morphe settings to display NexFusion, release version 4.0.0, and official NexFusion repository links.
        - Preserved Morphe settings menus, preferences hierarchy, and headers intact.
    - Issue Template Refinement & Housekeeping:
        - Rectified duplicated bundle examples and updated version references to 4.0.0.
        - Cleaned up issue templates, grammar, and navigation instructions across repositories.
    - Universal Compatibility & Integration:
        - Full bidirectional compatibility with the NexFusion manager ecosystem.
        - Preserved all runtime patch features, dynamic hook registries, and resource injection tables across 20 supported applications.
    - Zero-Trace Architecture & Optimization:
        - Cleaned up build artifacts, legacy tracking branches, and outdated namespace bindings.

## 3.6.3

- `NexFusion` 3.6.3:
    - Universal Cross-Compatibility System:
        - Removed rigid manager version locks, enabling cross-compatibility across all manager versions.
        - Future bundle updates and downgrades can be directly installed without requiring manager updates.
    - Instagram:
        - Added `Turn off HDR brightness boosts` patch: clamps HDR headroom on SurfaceView/Window and neutralizes synthetic HDR tone mapping in software video decoders.
    - Facebook:
        - Added `Hide suggested groups` patch: suppresses Suggested for you group cards and recommendation units in feeds and the Groups tab.
    - YouTube / YouTube Music:
        - Synchronized core extensions: adjusted snackbar queue timeouts, added Watch Later button settings, fixed Explore shelf visibility, and improved Shorts hold-to-speed handling.
    - Release Synchronization:
        - Synchronized bundle release metadata with NexFusion 3.6.3.

## 3.6.2

- `NexFusion` 3.6.2:
    - Gboard Emoji Fast Access Row Bug Fix:
        - Fixed an issue where the "Emoji fast access row" setting in Gboard settings remained enabled after being disabled.
        - Fixed on-keyboard "Remove row" action being ignored by honoring persisted user choices and preventing dynamic preference hooks from overriding explicitly saved settings.
    - Decommissioned Spotify Support:
        - Removed Spotify from the patch suite and bundle manifests.
    - Minimum Manager Version:
        - Upgraded minimum manager version requirement to `3.6.2`.

## 3.6.1

- `NexFusion` 3.6.1:
    - Google Maps Support (`com.google.android.apps.maps`):
        - Added `Hide ads` patch: suppresses promoted map pins, sponsored search result rows, navigation ad labels, and ad impression beacons.
        - Added `High refresh rate` patch: unhooks artificial 60 Hz window caps on WindowManager layout parameters and unlocks 90 Hz / 120 Hz display refresh rates and map rendering.
        - Added `Disable telemetry` patch: blocks Clearcut logging, Firebase analytics, Play services compliance check-ins, and performance monitoring transmitters.
        - Added `Hide clutter & AI summaries` patch: disables Ask Maps in navigation and search, and suppresses AI place summaries and promotional prompts.
        - Added `AMOLED black theme` patch: provides pure AMOLED black background styling for dark mode interface elements.
    - Kick Support (`com.kick.mobile`):
        - Added comprehensive patch suite including telemetry suppression, background audio playback, live/VOD ad bypass, custom third-party emote integration, and AMOLED black theme.
    - Twitch Support (`tv.twitch.android.app`):
        - Added client and display ad blocking, 7TV/BTTV/FFZ third-party chat emotes, background audio playback, telemetry suppression, and AMOLED black theme.
    - Gboard Keyboard Auto-Collapse Fix:
        - Resolved keyboard auto-collapse when sending messages in WhatsApp and other messaging applications by decoupling dictation cancellation from input finish views.
    - X (Twitter) Ad Filtering Hardening:
        - Added JSON timeline entry and module item layer ad filtering for robust sponsored content suppression across 12.39+ builds.
    - Decommissioned MiXplorer from default bundles and catalog.
    - Upgraded minimum manager version requirement to `3.6.1`.

## 3.6.0

- `NexFusion` 3.6.0:
    - Universal Dynamic Patch Architecture:
        - Transitioned all supported application targets to universal dynamic bytecode matching, aligning the entire patch catalog with the version-agnostic architecture of Google Photos, Gmail, Google Discover, and LinkedIn.
        - Removed rigid target version restrictions across YouTube, YT Music, Crunchyroll, Discord, Facebook, Instagram, Gboard, Proton VPN, Reddit, X (Twitter), Telegram, and Telegram Web.
        - Patches now hook dynamically at runtime across app updates without triggering version gating or false incompatibility warnings.
        - Upgraded bundle compatibility series to `3.6` and minimum manager version to `3.6.0`.

## 3.5.11

- `NexFusion` 3.5.11:
    - X (Twitter) 12.38.1 Compatibility & Crash Resolution:
        - Resolved `ClassCastException` on application launch caused by obfuscated empty presenter shift in X 12.38+ (`com.x.urt.g0.a`).
        - Enforced runtime presenter interface assignability verification (`presenterInterface.isAssignableFrom(cls)`) and method return type validation in the timeline presenter funnel hook, guaranteeing hook stability.
        - Added dynamic fallback resolution across common timeline presenter suffixes for future version resilience.
        - Added promoted-item probe coverage for X 12.38+ obfuscated models (`k1`, `q1`, `e2`, `z1`, `a2`) and updated unit tests.
        - Registered downloadable video metadata flag descriptor (`com.x.models.t4.g`).
    - YouTube Ambient Mode Resilience:
        - Verified dynamic recursive superclass field resolution (`findFieldRecursive`) for `CinematicContainerForceAnchors` and silent background diagnostics, ensuring zero on-screen toast errors on modern builds (e.g. 21.43+).

## 3.5.10

- `NexFusion` 3.5.10:
    - Crunchyroll Support (`com.crunchyroll.crunchyroid`):
        - Added `Enable Picture-in-Picture` patch: unlocks native PiP video player capability, registers action manager, adds seamless PiP entry on user leave hint, and connects contextual Skip Intro, Skip Credits, Skip Preview, and Skip Recap controls directly into PiP playback actions.
        - Added `Remove from Continue Watching` patch: injects a "Remove" option into feed item overflow menus with dynamic label and constructor reflection across obfuscated builds, persists hidden playhead timestamps in preferences, and filters dismissed titles from the home feed.
        - Added verified compatibility targets for Crunchyroll 3.126.0 and 3.117.0.
    - YouTube Ambient Mode Resilience:
        - Implemented recursive superclass field resolution (`findFieldRecursive`) for `CinematicContainerForceAnchors`, ensuring obfuscated proto hierarchy fields resolve reliably on YouTube 21.43+.
        - Replaced hard failure logging with graceful silent fallback and background diagnostics, eliminating unhandled field lookup toasts.
    - Facebook 585 Compatibility:
        - Added target support for Facebook `585.0.0.47.54` with verified dynamic Redex and GraphQL query hooks.
    - Gboard 18.5.6 Compatibility:
        - Added target support for Gboard `18.5.6.993608717-release-arm64-v8a` supporting Google Sans Flex typography, proactive undo controls, and quick & magic emoji (Emojify).
    - LinkedIn Universal Compatibility:
        - Made LinkedIn target support universal across all releases (including `4.1.1267+`), aligning with the universal patch architecture of Google Photos, Gmail, and Google Discover.
    - X (Twitter) 12.38.1 Compatibility:
        - Added target support for X `12.38.1-prod.01` with verified media download and subscription check hooks.

## 3.5.9

- `NexFusion` 3.5.9:
    - Discord 351.11 - Stable:
        - Remapped the jank-stats privacy entries that moved from `JankStatsModule` to `JankScreenContext`, followed `FrameMetricsAggregator.enableTracking(Window)`, and updated `JankSessionRecorder` to `nameOpenSegment`; all 130 privacy descriptors and the ReactFontManager phone-font anchor now resolve on 351.11.
        - Added `351.11 - Stable` to the declared targets.
    - Instagram 453.0.0.57.79:
        - Verified the download menu, carousel/story anchors, media getters, Tigon request filter and kept class names against the installed build.
        - Added `453.0.0.57.79` to the declared targets.
    - Reddit 2026.43.1:
        - Verified the feed, ad, media, sharing and onboarding fingerprints against the installed build.
        - Added `2026.43.1` to the declared targets.
    - Tests:
        - Added a binary-backed Discord privacy-target test and refreshed the supported-version matrix.

## 3.5.8

- `NexFusion` 3.5.8:
    - YouTube Patch Resilience & Dynamic Version Handling:
        - Updated `AppVersion.parse` to sanitize leading prefixes and architecture/build variant tags (e.g., `v21.43.523`, `21.43.523 (arm64-v8a)`), preventing modern YouTube builds from falsely degrading to legacy fallback hooks.
        - Converted version comparison delegates to fail-safe default values, preventing early evaluation uninitialized property exceptions.
        - Updated `playerParameterBuilderClass` and `playerParameterBuilderFingerprint` to robustly select the primary overload on YouTube 21.42+ targets.
        - Version-Aware Anchor Caching: Stored version codes with cached anchor preferences in Ambient Mode, Skip Live Shorts, and Captions in PIP, automatically invalidating stale descriptors across YouTube updates and eliminating missing field toasts.
        - Toast Suppression & Safe Degradation: Replaced user-facing exception toasts with silent background diagnostic logs and automatic runtime cache re-resolution.
        - Streamlined `FormatStreamModelToStringFingerprint` with string token matching and guarded optional info card layout hooks.
    - Test Suite Integration: Added YouTube verification targets to automated test suites across all supported releases.

## 3.5.7

- `NexFusion` 3.5.7:
    - LinkedIn Media Downloader: Implemented full SDUI media extraction and lifecycle hooks (`ComponentTransformer.doTransform` and `SduiFragment`). Adds download buttons to full-screen photo posts, video posts, multi-photo carousels, profile pictures, and profile banners with single-tap direct download and multi-media chooser dialogs saving to `Pictures/LinkedIn` and `Movies/LinkedIn`.

## 3.5.6

- `NexFusion` 3.5.6:
    - YouTube Recommended Version: Fixed target metadata experimental flags so YouTube 21.43.523 is correctly prioritized as the primary recommended version across all patcher surfaces.
    - X (Twitter) 12.38.0-prod.01 Compatibility: Added target support for 12.38.0-prod.01 with enhanced constructor-level blur interception on `MediaVisibilityResults`.

## 3.5.5

- `NexFusion` 3.5.5:
    - YouTube Navigation Guard: Guarded navigation bar hook against abstract class methods on YouTube 21.43.523.
    - LinkedIn Feature Expansion & SDUI Filtering:
        - Added "Download media": Adds a 1-tap download button to full-screen photo and video viewer presenters, supporting high-resolution MP4 streams and full-resolution vector/bitmap renditions via system DownloadManager.
        - Added "Hide suggested posts": Removes suggested posts outside network from feed via protobuf exact string inspection (`Suggested`, `Disarankan`).
        - Added "Hide promoted jobs": Filters promoted job cards from Jobs tab and search results (`Promoted`, `Dipromosikan`).
        - Added "Hide Premium upsells": Filters premium promotional banners, AI upsell cards, and Me panel upsell slot content.
        - Added "Feed filters": Configurable suppression of celebration updates, job posts, reposts, videos, reaction counts, and the new posts pill.
        - Added "Material You theme": Dynamic wallpaper palette mapping for LinkedIn blue accents and surface containers on Android 12+.
        - Target compatibility updated to include LinkedIn 4.1.1266.
    - X (Twitter) Sensitive Media Compose Interstitial Bypass: Added reflection hook on `MediaVisibilityResults.getBlurImageInterstitial` to reveal sensitive media directly across Compose timelines without requiring manual tap-to-reveal.
    - Gboard Typography & Control Enhancements:
        - Added "Google Sans Flex typography": Enables Google Sans Flex keycap styling and GM3 expressive design flags.
        - Added "Undo action controls": Adds proactive 1-tap Undo buttons in suggestion strip post-correction and autocorrection.
        - Added "Quick & Magic Emoji (Emojify)": Unlocks fast-access emoji toolbar and Gemini-powered Magic Emoji suggestion button.
        - Enhanced AI writing tools and spell checker chips with replace button integration and stable entrance controls.
    - Telegram Play Store Build Support: Added official target support for Telegram and Telegram (Web) 13.1.1.
    - Target & Catalog Synchronization: Synchronized recommended targets and compatibility definitions across all supported apps.

## 3.5.4

- `NexFusion` 3.5.4:
    - Instagram `453.0.0.55.79` Compatibility: Verified and added official target support for Instagram `453.0.0.55.79`. Confirmed download sheet menus, story header binders, position fields, and DASH manifest finders.
    - Reddit 2026.43.0 Target Alignment: Added `2026.43.0` target declaration to NexFusion patch metadata, synchronizing bundle support with `MorpheTargets.REDDIT` while preserving `2026.42.0` compatibility.
    - X (Twitter) 12.37.2-prod.01 Catalog Sync: Validated timeline ad suppression and promoted content filtering for X `12.37.2-prod.01`.
    - Target Inventory Synchronization: Synchronized target application inventories and recommendation lists across manager and bundle declarations for all 17 supported applications.

## 3.5.3

- `NexFusion` 3.5.3:
    - Channel Search Fingerprint Fix: Fixed runtime error when applying the "Channel search" patch. Corrected navigation endpoint field discovery in `BrowseFragmentOnCreateViewFingerprint` to accurately target the fragment's `NavigationEndpoint` instance rather than subsequent view theme models.
    - Resilient Setter Resolution: Resolved `BrowseFragmentSetterMethod` matching failure by dynamically locating the endpoint assignment instruction and adding safe fallback handling.
    - Search Submit Matching: Disambiguated `SearchSubmitFingerprint` DexKit query with `@StrictQuery` and invocation filtering (`toByteArray`), avoiding query result overflow across YouTube versions.

## 3.5.2

- `NexFusion` 3.5.2:
    - Channel Search: Fully ported runtime channel search into NexFusion patch bundle. Adds dedicated search button beside YouTube's global search on channel pages with search hint reflection and channel-scoped result filtering. Compatible with YouTube 21.42.243 through 21.43.523+.
    - DeArrow Preference Categories & Titles: Fixed duplicate/repetitive option titles in YouTube > Settings > Morphe settings > DeArrow. All 5 thumbnail preferences (Home, Subscriptions, You, Player, Search) now have distinct titles and are cleanly grouped under categorized headers with proper About preference linking.
    - Submodule Sync: Updated `morphe-patches` with toolbar button injection for runtime channel search integration.

## 3.5.1

- `NexFusion` 3.5.1:
    - YouTube 21.43.523 Compatibility: Added target support for YouTube `21.43.523` (experimental) with backwards compatibility across all supported YouTube targets.
    - Reddit 2026.43.0 Compatibility: Added target support for Reddit `2026.43.0`.
    - Ambient Mode 21.43+: Handled removal of server feature flags in 21.43+ by cleanly returning empty renderer when ambient mode is disabled in settings.
    - Navigation Bar 21.43+: Added support for resource-styled navigation tabs across all tabs, adapted Create button enum mapping, and fixed bottom room padding for fixed bars and comment replies.
    - Miniplayer: Ported updated resume check and command matching for recent YouTube targets.
    - Search Comments: Ported comments search filter with search button in engagement panel header.
    - Download Post Images: Added support for downloading images and GIFs from channel and feed community posts.
    - Channel Search: Added support for searching channel community posts alongside video uploads.
    - Upstream Sync: Synchronized extensions and library with upstream `dev` branch.

## 3.5.0

- `NexFusion` 3.5.0:
    - X (Twitter) Compatibility: Added official support for X `12.37.2-prod.01`.
    - Dynamic Ad Suppression: Updated timeline presenter funnel matching with resilient reflection to prevent breakage across obfuscated navigation parameter classes.
    - Empty Presenter: Added support for `com.x.urt.b0.a` with fallback to `com.x.urt.f0.a`.
    - Promoted Item Probes: Added promoted post (`l1.e`), promoted RTB (`r1.j`), and item variant (`f2.h`) probes alongside legacy models.
    - Video Downloads: Added Premium check hooks for `com.x.subscriptions.r`, `isDownloadable` overrides for video models `v4.j`, `p4.g`, `s4.g`, and updated video tab download handler.
    - Update Blocker: Added in-app update prompt blocker for `com.x.android.appupdate.l.a`.
    - Bundle Compatibility: Updated compatibility series and minManagerVersion to 3.5 to align with NexFusion 3.5.0 manager.
    - Gboard Screenshot Chips: Enabled `enable_screenshot_in_clipboard`, `enable_auto_paste_chips`, and `writing_tools_v2_enable_screenshot_context` with forced overrides so recent screenshots reliably show in the suggestion strip.
    - Gboard Suggestion Strip & Preferences: SharedPreferences hook now preserves existing user preferences instead of overwriting them on startup, preventing preference resets on force-stop. Proactive suggestion strip close button disabled by default to keep the suggestion row persistently accessible.

## 3.4.10

- `NexFusion` 3.4.10:
    - YouTube 21.42.243 Compatibility: Resolved startup crashes and restored stability across patches on YouTube 21.42.243.
    - Swipe Controls: Attached gesture overlay host to MainActivity lifecycle, restoring brightness, volume, and playback speed gestures.
    - Seekbar & Gestures: Restored tap-to-seek, slide-to-seek, and skip live Shorts on 21.42+.
    - Navigation Bar: Streamlined bottom room, navigation padding, and keyboard inset hooks to prevent layout crashes.
    - Ambient Mode: Disambiguated candidate matching, normalized class descriptors for reflection, and added resilient Protobuf Lite parser resolution with default instance fallback.
    - Captions: Guarded captions in picture-in-picture hooks and preferences on 21.42+ where caption rendering transitioned to Litho components.
    - Vertical Scroll: Restored scoped SwipeRefreshLayout vertical scroll checks.
    - VersionCheck Lifecycle: Enforced VersionCheck dependency across feature overrides and debugging patches to eliminate lifecycle initialization errors.

## 3.4.9

- `NexFusion` 3.4.9:
    - Telegram Hotfix: Scoped HushTelegram feature suite strictly to official Telegram clients (Google Play & Web, 13.1.0 and 12.10.6), removing third-party fork targets.

## 3.4.8

- `NexFusion` 3.4.8:
    - Telegram Support: Ported comprehensive feature suite from `SysAdminDoc/HushTelegram` supporting official Telegram (Google Play & Web, 13.1.0 and 12.10.6).
    - Features Included:
        - Hide Ads & Sponsored Content: Suppresses channel sponsored messages (`MessagesController.getSponsoredMessages`), video player ads (`VideoAds.load`), channel recommendations, and network ad requests.
        - Hide Stories: Suppresses story fetching and indicators (`StoriesController.loadAllStories`, `hasStories`).
        - Hide Sponsored Proxy Channel: Hides sponsored proxy promotion channels from the chat list and folders.
        - Keep Deleted Messages: Prevents deletion of received messages on device when sender deletes them (`MessagesStorage.markMessagesAsDeleted`).
        - Exact Numbers: Shows full unrounded member, subscriber, view, and reaction counts (e.g. 12,345 instead of 12.3K).
        - Faster Downloads: Unlocks 512 KB chunks and 8 concurrent parallel connections (`FileLoadOperation.updateParams`).
        - Disable Update Checks: Suppresses standalone update checks and in-app update prompts.
        - Disable Analytics & Diagnostics: Blocks telemetry, crash reporting, and VoIP call diagnostic uploads.
        - Open Links Externally: Opens web links directly in external default browser (`Browser.openUrl`).
        - Strip Link Tracking: Sanitizes links by stripping `utm_*`, `gclid`, `fbclid`, `igshid`, and `si` tracking tags.
        - Reveal Spoilers: Automatically reveals covered spoiler text, photos, and videos.
        - Hide Phone Number: Masks phone number with dots in Settings and user profile screens.
        - Disable Double-Tap Reactions: Stops accidental message double-tap quick reactions.
        - Hide Keyboard on Scroll: Closes on-screen keyboard when scrolling chats.
        - Hide Commerce & Upsells: Hides Premium, Stars, Gifts, and Wallet sales entry points.
        - Hide Greeting Stickers: Hides empty-chat greeting sticker suggestions.
        - Hide Translate Bar: Hides the floating translation banner in foreign-language chats.
        - Hide Blocked Users in Groups: Leaves messages from blocked users out of group chats.
        - Play Voice Messages One at a Time: Prevents consecutive voice/video message autoplay.
        - Keep Videos Muted on Volume Keys: Adjusts system volume without unmuting video playback.
        - Disable Archive Pull Down: Disables pull-down on chat list to reveal archive.
        - Disable Channel Pull Up: Disables pull-up at bottom of channel to jump to next channel.
        - Disable Chat Swipe Actions: Disables sideways swipe gestures on chat list rows.
        - Disable Draft Link Previews: Stops automatic link preview requests while drafting.
        - Use System Font: Renders text using phone system font instead of bundled Roboto files.
        - AMOLED Black Dark Theme: Replaces dark background surfaces with pure `#000000` for OLED screens.

## 3.4.7

- `NexFusion` 3.4.7:
    - Gboard 18.5.x Support: Added official target support for Gboard `18.5.4.993608717-release-arm64-v8a` and `18.5.3.993608717-release-arm64-v8a`.
    - Feature Port from PixelBoard (v1.3.0 by Akshay Kadam):
        - Extended Clipboard History Retention Slider: Configures Gboard's native `LabelSummarySliderPreference` in clipboard settings with discrete duration choices (1 hour, 24 hours, 7 days, 30 days, Never). Includes clamping protection against Material Slider `value > valueTo` crashes.
        - Gemini Rambler Dictation Prompt Fix: Restores verbatim spoken transcripts into the committed text span and resets agentic intent (intent 0) whenever Rambler misclassifies speech as an AI prompt instruction, ensuring speech-to-text always types what was spoken.
        - Signature Verification Bypass: Added `Signature verification bypass` patch targeting `sfr` (18.5.3/18.5.4), `ryi` (18.4.1), `rvl` (18.3.1), and `rpv` (18.0.3) to allow offline speech and AI models to load cleanly.
        - Rambler Selectors & Mic Activation: Updated capability selectors for Gboard 18.5.x (`nca`, `mwg`), hooked toolbar mic activation (`mjz.B`), and suppressed selection reversion (`fde.hT`).
        - AI Writing Tools All Languages: Unlocked all languages and locales for Gemini AI writing tools and Proofread (`*` language tags allowlist).
        - Speech Pack Download Loop Guard: Added Language Download Guard preventing infinite download request retry loops in speech services.
        - Samsung One UI & Vivo Clipboard Sync: Hooked foreground IME focus and `ClipboardDataHandler` (`frc.ft` / `fml.ft`) to guarantee primary clip capture.

## 3.4.6

- `NexFusion` 3.4.6:
    - Meta AI Removal: Completely removed Meta AI integration across Facebook and Instagram:
        - Facebook: Suppressed search Meta AI answer cards (`meta_ai_answer_entities`), Ask Meta AI question pills under feed posts (`GenAiDeepDivePillPlugin`), GenAI photo CTA chips (`GenAiDeepDiveCtaPlugin`), GenAI comment summaries (`InlineCommentSummaryWithGenAIPlugin`), and Meta AI feed unit edges.
        - Instagram: Intercepted and blocked low-level MobileConfig flags (`0x81067100111e9fL`, `0x81040c0006109dL`, `0x81040a001b1093L`, `0x81168700017258L`, `0x8110c200115a92L`), redirected all Meta AI / GenAI network endpoints (`/meta_ai`, `/genai`, `/aistudio`, `/muse`, `/hatch`), and added runtime view hiders for all Meta AI buttons, search pills, rings, badges, and composer items.
    - Facebook Hush Features: Ported `Don't save search history` (stops search history tracking and keeps visited profiles/pages out of search history via `FB4ASearchTypeaheadAddRecentSearch` and Falco privacy analytics suppression), `Don't send reel watch history` (suppresses `FbShortsSeenStateMutation` GraphQL batches), `Longer music on photo stories` (allows photo story music clips to play for up to 30 seconds instead of 15), and `Hide profile notes` (hides profile picture note bubbles) from Hushfacebook.
    - Instagram Hush Features: Ported `Don't save recent searches` (intercepts `/fbsearch/register_recent_search_click/` via Tigon), `Don't send reel watch history` (intercepts `/clips/write_seen_state/` via Tigon), and `Hide Follow on feed posts` (removes Follow and Subscribe buttons from feed post headers) from HushGram.
    - Compatibility Targets: Verified support for Facebook 584 (`com.facebook.katana-584.0.0.51.56`) and Instagram 452 (`com.instagram.android-452.1.0.53.64`).

## 3.4.5

- `NexFusion` 3.4.5:
    - YouTube Patch Fixes: Resolved failing patches on YouTube 21.42.243. Added `@StrictQuery` filtering to `ReelPlaybackRepeatFingerprint` in `SkipLiveShortsPatch` to isolate the exact reel repeat handler, and added resilient fallback for caption track event handling in `CaptionsInPipPatch` for 21.42+ where track event routing was refactored.
    - Classic YouTube 5-Tab Navigation: Fully restored the classic 5-tab bottom navigation (`Home`, `Shorts`, `+`, `Subscriptions`, `You`) via dynamic runtime injection, ensuring the Subscriptions tab is present and accessible. Removed redundant top category filter chips ("Podcasts", "Live", "Music", etc.) from the Home feed header.
    - Seekbar Tap-to-Seek & Slide-to-Seek: Added `Enable tap to seek`, `Enable slide to seek`, and `Disable precise seeking gesture` patches to restore classic tap-anywhere seekbar navigation and prevent unwanted fullscreen precise-seeking drawer expansion.
    - Compatibility Targets: Added support for Facebook 584 (`584.0.0.51.56`) with verified feed and reels ad-blocking finders.
    - Codebase Maintenance: Cleaned up temporary test probes and investigation files, ensuring clean repository trees and reliable release bundle generation.

## 3.4.4

- `NexFusion` 3.4.4:
    - Unified Patch Bundle: Merged YouTube, YouTube Music, and Google Photos directly into NexFusion, retiring the separate `bundles/nexfusion` bundle to consolidate all 15 supported applications into a single, unified patch bundle (`nexfusion-3.4.4.nxb`).
    - Classic YouTube Navigation: Fully restored the classic 5 bottom tabs layout (`Home`, `Shorts`, `+`, `Subscriptions`, `You`) and phone header chips ("All", "Podcasts", "Gaming", etc.) by purging Automotive Guide spoofing from `NavigationBarPatch`.
    - YouTube SponsorBlock: Restored `PlayerTypeFingerprint` and `ReelWatchPagerFingerprint` in `PlayerTypeHookPatch`, ensuring player types are tracked in real-time, `playerState().isPlayerTypeNoneOrHidden()` evaluates accurately, and automated segment skipping operates seamlessly.
    - YouTube Settings & About Screen: Updated branding to "NexFusion", updated repository link to `https://github.com/a092devs/NexFusion`, developer attribution to `@a092devs`, and Telegram to `https://t.me/a092devs`. Removed Discord, Donate, and Morphe API fetch buttons.
    - Verified App Targets: YouTube `21.42.243`, `21.41.525`, `21.40.161`, `21.39.522`; YouTube Music `9.33.00`; Instagram `452.1.0.53.64`; LinkedIn `4.1.1264`; Facebook `583.0.0.39.55`; Discord `350.8`; Proton VPN `5.20.98.0`; X `12.36.1-prod.01`; Reddit `2026.42.0`. All unit and compatibility tests pass.

## 3.4.3

- `NexFusion` 1.0.15:
    - YouTube Client Identity & Layout: Completely eliminated internal `isAutomotive` context overrides and InnerTube `osName: "Android Automotive"` endpoint spoofing from `HideAdsPatch` and `AdsFilter`. YouTube operates strictly as a standard Android phone client, fully restoring the native portrait video player, classic 5-tab bottom navigation (`Home`, `Shorts`, `+`, `Subscriptions`, `You`), and eliminating tablet/dashboard split mode.
    - YouTube Watch History: Fully restored user Watch History shelf (`library_recent_shelf` / `FEhistory`) on the "You" tab and continuous playback tracking by serving standard Android InnerTube browse and player payloads.
    - Preferences Defaults Migration: Added one-time migration (`nexfusion_defaults_migrated_v4`) in `Settings.java` resetting stale stored preferences on existing installs (`swap_create_with_notifications` -> false, `hide_horizontal_shelves` -> false, `hide_get_premium` -> true, `hide_youtube_premium_menu` -> true, `hide_shorts` -> false, `hide_subscriptions` -> false, `hide_create` -> false).
    - SponsorBlock Controls: Re-enabled standard controls overlay bindings (`size_adjustable_youtube_controls_overlay`), allowing SponsorBlock skip buttons, segment markers, and automated skip logic to seamlessly render on the phone player layout.
    - Settings Branding & Links: Updated Morphe About dialog branding to "NexFusion", updated links to developer GitHub repository (`https://github.com/a092devs/NexFusion`), developer profile (`https://github.com/a092devs`), and Telegram (`https://t.me/a092devs`), and removed legacy third-party donation links.
- `NexFusion` 3.4.3:
    - Developer Attribution: Cleaned legacy developer references across Spotify and media session modules, aligning attribution with `a092devs`.

## 3.4.2

- `NexFusion` 1.0.14:
    - YouTube Layout & Navigation: Restored classic 5 bottom tabs layout (Home, Shorts, Subscriptions, Create/Notifications, You) by defaulting `morphe_swap_create_with_notifications_button` to `false`, preventing unintended Android Automotive Guide client spoofing.
    - YouTube Premium Promos: Defaulted `morphe_hide_get_premium_button` and `morphe_hide_youtube_premium_menu` to `true`, cleanly hiding "Get Premium" promotions from the You tab page header (`SPunlimited`) and navigation menus.
    - YouTube Watch History: Restored Watch History shelf on the "You" tab by setting `morphe_hide_horizontal_shelves` default to `false` and preserving `FEhistory` shelf visibility.
    - YouTube 21.42+ Feature Flag Override: Added `experimentalIndexedBooleanFeatureFlagFingerprint` (`(I, J, Z) -> Z`) support to `FeatureOverride` and `EnableDebuggingPatch`, ensuring all runtime boolean feature flag overrides take effect on YouTube 21.42+.
    - Extension Class Loading: Switched to framework inflation entry-point hooks (`LayoutInflater.createView`, `DrawableInflater.inflateFromClass`, and `Fragment.instantiate`) for module UI classes, preserving the host ART ClassLoader hierarchy without parent delegation interference.
- `NexFusion` 3.4.2:
    - Instagram: Added target `452.1.0.53.64` to `Instagram` targets in `NexFusionPatches.kt`, resolving status from "Untested" to "Compatible".
    - LinkedIn: Added target `4.1.1264` to `LinkedIn` targets in `NexFusionPatches.kt`, resolving status from "Untested" to "Compatible".

## 3.4.1

- `NexFusion` 1.0.13:
    - YouTube SponsorBlock: Resolved critical playback time tracking failure on YouTube 21.42+. Fixed `PlayerControllerSetTimeReferenceFingerprint` opcode filter mismatch to accurately bind the `arcb.<init>` constructor hook, restoring real-time playback position ticks to `videoTimeHooks` and re-enabling automated SponsorBlock segment skipping.
- `NexFusion` 3.4.1:
    - Instagram: Verified compatibility with `com.instagram.android` 452.1.0.53.64 (reels, stories, media download hooks pass with zero errors).
    - LinkedIn: Verified target class and method references (`NavigateToUrlActionViewData`, `RichTextUtils.getLinkShimmingLink`, `MetricQueue.queueMetric`, `ConversationListItemTransformer`, `sendTypingIndicator`, `updateConversationReadStatus`, `ClickActions`, `ComponentTransformer`, `CollectionTemplate`) on `com.linkedin.android` 4.1.1264.
    - Comprehensive Suite Verification: Confirmed 100% test pass rate across YouTube, Spotify, Reddit, Facebook, Discord, Mixplorer, ProtonVPN, and Twitter target binaries.

## 3.4.0

- `NexFusion` 3.4.0:
    - Settings UI: Fixed `sortPreferenceGroups` NullPointerException when encountering null-key preference groups or null items, adding full null-safety with collation fallback and automated regression tests.
    - Patch Set Curation: Completely removed discontinued patches (`Kleinanzeigen`, `Untappd`, and `InterPals`) along with their exclusive resources, tests, and build definitions.
    - NexFusion Modernization: Relocated remaining `2eno` extension packages (googleads, shared, spotify) to `io.github.a092devs.nexfusion.nexfusion.extension`, unified runtime logger tag to NexFusion, and preserved upstream attribution.
    - Reddit: Added `RedgifsAudioPatch` for unmuting embedded Redgifs audio streams on Reddit 2026.42.0+.
    - Upstream Feature Ports: Integrated Picture-in-Picture captions toggle, Skip Live Shorts filter, Ambient Mode override controls, and Video Delay adjustments.
    - Build & CI: Submodule pointers and public fork references updated to ensure fully reproducible, verified CI builds.
- Build: Removed the duplicated local `build-logic` copy and pinned the
  `nexfusion.bundle` plugin to the version published by NexFusion.
- CI: Kept validation in the Android workflow and restored a dedicated release
  workflow for reproducible release builds and publishing.
- Security: Added repository secret scanning and documented handling for
  client-side API keys and release signing identity.

## 3.3.10

- `NexFusion` 3.3.10:
    - Gboard: Removed the forced `show_suggestion_strip` override. The suggestion-strip toggle is a genuine user preference again and no longer resets on every Gboard start; the writing-tools patch only seeds the keys it actually needs. If the strip is currently forced on, turn it off once after updating — the choice now persists.
    - Reddit: Added support for Reddit 2026.42.0 and verified every Reddit fingerprint against it (release of October 16, 2026). Target list now includes 2026.42.0, 2026.41.0, 2026.38.0 and older builds.
    - Spotify: Ported Femify's "Show unplayable songs" patch. It forces `show_unavailable_tracks` on every freshly built settings state, so tracks that cannot be played (wrong market, removed, …) stay visible in collections instead of being hidden. Anchors verified against Spotify 9.1.90.2270 and 9.1.92.3058.
    - Spotify: The "songs skip after about 9 seconds" behavior is a server-side account restriction. Femify's updated source contains the same attribute overrides as NexFusion and no client-side fix, and ReVanced's removed "Spoof client" patch cannot be ported to runtime hooks. `Unlock Spotify Premium` stays opt-in, and its description now warns about the 9-second cutoff.

## 3.3.9

- `NexFusion` 1.0.12:
    - YouTube: Added `is_21.38_or_greater` and `is_21.40_or_greater` version flags for YouTube 21.38+ and 21.40+ compatibility.
    - YouTube: Added `readsResourcesWithParser` support to `ElementProtoParserHookPatch` for YouTube 21.40+ inline resource handling (template/JS module bytes).
    - YouTube: Made `timeMethod` hook optional in `VideoInformationPatch` so the patch still applies even when the fingerprint doesn't match on YouTube 21.42+, preventing cascade failures to SponsorBlock and other dependent patches.
    - YouTube: Added `name` parameters to all YouTube dependency patches (`PlayerResponseMethodHook`, `VideoId`, `VideoInformationPatch`, `PlayerTypeHook`, `LegacyPlayerControls`, `PlayerControlsOverlayVisibility`, `conversionContextPatch`, `textComponentPatch`) for clearer patch status reporting.
- `NexFusion` 1.0.11:
    - YouTube: Fixed `FixVerticalScrollPatch` fingerprint for YouTube 21.42+ by resolving direct `canScrollVertically` call on obfuscated `SwipeRefreshLayout` and adding resilient catch handler to prevent cascading `LithoFilter` hook initialization failure.
    - YouTube: Updated `experimentFlagUtilFingerprint` and flag accessor fingerprints for YouTube 21.42+ three-parameter method shape (`listOf("I", "J", ...)`).
    - YouTube: Added 21.42+ compatibility check in `VersionCheckPatch`.
    - YouTube: Constrained bottom navigation bar IME padding growth.
- `NexFusion` 3.3.9:
    - Instagram: Redesigned Downloader UI to match Facebook's seamless experience with direct 1-tap rows for Reel, Audio, Photo, and Album downloads.
    - Gboard: Fixed AI Writing Tools (`jarvis`) toolbar access point ordering and Phenotype flag integration so writing tools appear directly on the keyboard toolbar.
    - App Compatibility: Added support and verified hooks for Discord 350.8, LinkedIn 4.1.1263, Proton VPN 5.20.98.0, and X 12.36.1-prod.01.
    - Proton VPN: Added suppression for telemetry and background workers.

## 3.3.8

- `NexFusion` 3.3.8:
    - Facebook: Full media download implementation for Facebook 583.0.0.39.55:
        - Photo Viewer: Unlocked native "Save to phone" action with high-resolution JPEG extraction.
        - Reels: Integrated native one-tap "Download reel" and "Download audio" controls directly into the Reel controls sheet using authentic Facebook FDS download glyphs (`X.1Uf.A8L`), supporting progressive and DASH track extraction.
        - Stories: Unlocked native story save capability across all stories.
        - Post Menus: Added theme-aware media download actions to post overflow sheets.
        - Privacy: Sponsored feed story filtering via server value, sponsored reel suppression, and ad telemetry blocking.
    - Reddit: Consolidated Reddit into NexFusion. Added "Hide Reddit ads", "Sanitize Reddit sharing links" and "Start Reddit as guest" alongside existing Reddit patches, removing dual-bundle duplication.
    - Instagram: Added support for Instagram 452.0.0.48.64 and verified sheet-menu anchors. Added DASH manifest test suite.
    - Discord: Added support for Discord 349.9; all 135 privacy targets resolve against the installed APK.
- `NexFusion` 1.0.10:
    - Reddit: Removed from this bundle; all Reddit patches now live exclusively in NexFusion.

## 3.3.3

- `NexFusion` 3.3.3:
    - Instagram: Fixed the remaining Instagram 452 runtime failures. The sheet-menu row adder now accepts 451's five-parameter shape and 452's four-parameter shape, and the carousel position fingerprint follows 452's `List.get` decode. Download options install in the reels and feed sheets again, and carousel downloads use the item on screen.
    - Instagram: Fingerprint tests now assert the sheet-menu row adder and carousel position field for every APK in `binaries/`.

## 3.3.2

- `NexFusion` 3.3.2:
    - Instagram: Verified every patch anchor against Instagram 452.0.0.48.64. The story menu row and highlight menu builder now resolve their classes from the menus that build them, so 452's extra row parameters and wrapper builder no longer break downloads.
    - Instagram: Fingerprint coverage now runs against every APK in `binaries/` and also asserts the Tigon, story viewer and in-app browser anchors.
    - Gboard: Restored the Material 3 "Advanced settings" menu on Gboard 18.4.1. The hook follows the `PreferenceHeaderFragment` hierarchy instead of the removed obfuscated method names, injects the entry at the bottom of settings, and cleans up the "Rate us" / "Help & feedback" rows again.

## 3.3.1

- `NexFusion` 3.3.1:
    - Spotify: Added "Unlock Spotify Premium" patch, ported from `yobreehs/yfimeF`/Femify: account attribute overrides unlock on-demand playback, unforced shuffle, unlimited skips and the Premium settings UI, and restore the popular tracks on artist pages. Every hook installs independently, so a moved anchor on a new Spotify version only disables that block. Ships disabled because Spotify restricts accounts that use modified clients (issue #3); enable it in NexFusion explicitly.
    - Spotify: "Hide ad sections" now also removes the embedded brand-ad card from the now playing view feed.
    - Spotify: Added fingerprints for the product state, artist query parameters, Google Assistant context and now playing feed, validated against Spotify 9.1.90.2270 and 9.1.92.3058.
    - NOTICE: Added attribution for the ReVanced/Femify premium material.

## 3.3.0

- `NexFusion` 3.3.0:
    - Gmail: Added "Hide ads" patch to remove sponsored conversation rows between emails in Promotions and Social tabs (ported from `MrxSiN/GmailHideAds` and `gnadgnaoh/SexAlloy`).
    - Google App: Added "Filter Discover ads" patch to filter promoted ad cards from the Google Discover feed (ported from `hxreborn/discover-ads-filter` and `gnadgnaoh/SexAlloy`).
    - NOTICE: Added full attribution and license credits for ported material.

## 3.2.9

- `NexFusion` 3.2.9:
    - Gboard: Fixed visual issue in landscape mode by suppressing internal dogfood feedback buttons ("Help improve Rambler by reporting quality issues or bugs") and voice donation / dictation promo nag banners ("Help improve voice typing?").
    - Gboard: Added `FlagOverride.forceFalse()` support and enforced clean toolbar layout without promo banner clipping.

## 3.2.8

- `NexFusion` 3.2.8:
    - Spotify: Reverted "Unlock Spotify Premium" patch.

## 3.2.7

- `NexFusion` 3.2.7:
    - Spotify: Added "Unlock Spotify Premium" patch (reverted in 3.2.8).

## 3.2.6

- `NexFusion` & `NexFusion` 3.2.6:
    - YouTube: Ported latest fixes and updates from Morphe `dev` branch:
        - **Miniplayer**: Watch transition animation fix (prevents feed from jumping or rendering black when expanding/collapsing player) and "Play next/last in queue" from feeds fix.
        - **Video Quality**: Added initial video quality and SABR stream constraint overrides to prevent video quality from dropping during playback.
        - **Navigation Bar**: Added translucent navigation bar overrides to fix raised navigation bar and empty bottom gap.
        - **Status Bar**: Added `Hide StatusBar` patch with explicit _"Fix status bar covering the top bars"_ layout setting.
        - **Video Codecs**: Modernized codec settings to unified `VideoCodecListPreference` (combining AVC / VP9) with Force HDR support.
        - **Visual/Theme**: Light theme readability fixes for comments button page indicator dots and metadata panel text contrast.
    - Submodules: Pinned `morphe-patches` and `morphe-patches-library` to latest remote heads.

## 3.2.5

- `NexFusion` 3.2.5:
    - Gboard: Ported all features from PixelBoard (by Akshay Kadam):
        - **In-Gboard "Advanced settings" Screen**: Full Material 3 dialog integrated directly into Gboard settings (`PreferenceHeaderFragment`) with independent toggles for AI Writing Tools, Support All Keyboards, Enable Advanced Voice Typing, and Material 3 Rounded Keys, plus quick restart button (`↻`) and Akshay Kadam attribution.
        - **Preference Bloat Cleanup**: Automatically stripped "Rate Gboard" and "Help & feedback" from settings screens.
        - **Gemini Rambler Natural Voice Typing**: Real-time speech cleanup (filters fillers/stutters like "um", "ah", "like"), thought completion (on-the-fly corrections), context auto-punctuation and capitalization, and seamless multilingual fluidity.
        - **Direct Boot & Battery Lifecycle Readiness**: Device-Protected Storage (DE) support ensures voice typing is immediately active upon boot without manual restarts (#4), and speech recognition bindings (`GoogleAsrService`) are cleanly released when the keyboard is hidden to eliminate idle battery drain (#3).
        - **Clipboard & UI Enhancements**: Samsung/Vivo clipboard sync (#17) and spellchecker inline chips UI.
    - Gboard: fixed crash in `ModuleManager` on Gboard 18.4.1 beta caused by invalid wildcard `*` language tags, restoring rounded keycaps (Belka UI) and AI Writing Tools.
    - Gboard: decoupled rounded keycaps and AI writing tools preference overrides so each feature can be toggled independently.
    - Gboard: added real-time Phenotype flag override reporting to logcat.

## 3.2.4

- `NexFusion` 3.2.4:
    - Gboard: added support for Gboard 18.4.1 Release (`odx`/`ody` obfuscated phenotype flag getters).
    - Gboard: added "Emogen (GenAI Emoji Maker)" patch to unlock generative AI emoji maker access point and endpoints.
    - Gboard: added "Sign-to-Text (Signboard ASL)" patch for camera-based American Sign Language translation.
    - Gboard: added "Manual Incognito mode toggle" patch to easily toggle incognito typing directly from toolbar access points.
    - Gboard: added "Smart auto-correction & fast learning" patch with primary-key revert on backspace, two-stage decoding, and optimized user history learning rates.
    - Gboard: added "Candidate strip emoji vibrancy" patch ensuring candidate strip emoji glyphs render at full opacity (alpha 255) instead of dull translucent styles.
    - Gboard: expanded "Quick insert" with dynamic multi-view, contacts, clipboard query results, and local image suggestion flags.
    - Gboard: expanded "Screenshot suggestion chips" with extended clipboard history and direct quick paste flags.
    - Gboard: expanded "AI Writing Tools" with staging server endpoints for writing helper and Imagen.

## 3.2.3

- `NexFusion` 3.2.3:
    - Instagram: added system File Manager folder picker (`ACTION_OPEN_DOCUMENT_TREE`) with fallback to direct path editing and reset to default options.
    - Instagram: ported "Hide Follow on stories" from HushGram (#237), keeping stories from accounts you don't follow clean.
    - Reddit: fixed crash when opening notifications and notifications inbox caused by unboxing and null children lists.
    - Reddit: ported Redgifs audio playback and HD resolution patches from Morphe, restoring high-quality sound for Redgifs media.
    - Compatibility: fully tested and validated against Instagram 451.0.0.53.80 and Reddit 2026.41.0.

## 3.2.2

- `NexFusion` 3.2.2:
    - Patch-only release within series `3.2`, manager unchanged at `3.2.0`.
    - CI fix: `InstalledAppAuditTest` no longer fails when `docs/installed-app-patch-audit.md` is absent from the published repo (the file is kept locally).
    - Manager fix: update-check refresh now cancels any in-progress job and debounces rapid taps, so the UI stays fluid.

## 3.2.0

- `NexFusion` 3.2.0:
    - Renamed the custom `a092devs` bundle to `NexFusion Patches` (`nexfusion.nxb`, `io.github.a092devs.nexfusion.patches`).
    - Initiated coordinated versioning series `3.2` matching NexFusion manager `3.2.0`.
    - Added compatibility series (`3.2`) and minimum manager version (`3.2.0`) metadata for semantic compatibility validation in the manager app.
    - Preserved full support for all existing patch collections and ported features:
        - Instagram (`com.instagram.android` 451.0.0.53.80, 450.0.0.46.79, 447.0.0.55.81): ad & suggestion blocking, ad injector guard, in-app download dialog with custom folders, per-username subfolders, timestamp filenames, DASH audio extraction, ghost story/live viewing, story auto-advance hold, typing status suppression, double-tap like suppression.
        - Spotify (`com.spotify.music`): audio ad muting, ad view & upsell banner suppression, Premium tab hiding, launcher widgets fix, link sanitizer, Material You theme, custom rounded corners.
        - Reddit (`com.reddit.frontpage`): screenshot banner disable, direct links, home-feed auto-refresh disable, transparent navigation bar, upvote score hiding, post view count hiding.
        - Discord (`com.discord` 348.10): crash reporting, telemetry and touch logging, install attribution, advertising identifiers blocking, and system typeface font forcing.
        - X / Twitter (`com.twitter.android` 12.35.0-prod.01): promoted post removal, video downloads unlock, update screen block, telemetry blackholing, premium upsell removal.
        - Gboard, LinkedIn, MiXplorer, and Proton VPN ports maintained with full functionality.

## 2.13.0

- `a092devs` 1.8.2:
    - Instagram (`com.instagram.android` 451.0.0.53.80): added custom download folder configuration,
      allowing users to set any custom base folder path (or reset to `NexFusion/Instagram`).
    - Instagram: redesigned the Download Settings dialog into a smooth, in-place update interface,
      eliminating the flickering dismiss-and-reopen behavior on option toggles.
    - Instagram: added new patches ported from HushGram:
        - `Stop story auto-advance`: keeps stories on screen without advancing automatically until tapped or swiped.
        - `Hide typing status`: suppresses typing indicator packets so other users do not see when you are typing in chats.
        - `Turn off double tap to like`: stops double tapping posts, reels, and comments from liking them, preventing accidental likes while scrolling.
    - Instagram: expanded suggested content filter rules to intercept additional recommendation endpoints.

## 2.12.0

- `a092devs` 1.8.1:
    - Instagram (`com.instagram.android` 451.0.0.53.80): added "Download audio" option to the download
      dialog for reels and videos, saving the audio track as an `.m4a` file directly into
      `Download/NexFusion/Instagram` using DASH manifest stream extraction with native media muxer fallback.
    - Instagram: default download folder path under Downloads is now `Download/NexFusion/Instagram`
      on device storage (with optional poster subfolder when per-username folders are enabled).

## 2.11.0

- `a092devs` 1.8.0:
    - Instagram (`com.instagram.android` 451.0.0.53.80): `Hide ads` and `Hide reels ads` now stop the
      ads that kept showing between reels and in stories. Instagram builds some sponsored items itself
      and inserts them into the feed, where the request filter can never see them; both patches now
      guard that insert (the "ad injector" Piko answers false: the method holding both
      "cross_surface_duplicate_ad" and "Is ad pod", `LX/05gS.A02` on 451) and it reports that nothing
      went in, so no gap is left behind.
    - Instagram: `Hide reels ads` previously blocked nothing, as `/feed/injected_reels_media/` was
      matched by the ADS rule which the patch never enables. The endpoint now matches the REELS_ADS
      rule, `Hide ads` enables both rules, and the filter test pins the mapping.
    - Instagram: the download options have settings now, reachable from the new "Download settings" row
      of the download dialog: the save location (Download, or Pictures and Movies for the gallery), a
      folder per username, and timestamp names (`yyyyMMdd_HHmmss`). They live in the app's own
      preferences and are read once at the start of a download, so nothing polls and nothing reaches
      back to the manager. The poster's username comes from the media's `user` and the user's
      `username` getters pinned by the hash of each key (`Media.A3R` and `User.A8D` on 451); a build
      that renames them falls back to the plain folder and downloads keep working.
    - Spotify (`com.spotify.music`): new app entry carrying the Spotify patches merged from the `2eno`
      bundle — ad muting and hiding (audio, sections, views, player video, playlist, popups and
      context-menu upsells), Premium tab hiding, third-party launcher widgets fix, sharing link
      sanitizer, Dynamic Material You theme and custom rounded corners.
- The `2eno` bundle is merged into `a092devs` and is not published anymore; its extension code is
  vendored in-tree (the `2eno-patches` submodule and its Dependabot updates are gone). Attribution
  is retained in the `a092devs` NOTICE.

## 2.10.0

- The `piko` bundle is removed: it carried only the X hooks for `12.19.1-release.0`, which no longer
  match the maintained X builds, and its Instagram side had already moved to `a092devs` in 2.6.0.
  X coverage is superseded by the kveld9 port in `a092devs` 1.7.0 (`12.35.0-prod.01`). The Piko
  NOTICE is retained verbatim as
  `bundles/a092devs/src/main/java/io/github/a092devs/nexfusion/a092devs/NOTICE-piko` (the `a092devs` NOTICE
  now points there), so the upstream attribution requirement survives the removal.
- Docs updated for the removal: the README bundle list, the DEVELOPMENT module tree and the
  installed-app audit now credit `a092devs` for Instagram and X instead of the removed bundle.

## 2.9.0

- `a092devs` 1.7.0:
    - X (`com.twitter.android` 12.35.0-prod.01): new app entry with nine runtime ports of
      `kveld9/kveld-extra-morphe-patches` — `Remove Ads`, `Unlock Video Downloads`,
      `Block Update Screen`, `Block Telemetry & Trackers`, `Remove Premium Upsell`,
      `Control Video Auto Scroll`, `DM Debloat`, `Pause Search Suggestions` and
      `Show Sensitive Media`. Per-patch defaults mirror upstream (first five enabled, last four off).
      The upstream manifest and resource edits (permission strips, component disables, Sentry metadata
      removal) have no runtime equivalent and are not ported.
    - NOTICE: adds the `kveld9/kveld-extra-morphe-patches` (GPL-3.0) section covering the X port.

## 2.8.1

- `a092devs` 1.6.1:
    - JioHotstar (`in.startv.hotstar`): the 2.8.0 runtime port has been withdrawn — the patches did not take effect when applied on the device, so the whole port is removed from the bundle: the patch and fingerprint sources, the tests, the app entry and the `durgesh0505/chiggi_morphe_patches` NOTICE section. The 2.8.0 release notes keep the record of what was attempted.

## 2.8.0

- `a092devs` 1.6.0:
    - Facebook (`com.facebook.katana`): the feed funnel now survives the 583 wrapper/body split. The finder pins the two kept parameter types instead of the renamed third one, and follows the wrapper to the static body it delegates to, so "Hide sponsored posts" no longer fails at every app start with 583 installed — which was the source of the recurring "Error while applying the following patches" toast. The hook reads the edge from whichever argument holds it.
    - JioHotstar (`in.startv.hotstar`): new runtime ports of `durgesh0505/chiggi_morphe_patches` for the phone build (26.09.28.2, keeping the upstream TV build 26.06.22.3 as a target) — premium UI unlock (subscribed state, download buttons, playback nudge suppression), video ad removal (SSAI tag cleared in the AdMetadata constructor so the player requests a clean stream, plus the home-feed banner render stopped), screenshot restriction removal, all-codecs/4K checks and the Dolby Vision/HDR capability check forced on, and the device-attestation blob forced to report a clean device (anchored by its 34-String constructor, which survives the class renames; the blob's own flags were verified against the phone build's parameter names). Every finder carries upstream's access flags and was verified against all thirteen dex entries of the phone build. Not ported, with reasons in the bundle sources: Firebase analytics flags (read before runtime hooks exist), the proxy/VPN verdict bypass (renamed lambda anchors), the device-id spoof and the security-state self-report (renamed anchors), and manifest/resource edits.
    - NOTICE: adds the `durgesh0505/chiggi_morphe_patches` entry (GPL-3.0, adapting Paresh-Maheshwari's patches).

## 2.7.0

- `a092devs` 1.5.0:
    - Facebook (`com.facebook.katana`): the feed funnel, the Reels and Watch ad-pool vends, the ad fetches and the telemetry senders are now resolved at runtime with DexKit instead of hooking names that do not exist in release builds. Sponsored reels also cancel the ad-break queries with a failed future, block the anchorable client-side splices, and stop the deferred-card ad-break poller.
    - Instagram (`com.instagram.android`): the patches now ride on the Tigon request filter and real framework anchors; the direct-message stubs, the log-only patches and the old download stub are gone. The open-links-externally patch anchors on Instagram's own in-app browser, keeps Instagram-family pages and ad links in the app, follows redirect shims and strips only the click id. The download options of the post, sheet, story, highlight and profile-picture menus are restored from this repository's Piko bundle and registered.
    - NOTICE: adds the piko entry (GPL-3.0, NOTICE retained) and corrects the Hushfacebook and HushGram entries.
- `2eno`: repaired the Spotify hide-ad-views patch against 9.1.90.2270, which previously hooked names absent from the release build and silently did nothing.

## 2.6.0

- `a092devs` 1.4.0:
    - Integrated comprehensive Instagram (`com.instagram.android`) patch suite ported from `SysAdminDoc/HushGram`, targeting `451.0.0.53.80`, `450.0.0.46.79`, and `447.0.0.55.81`:
        - Hide ads: suppresses sponsored posts, feed ad units (`INTENT_AWARE_AD_PIVOT`, `STAND_ALONE_MULTI_AD_PIVOT`), injected reels, and profile ads.
        - Hide suggested posts & reels: filters explore chaining, suggestions in feed, and recommended accounts.
        - Ghost mode: anonymous story viewing (blocks `media/seen/` receipts), anonymous live watching (blocks heartbeat presence pings), anonymous DMs (blocks seen/read receipts), and disables typing indicators.
        - Privacy: removes `FLAG_SECURE` for screenshots and screen recordings in disappearing chats, blocks screenshot detection callbacks and observers, sanitizes tracking tags (`igsh`, `utm_*`, `fbclid`) from share URLs, bypasses in-app browser to open links externally, and disables analytics/telemetry.
        - Download any media without watermarks, ask before like, ask before refresh, and unlocked developer options.
    - Expanded Facebook (`com.facebook.katana`) patches ported from `SysAdminDoc/Hushfacebook` targeting `582.0.0.50.54` and `581.0.0.45.54`:
        - Hide sponsored posts, feed ads, comment sheet ad pills, sponsored reels, and marketplace ads.
        - Block ad telemetry, background ad prefetch jobs, and advertising ID tracking sinks.
        - Bypass in-app browser to open links in default system browser, and download media.
- `piko`:
    - Migrated Instagram patches into `a092devs.nxb` to focus solely on X (Twitter).
- Repository maintenance:
    - Removed untracked/redundant `reports/` directory from commit tree and updated `.gitignore`.

## 2.5.0

- `a092devs` 1.4.0:
    - Expanded Proton VPN (`ch.protonvpn.android`) runtime patches ported from `hxreborn/morphe-patches` and `hoo-dles/morphe-patches`:
        - Remove server change delay: eliminates cooldown wait periods between server switching on free plans (`AppConfigResponse`).
        - Unlock advanced settings & NetShield: unlocks NetShield ad/tracker blocking, split tunneling (app & IP routing), custom DNS, and allow LAN connections.
        - Suppress upgrade promotions: eliminates onboarding upgrade dialogs, promotional alerts, and account upgrade banners.
        - Updated verified compatibility targets to include `5.20.74.0`, `5.20.57.0`, and `5.20.39.0` alongside `5.19.x`.

## 2.4.0

- `nexfusion` 1.0.7: ported four runtime player and layout patches from Morphe/yollAmeF:
    - Ambient Mode: options to bypass power-saving restrictions and disable Ambient mode dimming in fullscreen.
    - Miniplayer: modern miniplayer flag overrides, horizontal drag support, and offscreen repositioning hooks.
    - Picture-in-picture seek buttons: rewind and forward (±5s) controls injected directly into Android Picture-in-Picture window actions.
    - Disable playlist autoplay: suppresses automatic queue advancement to the next playlist video.
- `a092devs` 1.3.0:
    - Proton VPN (`ch.protonvpn.android`): runtime patches ported from Paresh-Patches to disable telemetry/observability workers, suppress upgrade onboarding dialogs, and unlock NetShield UI feature availability.
    - Gboard (`com.google.android.inputmethod.latin`): expanded with dynamic Phenotype flag class detection and SharedPreferences hook for Belka rounded keycaps, Gemini AI writing tools, Scan Text OCR, floating screenshot chips, Emoji Palette V2, Smart Compose predictions, and spellchecker suggestion chips from PixelBoard.
- `2eno`: Spotify runtime updates for APS banner handling, upsell suppression, and fingerprint stability.

## 2.3.0

- `nexfusion`: version-gated fingerprint updates for YouTube 21.41 (background playback settings,
  player type target and the shorts-resume constructor split).
- `a092devs`: Discord "Use your phone's font" option (ReactFontManager system-typeface hook ported
  from Venus Patches; off by default) and seven Reddit runtime ports from Adobo — screenshot-banner
  disable, external links without `out.reddit.com`, home-feed auto-refresh disable, home-screen
  redirect disable, transparent navigation bar, upvote-score hiding and post view-count hiding.
  The Reddit matchers were verified against 2026.41.0 fingerprints; score/view-count/nav-bar and
  auto-refresh ports are opt-in, and the score/view-count ports stub getters only (upstream also
  rewrites toString fields, which runtime hooks cannot).
- `a092devs` 1.2.0: three new app tables ported as runtime hooks. Gboard 18.4.1 gets 13 flag
  patches (cursor trackpad, quick insert, emoji size, access points menu redesign, Bluetooth
  microphone, close proactive suggestions, access point count, clipboard character limit, flow
  mode, advanced voice typing, grammar checker, inline suggestions, key shapes) from
  jasonwu1994/Gboard-patches; all of them share one flag-getter hook, and the access point count
  and advanced voice patches are off by default. Facebook 582 gets allow-screenshots and
  block-screenshot-detection from SysAdminDoc/Hushfacebook. LinkedIn gets hide sponsored
  messages, ghost mode typing indicator and read receipts, disable double-tap like and hide feed
  ads from heyymichii/michii-patches. The parts that need patch-time resources are not ported
  (Gboard OCR plumbing and AI writing tools, LinkedIn DownloadMedia, the Facebook feed patches);
  each bundle's NOTICE lists the ported material per source.
- Repository tooling: release notes now come from this changelog, and a push to `main` dispatches
  the release for the first version section automatically.

## 2.1.0 and earlier

See the GitHub Releases page for earlier release notes.
