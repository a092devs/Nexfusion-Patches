// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify.misc

import io.github.a092devs.nexfusion.PatcherLog
import io.github.a092devs.nexfusion.patch
import io.github.a092devs.nexfusion.nexfusion.extension.spotify.DiagnoseClientPatch

val DiagnoseSpotifyClient = patch(
    name = "Diagnose Spotify client",
    description = "Logs signing-certificate queries and integrity-request outcomes without changing them. " +
        "Does not log authentication tokens or account data. Experimental diagnostic.",
    use = false,
) {
    runCatching {
        DiagnoseClientPatch.onStartup(appContext)
        PatcherLog.info { "Spotify: Diagnostics initialized" }
    }.onFailure {
        PatcherLog.error(it) { "Spotify: Diagnostics initialization failed" }
    }
}
