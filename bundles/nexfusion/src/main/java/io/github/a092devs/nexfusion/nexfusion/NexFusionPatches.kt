package io.github.a092devs.nexfusion.nexfusion

import io.github.a092devs.nexfusion.AppPatchInfo
import io.github.a092devs.nexfusion.AppTarget
import io.github.a092devs.nexfusion.Patch
import io.github.a092devs.nexfusion.PatchBundle
import io.github.a092devs.nexfusion.morphe.music.YTMusicPatches
import io.github.a092devs.nexfusion.morphe.youtube.YouTubePatches
import io.github.a092devs.nexfusion.patches.ExtensionContextHook
import io.github.a092devs.nexfusion.patches.ExtensionResourceHook
import io.github.a092devs.nexfusion.revanced.googlephotos.GooglePhotosPatches
import io.github.a092devs.nexfusion.nexfusion.gboard.GboardPatches
import io.github.a092devs.nexfusion.nexfusion.gmail.GmailPatches
import io.github.a092devs.nexfusion.nexfusion.google.GoogleDiscoverPatches
import io.github.a092devs.nexfusion.nexfusion.maps.GoogleMapsPatches
import io.github.a092devs.nexfusion.nexfusion.reddit.RedditPatches
import io.github.a092devs.nexfusion.nexfusion.spotify.SpotifyPatches
import io.github.a092devs.nexfusion.patch

private val YouTubeMorphePatches = patch(
    name = "Enable Morphe patches",
    description = "Enables all Morphe YouTube patches and Morphe settings inside YouTube.",
    use = true,
) {
    val ytExt = YouTubePatches.first()
    dependsOn(ytExt)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.attachMorphe(appContext, "youtube")) {
        return@patch
    }
    val s = app.morphe.extension.youtube.settings.Settings::class.java
    val skipNames = buildSet {
        if (!app.morphe.extension.youtube.settings.Settings.UNCENSOR_THUMBNAILS.get()) {
            add("Uncensor thumbnails")
        }
        if (!app.morphe.extension.youtube.settings.Settings.OPEN_POST_IMAGES_FULLSCREEN.get()) {
            add("Open post images fullscreen")
        }
        if (!app.morphe.extension.youtube.settings.Settings.GLASS_PLAYER_CONTROL_BUTTONS.get()) {
            add("Glass player control buttons")
        }
        val deArrowOn = app.morphe.extension.youtube.settings.Settings.DEARROW_TITLES_HOME.get() ||
            app.morphe.extension.youtube.settings.Settings.DEARROW_TITLES_SUBSCRIPTIONS.get() ||
            app.morphe.extension.youtube.settings.Settings.DEARROW_TITLES_LIBRARY.get() ||
            app.morphe.extension.youtube.settings.Settings.DEARROW_TITLES_PLAYER.get() ||
            app.morphe.extension.youtube.settings.Settings.DEARROW_TITLES_SEARCH.get() ||
            app.morphe.extension.youtube.settings.Settings.DEARROW_VOTE_BUTTON.get()
        if (!deArrowOn) {
            add("DeArrow")
        }
    }
    val toRun = YouTubePatches.drop(1).filter { it.name !in skipNames }.toTypedArray()
    dependsOn(*toRun)
}

private val YTMusicMorphePatches = patch(
    name = "Enable Morphe patches",
    description = "Enables all Morphe YouTube Music patches and Morphe settings inside YouTube Music.",
    use = true,
) {
    val ytMusicExt = YTMusicPatches.first()
    dependsOn(ytMusicExt)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.attachMorphe(appContext, "ytmusic")) {
        return@patch
    }
    val skipNames = buildSet {
        if (!app.morphe.extension.music.settings.Settings.PAUSE_WHEN_MUTED.get()) {
            add("Pause when muted")
        }
        if (!app.morphe.extension.music.settings.Settings.FORCE_PORTRAIT_ORIENTATION.get()) {
            add("Force portrait orientation")
        }
        if (!app.morphe.extension.music.settings.Settings.CASTING.get()) {
            add("Sonos Cast")
        }
    }
    val toRun = YTMusicPatches.drop(1).filter { it.name !in skipNames }.toTypedArray()
    dependsOn(*toRun)
}

private val RedditMorphePatches = patch(
    name = "Enable Morphe patches",
    description = "Enables all Morphe Reddit patches and Morphe settings inside Reddit.",
    use = true,
) {
    val redditExt = RedditPatches.first()
    dependsOn(redditExt)
    if (io.github.a092devs.nexfusion.nexfusion.common.SafeModeGuard.attachMorphe(appContext, "reddit")) {
        return@patch
    }
    val skipNames = buildSet {
        if (!app.morphe.extension.reddit.settings.Settings.DISABLE_MODERN_HOME.get()) {
            add("Disable modern home")
        }
        if (!app.morphe.extension.reddit.settings.Settings.FULL_SCREEN_REPLY.get()) {
            add("Full screen reply")
        }
        if (!app.morphe.extension.reddit.settings.Settings.HIDE_ANSWERS_PREVIEW.get()) {
            add("Hide search answers preview")
        }
        if (!app.morphe.extension.reddit.settings.Settings.HIDE_ASK_BUTTON.get()) {
            add("Hide Ask button")
        }
        if (!app.morphe.extension.reddit.settings.Settings.HIDE_COMMUNITIES_SHELF.get()) {
            add("Hide communities shelf")
        }
    }
    val toRun = RedditPatches.drop(1).filter { it.name !in skipNames }.toTypedArray()
    dependsOn(*toRun)
}

/** Entry point of the NexFusion Patches bundle, named in its manifest. */
object NexFusionPatches : PatchBundle {
    private fun morpheApp(
        appName: String,
        packageName: String,
        patches: Array<Patch>,
        targets: List<AppTarget> = emptyList(),
        appIconColor: Int? = null,
    ) = AppPatchInfo(
        appName,
        packageName,
        arrayOf(ExtensionContextHook, ExtensionResourceHook, *patches),
        targets = targets,
        appIconColor = appIconColor,
    )

    override val apps = listOf(
        morpheApp(
            appName = "YouTube",
            packageName = "com.google.android.youtube",
            patches = arrayOf(YouTubeMorphePatches),
            targets = listOf(
                AppTarget("21.51.370"),
                AppTarget("21.50.524"),
                AppTarget("21.50.523"),
                AppTarget("21.50.522"),
                AppTarget("21.49.128"),
                AppTarget("21.49.127"),
                AppTarget("21.47.485"),
                AppTarget("21.46.524"),
                AppTarget("21.35.448"),
                AppTarget("21.28.208"),
                AppTarget("21.23.492"),
                AppTarget("20.26.46"),
            ),
            appIconColor = 0xFF0033,
        ),
        morpheApp(
            appName = "YT Music",
            packageName = "com.google.android.apps.youtube.music",
            patches = arrayOf(YTMusicMorphePatches),
            targets = listOf(
                AppTarget("9.51.51"),
                AppTarget("9.50.51"),
                AppTarget("9.49.54"),
                AppTarget("9.44.56"),
                AppTarget("9.35.54"),
                AppTarget("9.15.51"),
            ),
            appIconColor = 0xFF0000,
        ),
        AppPatchInfo(
            appName = "Google Photos",
            packageName = "com.google.android.apps.photos",
            patches = GooglePhotosPatches,
        ),
        AppPatchInfo(
            appName = "Gboard",
            packageName = "com.google.android.inputmethod.latin",
            patches = GboardPatches,
            targets = listOf(
                AppTarget("18.8.4.1022711984-release-arm64-v8a"),
                AppTarget("18.8.3.1022711984-release-arm64-v8a"),
            ),
        ),
        AppPatchInfo(
            appName = "Gmail",
            packageName = "com.google.android.gm",
            patches = GmailPatches,
        ),
        AppPatchInfo(
            appName = "Google (Discover)",
            packageName = "com.google.android.googlequicksearchbox",
            patches = GoogleDiscoverPatches,
        ),
        AppPatchInfo(
            appName = "Google Maps",
            packageName = "com.google.android.apps.maps",
            patches = GoogleMapsPatches,
            targets = listOf(
                AppTarget("26.50.01.1037654286"),
                AppTarget("26.49.00.1032234246"),
            ),
        ),
        morpheApp(
            appName = "Reddit",
            packageName = "com.reddit.frontpage",
            patches = arrayOf(RedditMorphePatches),
            targets = listOf(
                AppTarget("2026.52.0", experimental = true),
                AppTarget("2026.51.0", experimental = true),
                AppTarget("2026.50.0"),
                AppTarget("2026.49.0", experimental = true),
                AppTarget("2026.48.2", experimental = true),
                AppTarget("2026.40.0"),
                AppTarget("2026.24.0"),
                AppTarget("2026.10.0"),
            ),
            appIconColor = 0xFF4500,
        ),
        AppPatchInfo(
            appName = "Spotify",
            packageName = "com.spotify.music",
            patches = SpotifyPatches,
            targets = listOf(
                AppTarget("9.2.10.3040"),
                AppTarget("9.2.8.2987"),
                AppTarget("9.2.4.2644"),
            ),
        ),
    )
}
