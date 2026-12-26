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
    dependsOn(*YouTubePatches)
}

private val YTMusicMorphePatches = patch(
    name = "Enable Morphe patches",
    description = "Enables all Morphe YouTube Music patches and Morphe settings inside YouTube Music.",
    use = true,
) {
    dependsOn(*YTMusicPatches)
}

private val RedditMorphePatches = patch(
    name = "Enable Morphe patches",
    description = "Enables all Morphe Reddit patches and Morphe settings inside Reddit.",
    use = true,
) {
    dependsOn(*RedditPatches)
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
                AppTarget("21.51.370", experimental = true),
                AppTarget("21.50.524", experimental = true),
                AppTarget("21.50.523", experimental = true),
                AppTarget("21.50.522"),
                AppTarget("21.49.128", experimental = true),
                AppTarget("21.49.127", experimental = true),
                AppTarget("21.47.485", experimental = true),
                AppTarget("21.46.524", experimental = true),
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
                AppTarget("9.51.51", experimental = true),
                AppTarget("9.50.51"),
                AppTarget("9.49.54", experimental = true),
                AppTarget("9.44.56", experimental = true),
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
