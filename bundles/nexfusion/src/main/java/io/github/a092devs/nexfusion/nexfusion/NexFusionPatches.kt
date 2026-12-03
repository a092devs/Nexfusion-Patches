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

/** Entry point of the NexFusion Patches bundle, named in its manifest. */
object NexFusionPatches : PatchBundle {
    private fun morpheApp(
        appName: String,
        packageName: String,
        patches: Array<Patch>,
        targets: List<AppTarget> = emptyList(),
    ) = AppPatchInfo(
        appName,
        packageName,
        arrayOf(ExtensionContextHook, ExtensionResourceHook, *patches),
        targets,
    )

    override val apps = listOf(
        morpheApp("YouTube", "com.google.android.youtube", YouTubePatches),
        morpheApp("YT Music", "com.google.android.apps.youtube.music", YTMusicPatches),
        morpheApp("Google Photos", "com.google.android.apps.photos", GooglePhotosPatches),
        AppPatchInfo(
            appName = "Gboard",
            packageName = "com.google.android.inputmethod.latin",
            patches = GboardPatches,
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
        ),
        morpheApp(
            appName = "Reddit",
            packageName = "com.reddit.frontpage",
            patches = RedditPatches,
        ),
        AppPatchInfo(
            appName = "Spotify",
            packageName = "com.spotify.music",
            patches = SpotifyPatches,
        ),
    )
}
